package com.remodex.data.session

import com.remodex.network.CertificatePinning
import com.remodex.network.MessageFramer
import com.remodex.protocol.PairingQrPayload
import com.remodex.protocol.ProtocolJson
import com.remodex.protocol.TrustedSessionResolveErrorResponse
import com.remodex.protocol.TrustedSessionResolveSuccessResponse
import com.remodex.security.SecureStore
import com.remodex.security.SecureTransportManager
import com.remodex.security.model.CodexTrustedMacRecord
import com.remodex.security.model.CodexTrustedMacRegistry
import com.remodex.security.model.RelaySessionMetadata
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

@Singleton
class RelayCertificatePinProvider @Inject constructor() {
    fun pinsFor(url: String): List<String> = emptyList()
}

@Singleton
class TrustedSessionResolver @Inject constructor(
    private val secureStore: SecureStore,
    private val secureTransportManager: SecureTransportManager,
    private val messageFramer: MessageFramer,
    private val okHttpClient: OkHttpClient,
    private val relayCertificatePinProvider: RelayCertificatePinProvider,
) {
    suspend fun resolvePreferredSession(): Result<RelaySessionMetadata> = withContext(Dispatchers.IO) {
        runCatching {
            val registry = secureStore.getTrustedMacRegistry()
                ?: throw IllegalStateException("No trusted Mac is available for reconnect")
            val trustedMac = preferredTrustedMac(registry)
                ?: throw IllegalStateException("No trusted Mac is available for reconnect")
            val relayUrl = trustedMac.relayUrl ?: secureStore.getRelaySession()?.relayUrl
                ?: throw IllegalStateException("Trusted Mac relay URL is missing")
            val resolveUrl = messageFramer.trustedSessionResolveUrl(relayUrl)
                ?: throw IllegalStateException("Trusted-session resolve URL is invalid")
            val requestPayload = secureTransportManager.createTrustedSessionResolveRequest(
                macDeviceId = trustedMac.deviceId,
                nonce = java.util.UUID.randomUUID().toString(),
                timestamp = System.currentTimeMillis(),
            )
            val body = ProtocolJson.canonical.encodeToString(
                com.remodex.protocol.TrustedSessionResolveRequest.serializer(),
                requestPayload,
            )
            val httpUrl = resolveUrl.toHttpUrl()
            val client = CertificatePinning.apply(
                okHttpClient,
                httpUrl,
                relayCertificatePinProvider.pinsFor(resolveUrl),
            ).getOrThrow()
            val request = Request.Builder()
                .url(httpUrl)
                .post(body.toRequestBody("application/json".toMediaType()))
                .build()

            client.newCall(request).execute().use { response ->
                val payload = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    val resolved = ProtocolJson.canonical.decodeFromString(
                        TrustedSessionResolveSuccessResponse.serializer(),
                        payload,
                    )
                    val metadata = RelaySessionMetadata(
                        relayUrl = relayUrl,
                        sessionId = resolved.sessionId,
                        macDeviceId = resolved.macDeviceId,
                        macIdentityPublicKey = resolved.macIdentityPublicKey,
                        protocolVersion = SECURE_PROTOCOL_VERSION,
                        lastAppliedBridgeOutboundSeq = if (secureStore.getRelaySession()?.sessionId == resolved.sessionId) {
                            secureStore.getRelaySession()?.lastAppliedBridgeOutboundSeq ?: 0
                        } else {
                            0
                        },
                    )
                    secureStore.storeRelaySession(metadata)
                    secureStore.storeTrustedMacRegistry(
                        registry.withResolvedMac(
                            trustedMac.copy(
                                relayUrl = relayUrl,
                                identityPublicKeyBase64 = resolved.macIdentityPublicKey,
                                lastResolvedSessionId = resolved.sessionId,
                                lastResolvedAt = System.currentTimeMillis(),
                                lastUsedAt = System.currentTimeMillis(),
                            ),
                        ),
                    )
                    metadata
                } else {
                    val error = runCatching {
                        ProtocolJson.canonical.decodeFromString(
                            TrustedSessionResolveErrorResponse.serializer(),
                            payload,
                        )
                    }.getOrNull()
                    val message = when (error?.code) {
                        "phone_not_trusted", "invalid_signature" -> "This Android device is no longer trusted by the Mac. Scan a new QR code to reconnect."
                        "session_unavailable" -> "The saved Mac session is temporarily unavailable. If you restarted the bridge, scan the new QR code."
                        else -> error?.error ?: "Trusted-session resolve failed"
                    }
                    throw IllegalStateException(message)
                }
            }
        }
    }

    fun pairingPayloadForStoredSession(session: RelaySessionMetadata): PairingQrPayload {
        return PairingQrPayload(
            relay = session.relayUrl,
            sessionId = session.sessionId,
            macDeviceId = session.macDeviceId,
            macIdentityPublicKey = session.macIdentityPublicKey,
            expiresAt = Long.MAX_VALUE,
        )
    }

    private fun preferredTrustedMac(registry: CodexTrustedMacRegistry): CodexTrustedMacRecord? {
        return registry.trustedMacs.firstOrNull { it.deviceId == registry.primaryMacId }
            ?: registry.trustedMacs.firstOrNull()
    }

    private fun CodexTrustedMacRegistry.withResolvedMac(record: CodexTrustedMacRecord): CodexTrustedMacRegistry {
        val updated = trustedMacs.filterNot { it.deviceId == record.deviceId } + record
        return copy(trustedMacs = updated, primaryMacId = primaryMacId ?: record.deviceId)
    }

    companion object {
        private const val SECURE_PROTOCOL_VERSION = 1
    }
}
