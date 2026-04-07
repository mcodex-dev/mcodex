package com.remodex.network

import com.remodex.core.model.ConnectionState
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryLevel
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import timber.log.Timber

@Singleton
class OkHttpWebSocketClient @Inject constructor(
    private val baseClient: OkHttpClient,
    private val reconnectPolicy: ReconnectPolicy = ReconnectPolicy(),
    private val stateMachine: ConnectionStateMachine = ConnectionStateMachine(),
) : RealtimeTransport {
    override val connectionState: StateFlow<ConnectionState> = stateMachine.state

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _inboundMessages = MutableSharedFlow<String>(extraBufferCapacity = 64)
    override val inboundMessages: Flow<String> = _inboundMessages

    private var activeClient: OkHttpClient = baseClient
    private var activeSocket: WebSocket? = null
    private var activeConfig: RealtimeConnectionConfig? = null
    private var reconnectAttempt = 0
    private var manualDisconnect = false

    override suspend fun connect(config: RealtimeConnectionConfig) {
        activeConfig = config
        manualDisconnect = false
        reconnectAttempt = 0
        pairingTransportLog(
            step = "websocket connect requested",
            detail = "relay=${config.url.redactedRelayHost()} session=${config.sessionId.redactedIdentifier()} attempt=0 pins=${config.certificatePins.size}",
        )
        openSocket(config, attempt = 0)
    }

    override fun disconnect(reason: String) {
        manualDisconnect = true
        activeSocket?.close(1000, reason)
        activeSocket = null
        stateMachine.onDisconnected()
    }

    override fun sendRaw(text: String): Boolean = activeSocket?.send(text) == true

    override fun markAuthenticated() {
        stateMachine.onAuthenticated()
    }

    override fun markReady(lastReceivedSequence: Long) {
        stateMachine.onReady(lastReceivedSequence)
    }

    override fun markError(detail: String) {
        pairingTransportLog(
            step = "websocket failure/close/error detail",
            detail = detail.safeDetail(),
            sentryLevel = SentryLevel.ERROR,
            captureEvent = true,
        )
        stateMachine.onError(detail, reconnectAttempt)
    }

    private suspend fun openSocket(config: RealtimeConnectionConfig, attempt: Int) {
        try {
            stateMachine.onConnectRequested(config.sessionId, attempt)
            val url = config.url.toHttpUrlOrNull()
                ?: run {
                    pairingTransportLog(
                        step = "websocket failure/close/error detail",
                        detail = "Invalid relay URL",
                        sentryLevel = SentryLevel.ERROR,
                        captureEvent = true,
                    )
                    stateMachine.onError("Invalid relay URL", attempt)
                    return
                }

            val pinnedClient = CertificatePinning.apply(
                baseClient.newBuilder().pingInterval(config.heartbeatIntervalMillis, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
                url,
                config.certificatePins,
            ).getOrElse { error ->
                pairingTransportLog(
                    step = "websocket failure/close/error detail",
                    detail = (error.message ?: "Certificate pinning failed").safeDetail(),
                    throwable = error,
                    sentryLevel = SentryLevel.ERROR,
                    captureEvent = true,
                    captureException = true,
                )
                stateMachine.onError(error.message ?: "Certificate pinning failed", attempt)
                return
            }
            activeClient = pinnedClient

            val request = Request.Builder()
                .url(url)
                .header("X-Session-ID", config.sessionId)
                .build()

            activeSocket = activeClient.newWebSocket(request, listenerFor(config))
        } catch (error: Throwable) {
            activeSocket = null
            pairingTransportLog(
                step = "websocket startup failed",
                detail = (error.message ?: "WebSocket startup failed").safeDetail(),
                throwable = error,
                sentryLevel = SentryLevel.ERROR,
                captureEvent = true,
                captureException = true,
            )
            stateMachine.onError(error.message ?: "WebSocket startup failed", attempt)
        }
    }

    private fun listenerFor(config: RealtimeConnectionConfig): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                runSocketCallback(
                    callbackName = "onOpen",
                    config = config,
                    webSocket = webSocket,
                ) {
                    reconnectAttempt = 0
                    pairingTransportLog(
                        step = "websocket opened",
                        detail = "session=${config.sessionId.redactedIdentifier()} code=${response.code}",
                    )
                    stateMachine.onSocketOpened(config.sessionId)
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                runSocketCallback(
                    callbackName = "onMessage",
                    config = config,
                    webSocket = webSocket,
                ) {
                    _inboundMessages.tryEmit(text)
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                runSocketCallback(
                    callbackName = "onClosed",
                    config = config,
                    webSocket = webSocket,
                    closeSocketOnFailure = false,
                ) {
                    activeSocket = null
                    pairingTransportLog(
                        step = "websocket failure/close/error detail",
                        detail = "closed code=$code reason=${reason.safeDetail()}",
                        sentryLevel = SentryLevel.WARNING,
                        captureEvent = code != 1000,
                    )
                    if (manualDisconnect || !config.autoReconnect) {
                        stateMachine.onDisconnected()
                        return@runSocketCallback
                    }
                    scheduleReconnect("Socket closed: $code $reason")
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                runSocketCallback(
                    callbackName = "onFailure",
                    config = config,
                    webSocket = webSocket,
                    closeSocketOnFailure = false,
                ) {
                    val responseCode = response?.code?.toString() ?: "none"
                    pairingTransportLog(
                        step = "websocket failure/close/error detail",
                        detail = "failure=${t.message.safeDetail()} response=$responseCode session=${config.sessionId.redactedIdentifier()}",
                        throwable = t,
                        sentryLevel = SentryLevel.ERROR,
                        captureEvent = true,
                        captureException = true,
                    )
                    activeSocket = null
                    if (manualDisconnect || !config.autoReconnect) {
                        stateMachine.onError(t.message ?: "WebSocket failure", reconnectAttempt)
                        return@runSocketCallback
                    }
                    scheduleReconnect(t.message ?: "WebSocket failure")
                }
            }
        }
    }

    private inline fun runSocketCallback(
        callbackName: String,
        config: RealtimeConnectionConfig,
        webSocket: WebSocket,
        closeSocketOnFailure: Boolean = true,
        block: () -> Unit,
    ) {
        runCatching(block).onFailure { error ->
            activeSocket = null
            pairingTransportLog(
                step = "websocket callback failed",
                detail = "$callbackName session=${config.sessionId.redactedIdentifier()} reason=${(error.message ?: "callback error").safeDetail()}",
                throwable = error,
                sentryLevel = SentryLevel.ERROR,
                captureEvent = true,
                captureException = true,
            )
            if (closeSocketOnFailure) {
                runCatching { webSocket.cancel() }
            }
            if (manualDisconnect || !config.autoReconnect) {
                stateMachine.onError(error.message ?: "WebSocket callback failed", reconnectAttempt)
            } else {
                scheduleReconnect(error.message ?: "WebSocket callback failed")
            }
        }
    }

    private fun scheduleReconnect(detail: String) {
        val config = activeConfig ?: return
        reconnectAttempt += 1
        pairingTransportLog(
            step = "websocket connect requested",
            detail = "relay=${config.url.redactedRelayHost()} session=${config.sessionId.redactedIdentifier()} retry=$reconnectAttempt reason=${detail.safeDetail()}",
            sentryLevel = SentryLevel.WARNING,
        )
        stateMachine.onError(detail, reconnectAttempt)
        val delayMillis = reconnectPolicy.nextDelayMillis(reconnectAttempt)
        scope.launch {
            delay(delayMillis)
            if (!manualDisconnect) {
                openSocket(config, reconnectAttempt)
            }
        }
    }
}

private const val PAIRING_DEBUG_TAG = "PairingDebug"

private fun pairingTransportLog(
    step: String,
    detail: String? = null,
    throwable: Throwable? = null,
    sentryLevel: SentryLevel = SentryLevel.INFO,
    captureEvent: Boolean = false,
    captureException: Boolean = false,
) {
    val message = buildString {
        append("PairingFlow | ")
        append(step)
        if (!detail.isNullOrBlank()) {
            append(" | ")
            append(detail)
        }
    }
    if (throwable != null) {
        Timber.tag(PAIRING_DEBUG_TAG).w(throwable, message)
    } else {
        Timber.tag(PAIRING_DEBUG_TAG).d(message)
    }
    runCatching {
        val breadcrumb = Breadcrumb()
        breadcrumb.setCategory("pairing.transport")
        breadcrumb.setType("debug")
        breadcrumb.setLevel(sentryLevel)
        breadcrumb.setMessage(message)
        Sentry.addBreadcrumb(breadcrumb)
        if (captureException && throwable != null) {
            Sentry.captureException(throwable)
        }
        if (captureEvent) {
            Sentry.captureMessage(message)
        }
    }
}

private fun String.redactedIdentifier(): String {
    if (isBlank()) return "missing"
    if (length <= 8) return "***"
    return "${take(4)}…${takeLast(4)}"
}

private fun String.redactedRelayHost(): String = toHttpUrlOrNull()?.host ?: "invalid-host"

private fun String?.safeDetail(): String = this?.take(160) ?: "unknown"
