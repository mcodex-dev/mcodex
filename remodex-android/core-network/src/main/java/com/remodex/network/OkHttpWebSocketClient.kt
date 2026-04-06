package com.remodex.network

import com.remodex.core.model.ConnectionState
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
        stateMachine.onError(detail, reconnectAttempt)
    }

    private suspend fun openSocket(config: RealtimeConnectionConfig, attempt: Int) {
        val url = config.url.toHttpUrlOrNull()
            ?: run {
                stateMachine.onError("Invalid relay URL", attempt)
                return
            }

        val pinnedClient = CertificatePinning.apply(
            baseClient.newBuilder().pingInterval(config.heartbeatIntervalMillis, java.util.concurrent.TimeUnit.MILLISECONDS).build(),
            url,
            config.certificatePins,
        ).getOrElse { error ->
            stateMachine.onError(error.message ?: "Certificate pinning failed", attempt)
            return
        }
        activeClient = pinnedClient
        stateMachine.onConnectRequested(config.sessionId, attempt)

        val request = Request.Builder()
            .url(url)
            .header("X-Session-ID", config.sessionId)
            .build()

        activeSocket = activeClient.newWebSocket(request, listenerFor(config))
    }

    private fun listenerFor(config: RealtimeConnectionConfig): WebSocketListener {
        return object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                reconnectAttempt = 0
                stateMachine.onSocketOpened(config.sessionId)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                _inboundMessages.tryEmit(text)
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(code, reason)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                activeSocket = null
                if (manualDisconnect || !config.autoReconnect) {
                    stateMachine.onDisconnected()
                    return
                }
                scheduleReconnect("Socket closed: $code $reason")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                Timber.w(t, "Realtime WebSocket failed")
                activeSocket = null
                if (manualDisconnect || !config.autoReconnect) {
                    stateMachine.onError(t.message ?: "WebSocket failure", reconnectAttempt)
                    return
                }
                scheduleReconnect(t.message ?: "WebSocket failure")
            }
        }
    }

    private fun scheduleReconnect(detail: String) {
        val config = activeConfig ?: return
        reconnectAttempt += 1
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
