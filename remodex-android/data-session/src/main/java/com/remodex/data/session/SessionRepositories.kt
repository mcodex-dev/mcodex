package com.remodex.data.session

import com.remodex.core.model.ConnectionPhase
import com.remodex.core.model.ConnectionState
import com.remodex.core.model.MessageItem
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.repository.SessionRepository
import com.remodex.network.InboundFrame
import com.remodex.network.MessageFramer
import com.remodex.network.RPCMessage
import com.remodex.network.RealtimeConnectionConfig
import com.remodex.network.RealtimeTransport
import com.remodex.protocol.EncryptedPayload
import com.remodex.protocol.HandshakeMode
import com.remodex.protocol.PairingQrPayload
import com.remodex.protocol.ResumeState
import com.remodex.pairing.PairingFailureReason
import com.remodex.pairing.PairingUiState
import com.remodex.security.SecureStore
import com.remodex.security.SecureTransportManager
import com.remodex.security.model.CodexTrustedMacRecord
import com.remodex.security.model.CodexTrustedMacRegistry
import com.remodex.security.model.RelaySessionMetadata
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

@Singleton
class PairingRepositoryImpl @Inject constructor(
    private val secureStore: SecureStore,
    private val sessionRepository: SessionRepository,
    private val pairingStateMachine: PairingStateMachine,
    private val pairingTrustBootstrapper: PairingTrustBootstrapper,
) : PairingRepository {

    private val json = Json { ignoreUnknownKeys = true }

    override val pairingState = pairingStateMachine.state

    override fun hasSavedPairing(): Boolean {
        return secureStore.getRelaySession() != null || secureStore.getTrustedMacRegistry()?.trustedMacs?.isNotEmpty() == true
    }

    override suspend fun reconnectTrustedSession(): Result<Unit> = runCatching {
        pairingStateMachine.handshaking("Reconnecting to your trusted Mac…")
        sessionRepository.resumeSession().getOrThrow()
        pairingStateMachine.connected("Trusted session restored.")
    }.recoverCatching { error ->
        pairingStateMachine.failed(
            reason = PairingFailureReason.SESSION_REVOKED,
            detail = error.message ?: "Trusted reconnect failed. Scan a new QR code to reconnect.",
            primaryActionLabel = "Scan again",
            secondaryActionLabel = if (hasSavedPairing()) "Forget current Mac" else null,
            requiresBiometricRePair = true,
        )
        throw error
    }

    override fun beginScanner() {
        pairingStateMachine.beginScanner()
    }

    override fun clearFailure() {
        pairingStateMachine.clearFailure()
    }

    override fun clearSavedPairing() {
        secureStore.clearRelaySession()
        secureStore.storeTrustedMacRegistry(com.remodex.security.model.CodexTrustedMacRegistry(emptyList(), null))
        pairingStateMachine.beginScanner()
    }

    override suspend fun validateQr(qrValue: String): Result<ValidatedPairingQr> = runCatching {
        pairingStateMachine.validating()
        val payload = json.decodeFromString<PairingQrPayload>(qrValue)
        require(payload.relay.isNotBlank()) { "Relay URL is missing from pairing QR" }
        require(payload.sessionId.isNotBlank()) { "Session id is missing from pairing QR" }
        require(payload.macDeviceId.isNotBlank()) { "Mac device id is missing from pairing QR" }
        require(payload.macIdentityPublicKey.isNotBlank()) { "Mac identity key is missing from pairing QR" }
        require(payload.expiresAt > System.currentTimeMillis()) { "Pairing QR has expired" }

        ValidatedPairingQr(
            relayUrl = payload.relay,
            sessionId = payload.sessionId,
            macDeviceId = payload.macDeviceId,
            macIdentityPublicKey = payload.macIdentityPublicKey,
            expiresAt = payload.expiresAt,
        )
    }

    override suspend fun bootstrapTrust(validatedQr: ValidatedPairingQr): Result<Unit> = runCatching {
        pairingTrustBootstrapper.bootstrap(validatedQr).getOrThrow()
    }

    override suspend fun pairWithQr(qrValue: String): Result<Unit> {
        return validateQr(qrValue).fold(
            onSuccess = { validatedQr ->
                pairingStateMachine.handshaking("Opening a secure channel to your Mac…")
                runCatching {
                    sessionRepository.connect(validatedQr = validatedQr)
                    val readyState = sessionRepository.observeConnectionState().first { state ->
                        state.sessionId == validatedQr.sessionId &&
                            (state.phase == ConnectionPhase.READY || state.phase == ConnectionPhase.ERROR)
                    }
                    if (readyState.phase == ConnectionPhase.ERROR) {
                        throw IllegalStateException(readyState.detail ?: "Secure pairing failed.")
                    }
                }.onSuccess {
                    pairingStateMachine.connected("Secure pairing details saved.")
                }.onFailure { error ->
                    pairingStateMachine.failed(
                        reason = PairingFailureReason.HANDSHAKE_FAILED,
                        detail = error.message ?: "Secure pairing failed.",
                        primaryActionLabel = "Scan again",
                    )
                }
            },
            onFailure = {
                val reason = if (it.message?.contains("expired", ignoreCase = true) == true) {
                    PairingFailureReason.EXPIRED_QR
                } else {
                    PairingFailureReason.INVALID_QR
                }
                pairingStateMachine.failed(
                    reason = reason,
                    detail = it.message ?: "The QR code could not be validated.",
                    primaryActionLabel = "Scan again",
                )
                Result.failure(it)
            },
        )
    }

}

@Singleton
class SessionRepositoryImpl @Inject constructor(
    private val realtimeTransport: RealtimeTransport,
    private val secureTransportManager: SecureTransportManager,
    private val secureStore: SecureStore,
    private val messageFramer: MessageFramer,
    private val trustedSessionResolver: TrustedSessionResolver,
    private val relayCertificatePinProvider: RelayCertificatePinProvider,
    private val pairingTrustBootstrapper: PairingTrustBootstrapper,
) : SessionRepository {

    override val connectionState: StateFlow<ConnectionState> = realtimeTransport.connectionState

    private val scope = CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)
    private val pendingRequests = ConcurrentHashMap<String, CompletableDeferred<RPCMessage>>()
    private val json = Json { ignoreUnknownKeys = true }
    private val _conversationEvents = MutableSharedFlow<ConversationEvent>(extraBufferCapacity = 64)

    override val conversationEvents: Flow<ConversationEvent> = _conversationEvents.asSharedFlow()

    @Volatile
    private var activeSession: RelaySessionMetadata? = null

    @Volatile
    private var activeHandshakeMode: HandshakeMode = HandshakeMode.QrBootstrap

    @Volatile
    private var pendingValidatedPairingQr: ValidatedPairingQr? = null

    init {
        scope.launch {
            realtimeTransport.connectionState.collect { state ->
                when (state.phase) {
                    ConnectionPhase.CONNECTED -> onTransportConnected()
                    ConnectionPhase.DISCONNECTED,
                    ConnectionPhase.ERROR,
                    -> failPendingRequests(state.detail ?: "Transport disconnected")
                    else -> Unit
                }
            }
        }
        scope.launch {
            realtimeTransport.inboundMessages.collect(::handleInboundMessage)
        }
    }

    override fun observeConnectionState(): StateFlow<ConnectionState> = connectionState

    override suspend fun connect(url: String, sessionId: String, validatedQr: ValidatedPairingQr?) {
        pendingValidatedPairingQr = validatedQr
        activeSession = resolveSession(url, sessionId, validatedQr)
        val session = requireNotNull(activeSession)
        realtimeTransport.connect(
            RealtimeConnectionConfig(
                url = session.relayUrl,
                sessionId = session.sessionId,
                certificatePins = relayCertificatePinProvider.pinsFor(session.relayUrl),
            ),
        )
    }

    override suspend fun resumeSession(): Result<ConnectionState> = runCatching {
        connect(url = "", sessionId = "")
        connectionState.value
    }

    override fun disconnect() {
        realtimeTransport.disconnect()
        failPendingRequests("Transport disconnected")
    }

    override fun sendMessage(message: RPCMessage) {
        val rpcText = messageFramer.encodeRpc(message)
        val payload = EncryptedPayload(payloadText = rpcText)
        val envelope = secureTransportManager.encryptMessage(messageFramer.encodePayload(payload))
            ?: throw IllegalStateException("Secure session is not ready")
        if (!realtimeTransport.sendRaw(messageFramer.encodeEnvelope(envelope))) {
            throw IllegalStateException("Failed to send encrypted payload")
        }
    }

    override suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage {
        val requestId = message.id ?: throw IllegalArgumentException("RPC request id is required")
        val deferred = CompletableDeferred<RPCMessage>()
        pendingRequests[requestId] = deferred
        sendMessage(message)
        return try {
            deferred.await()
        } finally {
            pendingRequests.remove(requestId)
        }
    }

    override suspend fun syncThreads(): Result<List<ThreadSummary>> = runCatching {
        val response = sendAndAwaitResponse(
            RPCMessage(
                id = generateRequestId("thread-list"),
                method = "thread/list",
                params = buildJsonObject { },
            ),
        )
        val threads = parseThreadCollection(response.result)
        _conversationEvents.tryEmit(ConversationEvent.ThreadsSynced(threads))
        threads
    }

    override suspend fun createRemoteThread(): Result<ThreadSummary> = runCatching {
        val response = sendAndAwaitResponse(
            RPCMessage(
                id = generateRequestId("thread-start"),
                method = "thread/start",
                params = buildJsonObject { },
            ),
        )
        val thread = parseSingleThread(response.result)
            ?: fallbackThreadFromPayload(response.result)
            ?: throw IllegalStateException("Remote thread response did not include thread details")
        _conversationEvents.tryEmit(ConversationEvent.ThreadUpserted(thread))
        thread
    }

    override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> = runCatching {
        runCatching {
            sendAndAwaitResponse(
                RPCMessage(
                    id = generateRequestId("thread-resume"),
                    method = "thread/resume",
                    params = buildJsonObject {
                        put("threadId", request.threadId)
                    },
                ),
            )
        }

        val response = sendAndAwaitResponse(
            RPCMessage(
                id = generateRequestId("turn-start"),
                method = "turn/start",
                params = buildJsonObject {
                    put("threadId", request.threadId)
                    put("prompt", request.text)
                    put("text", request.text)
                },
            ),
        )

        SendMessageAck(
            threadId = request.threadId,
            turnId = parseTurnId(response.result),
        )
    }

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = runCatching {
        val resolvedTurnId = request.turnId ?: resolveInFlightTurnId(request.threadId)
        val primaryParams = buildJsonObject {
            put("threadId", request.threadId)
            resolvedTurnId?.let { put("turnId", it) }
        }
        val fallbackParams = buildJsonObject {
            put("thread_id", request.threadId)
            resolvedTurnId?.let { put("turn_id", it) }
        }

        runCatching {
            sendAndAwaitResponse(
                RPCMessage(
                    id = generateRequestId("turn-interrupt"),
                    method = "turn/interrupt",
                    params = primaryParams,
                ),
            )
        }.recoverCatching {
            sendAndAwaitResponse(
                RPCMessage(
                    id = generateRequestId("turn-interrupt-fallback"),
                    method = "turn/interrupt",
                    params = fallbackParams,
                ),
            )
        }.getOrThrow()
        Unit
    }

    private suspend fun resolveSession(
        url: String,
        sessionId: String,
        validatedQr: ValidatedPairingQr?,
    ): RelaySessionMetadata {
        validatedQr?.let {
            activeHandshakeMode = HandshakeMode.QrBootstrap
            return RelaySessionMetadata(
                relayUrl = it.relayUrl,
                sessionId = it.sessionId,
                macDeviceId = it.macDeviceId,
                macIdentityPublicKey = it.macIdentityPublicKey,
                protocolVersion = SECURE_PROTOCOL_VERSION,
            )
        }

        val stored = secureStore.getRelaySession()
        if (url.isBlank() || sessionId.isBlank()) {
            activeHandshakeMode = HandshakeMode.TrustedReconnect
            return trustedSessionResolver.resolvePreferredSession().getOrElse { error ->
                stored ?: throw error
            }
        }

        activeHandshakeMode = if (stored?.macDeviceId != null) HandshakeMode.TrustedReconnect else HandshakeMode.QrBootstrap
        return stored?.takeIf { it.sessionId == sessionId && it.relayUrl == url }
            ?: stored
            ?: throw IllegalStateException("Pairing metadata is missing; pair with QR before connecting")
    }

    private fun onTransportConnected() {
        val session = activeSession ?: secureStore.getRelaySession()
        if (session == null) {
            realtimeTransport.markError("Missing relay session metadata")
            return
        }
        val pairingPayload = trustedSessionResolver.pairingPayloadForStoredSession(session)
        when (val result = secureTransportManager.initiateHandshake(pairingPayload, activeHandshakeMode)) {
            is SecureTransportManager.HandshakeResult.ClientHelloReady -> {
                if (!realtimeTransport.sendRaw(result.clientHelloJson)) {
                    realtimeTransport.markError("Failed to send clientHello")
                }
            }
            is SecureTransportManager.HandshakeResult.RecoveryRequired -> realtimeTransport.markError(result.message)
            is SecureTransportManager.HandshakeResult.Error -> realtimeTransport.markError(result.message)
            else -> Unit
        }
    }

    private fun handleInboundMessage(rawText: String) {
        when (val frame = messageFramer.decodeInbound(rawText)) {
            is InboundFrame.ServerHelloFrame -> handleServerHello(rawText)
            is InboundFrame.SecureReadyFrame -> handleSecureReady(rawText, frame.value)
            is InboundFrame.SecureErrorFrame -> realtimeTransport.markError(frame.value.message)
            is InboundFrame.EncryptedEnvelopeFrame -> handleEncryptedEnvelope(frame.value)
            is InboundFrame.RpcFrame -> resolveRpc(frame.value)
            else -> Unit
        }
    }

    private fun handleServerHello(rawText: String) {
        when (val result = secureTransportManager.processServerHello(rawText)) {
            is SecureTransportManager.HandshakeResult.ClientAuthReady -> {
                if (realtimeTransport.sendRaw(result.clientAuthJson)) {
                    realtimeTransport.markAuthenticated()
                } else {
                    realtimeTransport.markError("Failed to send clientAuth")
                }
            }
            is SecureTransportManager.HandshakeResult.RecoveryRequired -> realtimeTransport.markError(result.message)
            is SecureTransportManager.HandshakeResult.Error -> realtimeTransport.markError(result.message)
            else -> Unit
        }
    }

    private fun handleSecureReady(rawText: String, ready: com.remodex.protocol.SecureReady) {
        when (val result = secureTransportManager.processSecureReady(rawText)) {
            is SecureTransportManager.HandshakeResult.Success -> {
                val lastSequence = if (pendingValidatedPairingQr != null) {
                    0
                } else {
                    secureStore.getRelaySession()?.lastAppliedBridgeOutboundSeq ?: 0
                }
                val resumeState = ResumeState(
                    sessionId = ready.sessionId,
                    keyEpoch = ready.keyEpoch,
                    lastAppliedBridgeOutboundSeq = lastSequence,
                )
                if (!realtimeTransport.sendRaw(messageFramer.encodeResumeState(resumeState))) {
                    realtimeTransport.markError("Failed to send resume state")
                    return
                }

                pendingValidatedPairingQr?.let { validatedQr ->
                    pairingTrustBootstrapper.bootstrap(validatedQr).onFailure { error ->
                        pendingValidatedPairingQr = null
                        realtimeTransport.markError(error.message ?: "Failed to store trusted pairing")
                        return
                    }
                }
                pendingValidatedPairingQr = null
                realtimeTransport.markReady(lastSequence)
            }
            is SecureTransportManager.HandshakeResult.RecoveryRequired -> {
                pendingValidatedPairingQr = null
                realtimeTransport.markError(result.message)
            }
            is SecureTransportManager.HandshakeResult.Error -> {
                pendingValidatedPairingQr = null
                realtimeTransport.markError(result.message)
            }
            else -> Unit
        }
    }

    private fun handleEncryptedEnvelope(envelope: com.remodex.protocol.EncryptedEnvelope) {
        val plaintext = secureTransportManager.decryptMessage(envelope) ?: return
        val payload = messageFramer.decodePayload(plaintext)
        val bridgeOutboundSeq = payload.bridgeOutboundSeq
        if (bridgeOutboundSeq != null) {
            val lastApplied = secureStore.getRelaySession()?.lastAppliedBridgeOutboundSeq ?: 0
            if (bridgeOutboundSeq <= lastApplied) {
                return
            }
            secureStore.storeLastAppliedBridgeOutboundSeq(bridgeOutboundSeq)
        }
        resolveRpc(messageFramer.decodeRpc(payload.payloadText))
    }

    private fun resolveRpc(message: RPCMessage) {
        message.id?.let { requestId ->
            pendingRequests.remove(requestId)?.complete(message)
        }

        val event = parseConversationEvent(message) ?: return
        _conversationEvents.tryEmit(event)
    }

    private fun parseConversationEvent(message: RPCMessage): ConversationEvent? {
        val method = message.method ?: return null
        val payload = message.params ?: return null
        return when (method) {
            "thread/started",
            "thread/name/updated",
            "thread/status/changed",
            -> parseThreadEvent(payload)

            "item/agentMessage/delta",
            "item/fileChange/outputDelta",
            "item/toolCall/outputDelta",
            "item/commandExecution/outputDelta",
            -> parseMessageDeltaEvent(method, payload)

            "turn/completed",
            "turn/failed",
            "turn/diff/updated",
            -> parseMessageCompletedEvent(payload)

            else -> null
        }
    }

    private fun parseThreadEvent(payload: JsonObject): ConversationEvent.ThreadUpserted? {
        val thread = parseThreadFromPayload(payload) ?: return null
        return ConversationEvent.ThreadUpserted(thread)
    }

    private fun parseMessageDeltaEvent(method: String, payload: JsonObject): ConversationEvent.MessageDelta? {
        val threadId = payload.stringValue("threadId") ?: payload.stringValue("thread_id") ?: return null
        val itemId = payload.stringValue("itemId") ?: payload.stringValue("item_id")
        val turnId = payload.stringValue("turnId") ?: payload.stringValue("turn_id")
        val messageId = payload.stringValue("messageId")
            ?: itemId
            ?: turnId?.let { "assistant-$it" }
            ?: return null
        val delta = payload.stringValue("delta")
            ?: payload.stringValue("textDelta")
            ?: payload.stringValue("text")
            ?: payload.stringValue("content")
            ?: return null
        val createdAt = payload.longValue("createdAt") ?: System.currentTimeMillis()
        val orderIndex = payload.longValue("orderIndex") ?: createdAt
        return ConversationEvent.MessageDelta(
            threadId = threadId,
            messageId = messageId,
            delta = delta,
            createdAt = createdAt,
            turnId = turnId,
            itemId = itemId,
            orderIndex = orderIndex,
            kind = method.substringAfter("item/").substringBefore('/').ifBlank { "message" },
        )
    }

    private fun parseMessageCompletedEvent(payload: JsonObject): ConversationEvent.MessageCompleted? {
        val threadId = payload.stringValue("threadId") ?: payload.stringValue("thread_id") ?: return null
        val itemId = payload.stringValue("itemId") ?: payload.stringValue("item_id")
        val turnId = payload.stringValue("turnId") ?: payload.stringValue("turn_id")
        val messageId = payload.stringValue("messageId")
            ?: itemId
            ?: turnId?.let { "assistant-$it" }
            ?: return null
        val finalText = payload.stringValue("text")
            ?: payload.stringValue("content")
            ?: payload.stringValue("output")
        val createdAt = payload.longValue("createdAt") ?: System.currentTimeMillis()
        val orderIndex = payload.longValue("orderIndex") ?: createdAt
        return ConversationEvent.MessageCompleted(
            threadId = threadId,
            messageId = messageId,
            finalText = finalText,
            createdAt = createdAt,
            turnId = turnId,
            itemId = itemId,
            orderIndex = orderIndex,
        )
    }

    private suspend fun resolveInFlightTurnId(threadId: String): String? {
        val response = sendAndAwaitResponse(
            RPCMessage(
                id = generateRequestId("thread-read"),
                method = "thread/read",
                params = buildJsonObject {
                    put("threadId", threadId)
                    put("includeTurns", JsonPrimitive(true))
                },
            ),
        )
        val result = response.result?.jsonObject ?: return null
        val turns = result["turns"]?.jsonArray ?: return null
        return turns.firstNotNullOfOrNull { element ->
            val turn = element.jsonObject
            val status = turn.stringValue("status")
            val running = turn.booleanValue("isRunning") ?: turn.booleanValue("inFlight")
            if (running == true || status == "running" || status == "in_progress") {
                turn.stringValue("turnId") ?: turn.stringValue("id")
            } else {
                null
            }
        }
    }

    private fun parseThreadCollection(result: JsonElement?): List<ThreadSummary> {
        val root = result?.jsonObject ?: return emptyList()
        val array = when (val value = root["threads"]) {
            is JsonArray -> value
            else -> JsonArray(emptyList())
        }
        return array.mapNotNull { parseThreadFromPayload(it.jsonObject) }
    }

    private fun parseSingleThread(result: JsonElement?): ThreadSummary? {
        val root = result?.jsonObject ?: return null
        root["thread"]?.jsonObject?.let(::parseThreadFromPayload)?.let { return it }
        return parseThreadFromPayload(root)
    }

    private fun fallbackThreadFromPayload(result: JsonElement?): ThreadSummary? {
        val root = result?.jsonObject ?: return null
        val threadId = root.stringValue("threadId") ?: root.stringValue("id") ?: return null
        val now = System.currentTimeMillis()
        return ThreadSummary(
            id = threadId,
            title = root.stringValue("title") ?: "New chat",
            preview = root.stringValue("preview"),
            createdAt = root.longValue("createdAt") ?: now,
            updatedAt = root.longValue("updatedAt") ?: now,
            cwd = root.stringValue("cwd"),
            projectId = root.stringValue("projectId"),
            isArchived = root.booleanValue("isArchived") ?: false,
            model = root.stringValue("model") ?: "gpt-5.4",
            modelProvider = root.stringValue("modelProvider") ?: "pinkgreen",
            syncState = "synced",
        )
    }

    private fun parseThreadFromPayload(payload: JsonObject): ThreadSummary? {
        val threadId = payload.stringValue("threadId") ?: payload.stringValue("id") ?: return null
        val now = System.currentTimeMillis()
        return ThreadSummary(
            id = threadId,
            title = payload.stringValue("title") ?: payload.stringValue("name") ?: "New chat",
            preview = payload.stringValue("preview"),
            createdAt = payload.longValue("createdAt") ?: now,
            updatedAt = payload.longValue("updatedAt") ?: now,
            cwd = payload.stringValue("cwd"),
            projectId = payload.stringValue("projectId"),
            isArchived = payload.booleanValue("isArchived") ?: false,
            model = payload.stringValue("model") ?: "gpt-5.4",
            modelProvider = payload.stringValue("modelProvider") ?: "pinkgreen",
            syncState = payload.stringValue("syncState") ?: "synced",
        )
    }

    private fun parseTurnId(result: JsonElement?): String? {
        val root = result?.jsonObject ?: return null
        return root.stringValue("turnId")
            ?: root["turn"]?.jsonObject?.stringValue("id")
            ?: root["turn"]?.jsonObject?.stringValue("turnId")
    }

    private fun JsonObject.stringValue(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun JsonObject.longValue(key: String): Long? =
        stringValue(key)?.toLongOrNull()

    private fun JsonObject.booleanValue(key: String): Boolean? =
        stringValue(key)?.toBooleanStrictOrNull()

    private fun generateRequestId(prefix: String): String = "$prefix-${System.currentTimeMillis()}-${UUID.randomUUID()}"

    private fun failPendingRequests(reason: String) {
        val error = IllegalStateException(reason)
        pendingRequests.values.forEach { it.completeExceptionally(error) }
        pendingRequests.clear()
    }
}
