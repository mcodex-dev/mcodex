package com.remodex.security

import com.remodex.protocol.ClientAuth
import com.remodex.protocol.ClientHello
import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.EnvelopeSender
import com.remodex.protocol.HandshakeMode
import com.remodex.protocol.PairingQrPayload
import com.remodex.protocol.ProtocolJson
import com.remodex.protocol.SecureReady
import com.remodex.protocol.ServerHello
import com.remodex.protocol.TrustedSessionResolveRequest
import com.remodex.protocol.WireCodecs
import com.remodex.security.model.Ed25519PublicKey
import com.remodex.security.model.X25519KeyPair
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import java.util.Base64
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class SecureTransportManager @Inject constructor(
    private val secureStore: SecureStore,
    private val cryptoEngine: CryptoEngine,
) {
    private var pendingHandshake: PendingHandshake? = null
    private var currentSession: ActiveSecureSession? = null

    fun initializeIdentity(): PhoneIdentitySnapshot {
        val identity = cryptoEngine.getOrCreateIdentity()
        val deviceId = secureStore.getOrCreateDeviceId(::generateDeviceId)
        return PhoneIdentitySnapshot(
            deviceId = deviceId,
            publicKeyBase64 = identity.publicKey.encodeBase64(),
            createdAt = identity.createdAt,
        )
    }

    fun createTrustedSessionResolveRequest(
        macDeviceId: String,
        nonce: String,
        timestamp: Long,
    ): TrustedSessionResolveRequest {
        val identity = cryptoEngine.getOrCreateIdentity()
        val deviceId = secureStore.getOrCreateDeviceId(::generateDeviceId)
        val unsigned = TrustedSessionResolveRequest(
            macDeviceId = macDeviceId,
            phoneDeviceId = deviceId,
            phoneIdentityPublicKey = identity.publicKey.encodeBase64(),
            nonce = nonce,
            timestamp = timestamp,
            signature = "",
        )
        val transcript = WireCodecs.buildTrustedSessionResolveTranscript(unsigned)
        return unsigned.copy(signature = Base64.getEncoder().encodeToString(identity.sign(transcript)))
    }

    private fun generateDeviceId(): String {
        return "android-" + Base64.getUrlEncoder().withoutPadding()
            .encodeToString(cryptoEngine.generateSecureRandom(16))
    }

    fun initiateHandshake(
        qrPayload: PairingQrPayload,
        handshakeMode: HandshakeMode = HandshakeMode.QrBootstrap,
    ): HandshakeResult {
        return try {
            validatePairingQrPayload(qrPayload)
            val phoneIdentity = initializeIdentity()
            val ephemeralKeyPair = cryptoEngine.generateEphemeralKeyPair()
            val clientHello = ClientHello(
                protocolVersion = PROTOCOL_VERSION,
                sessionId = qrPayload.sessionId,
                handshakeMode = handshakeMode,
                phoneDeviceId = phoneIdentity.deviceId,
                phoneIdentityPublicKey = phoneIdentity.publicKeyBase64,
                phoneEphemeralPublicKey = ephemeralKeyPair.publicKey.encodeBase64(),
                clientNonce = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(cryptoEngine.generateSecureRandom(CLIENT_NONCE_BYTES)),
            )

            pendingHandshake = PendingHandshake(
                qrPayload = qrPayload,
                phoneIdentity = phoneIdentity,
                clientHello = clientHello,
                ephemeralKeyPair = ephemeralKeyPair,
            )

            HandshakeResult.ClientHelloReady(
                clientHelloJson = ProtocolJson.canonical.encodeToString(ClientHello.serializer(), clientHello),
            )
        } catch (error: SecureStoreRecoveryException) {
            HandshakeResult.RecoveryRequired(error.message ?: RECOVERY_REQUIRED_MESSAGE)
        } catch (error: Exception) {
            HandshakeResult.Error(error.message ?: "Failed to initiate handshake")
        }
    }

    fun processServerHello(
        serverHelloJson: String,
    ): HandshakeResult {
        return try {
            val pending = pendingHandshake ?: return HandshakeResult.Error("Handshake has not been initiated")
            val serverHello = ProtocolJson.canonical.decodeFromString<ServerHello>(serverHelloJson)
            validateServerHello(pending, serverHello)

            val transcript = WireCodecs.buildHandshakeTranscript(pending.clientHello, serverHello)
            val transcriptHash = cryptoEngine.sha256(transcript)
            val trustedMacKey = Ed25519PublicKey.decodeBase64(pending.qrPayload.macIdentityPublicKey)
            val signature = Base64.getDecoder().decode(serverHello.macSignature)

            if (!cryptoEngine.verify(signature, transcript, trustedMacKey)) {
                return HandshakeResult.Error("Invalid server signature")
            }

            val sharedSecret = cryptoEngine.generateSharedSecret(
                pending.ephemeralKeyPair.privateKey,
                com.remodex.security.model.X25519PublicKey.decodeBase64(serverHello.macEphemeralPublicKey),
            )

            val keys = cryptoEngine.deriveSessionKeys(
                sharedSecret = sharedSecret,
                transcriptHash = transcriptHash,
                phoneToMacInfo = buildSessionInfo(
                    sessionId = serverHello.sessionId,
                    macDeviceId = serverHello.macDeviceId,
                    phoneDeviceId = pending.phoneIdentity.deviceId,
                    keyEpoch = serverHello.keyEpoch,
                    direction = PHONE_TO_MAC_DIRECTION,
                ),
                macToPhoneInfo = buildSessionInfo(
                    sessionId = serverHello.sessionId,
                    macDeviceId = serverHello.macDeviceId,
                    phoneDeviceId = pending.phoneIdentity.deviceId,
                    keyEpoch = serverHello.keyEpoch,
                    direction = MAC_TO_PHONE_DIRECTION,
                ),
            )
            val identity = cryptoEngine.getOrCreateIdentity()
            val clientAuthTranscript = WireCodecs.buildClientAuthTranscript(pending.clientHello, serverHello)
            val clientAuth = ClientAuth(
                sessionId = serverHello.sessionId,
                phoneDeviceId = pending.phoneIdentity.deviceId,
                keyEpoch = serverHello.keyEpoch,
                phoneSignature = Base64.getEncoder().encodeToString(identity.sign(clientAuthTranscript)),
            )

            pendingHandshake = pending.copy(
                serverHello = serverHello,
                transcriptHash = transcriptHash,
                sessionKeys = keys,
            )

            HandshakeResult.ClientAuthReady(
                clientAuthJson = ProtocolJson.canonical.encodeToString(ClientAuth.serializer(), clientAuth),
                transcriptHash = transcriptHash,
            )
        } catch (error: SecureStoreRecoveryException) {
            HandshakeResult.RecoveryRequired(error.message ?: RECOVERY_REQUIRED_MESSAGE)
        } catch (error: Exception) {
            HandshakeResult.Error(error.message ?: "Failed to process serverHello")
        }
    }

    fun processSecureReady(secureReadyJson: String): HandshakeResult {
        return try {
            val pending = pendingHandshake ?: return HandshakeResult.Error("Missing pending handshake")
            val ready = ProtocolJson.canonical.decodeFromString<SecureReady>(secureReadyJson)
            val serverHello = pending.serverHello ?: return HandshakeResult.Error("Missing validated server hello")
            val keys = pending.sessionKeys ?: return HandshakeResult.Error("Missing derived session keys")

            require(ready.sessionId == serverHello.sessionId) { "Secure ready session mismatch" }
            require(ready.keyEpoch == serverHello.keyEpoch) { "Secure ready key epoch mismatch" }
            require(ready.macDeviceId == serverHello.macDeviceId) { "Secure ready mac device mismatch" }

            val summary = SecureSessionSummary(
                sessionId = ready.sessionId,
                macDeviceId = ready.macDeviceId,
                keyEpoch = ready.keyEpoch,
                transcriptHash = pending.transcriptHash ?: byteArrayOf(),
                establishedAt = System.currentTimeMillis(),
            )

            currentSession = ActiveSecureSession(
                summary = summary,
                keys = keys,
            )
            pendingHandshake = null

            HandshakeResult.Success(summary)
        } catch (error: Exception) {
            HandshakeResult.Error(error.message ?: "Failed to process secureReady")
        }
    }

    fun encryptMessage(plaintext: ByteArray): EncryptedEnvelope? {
        val session = currentSession ?: return null

        val counter = session.phoneOutboundCounter
        val nonce = WireCodecs.buildEnvelopeNonce(EnvelopeSender.Iphone, counter)
        val encrypted = cryptoEngine.aesGcmEncrypt(
            plaintext = plaintext,
            key = session.keys.phoneToMacKey,
            aad = WireCodecs.envelopeAad(),
            iv = nonce,
        )

        session.phoneOutboundCounter += 1

        return EncryptedEnvelope(
            sessionId = session.summary.sessionId,
            keyEpoch = session.summary.keyEpoch,
            sender = EnvelopeSender.Iphone,
            counter = counter,
            ciphertext = Base64.getEncoder().encodeToString(encrypted.ciphertext),
            tag = Base64.getEncoder().encodeToString(encrypted.tag),
        )
    }

    fun decryptMessage(envelope: EncryptedEnvelope): ByteArray? {
        val session = currentSession ?: return null

        if (envelope.sessionId != session.summary.sessionId || envelope.keyEpoch != session.summary.keyEpoch) {
            SecurityLog.w(
                "Ignoring envelope with mismatched session metadata sessionId=%s epoch=%s",
                SecurityLog.redact(envelope.sessionId),
                envelope.keyEpoch,
            )
            return null
        }

        if (envelope.sender != EnvelopeSender.Mac) {
            SecurityLog.w("Ignoring envelope from unexpected sender=%s", envelope.sender)
            return null
        }

        if (envelope.counter <= session.macInboundCounter) {
            SecurityLog.w("Replay detected for counter=%s", envelope.counter)
            return null
        }

        return try {
            val plaintext = cryptoEngine.aesGcmDecrypt(
                ciphertext = decodeBase64OrNull(envelope.ciphertext) ?: return null,
                key = session.keys.macToPhoneKey,
                iv = WireCodecs.buildEnvelopeNonce(envelope.sender, envelope.counter),
                tag = decodeBase64OrNull(envelope.tag) ?: return null,
                aad = WireCodecs.envelopeAad(),
            )
            session.macInboundCounter = envelope.counter
            plaintext
        } catch (error: InvalidCiphertextException) {
            SecurityLog.w(error, "Failed to decrypt authenticated envelope for session=%s", SecurityLog.redact(envelope.sessionId))
            null
        }
    }

    fun validatePairingQrPayload(qrPayload: PairingQrPayload, nowMillis: Long = System.currentTimeMillis()) {
        require(qrPayload.v == PROTOCOL_VERSION_QR) { "Unsupported pairing QR version" }
        require(qrPayload.relay.isNotBlank()) { "Pairing QR is missing relay URL" }
        require(qrPayload.sessionId.isNotBlank()) { "Pairing QR is missing session ID" }
        require(qrPayload.macDeviceId.isNotBlank()) { "Pairing QR is missing mac device ID" }
        require(qrPayload.macIdentityPublicKey.isNotBlank()) { "Pairing QR is missing mac identity key" }
        require(qrPayload.expiresAt + CLOCK_SKEW_TOLERANCE_MS >= nowMillis) { "Pairing QR has expired" }
    }

    private fun validateServerHello(
        pending: PendingHandshake,
        serverHello: ServerHello,
    ) {
        require(serverHello.protocolVersion == PROTOCOL_VERSION) { "Unsupported server protocol version" }
        require(serverHello.sessionId == pending.clientHello.sessionId) { "Server hello session mismatch" }
        require(serverHello.handshakeMode == pending.clientHello.handshakeMode) { "Server hello handshake mode mismatch" }
        require(serverHello.clientNonce == pending.clientHello.clientNonce) { "Server hello client nonce mismatch" }
        require(serverHello.macDeviceId == pending.qrPayload.macDeviceId) { "Unexpected mac device id" }
        require(serverHello.expiresAtForTranscript + CLOCK_SKEW_TOLERANCE_MS >= System.currentTimeMillis()) {
            "Server hello transcript expired"
        }

        val expectedMacKey = Base64.getDecoder().decode(pending.qrPayload.macIdentityPublicKey)
        val actualMacKey = Base64.getDecoder().decode(serverHello.macIdentityPublicKey)
        require(cryptoEngine.constantTimeEquals(expectedMacKey, actualMacKey)) {
            "Unexpected mac identity public key"
        }
    }

    private fun decodeBase64OrNull(value: String): ByteArray? {
        return try {
            Base64.getDecoder().decode(value)
        } catch (error: IllegalArgumentException) {
            SecurityLog.w(error, "Rejected malformed base64 payload")
            null
        }
    }

    private fun buildSessionInfo(
        sessionId: String,
        macDeviceId: String,
        phoneDeviceId: String,
        keyEpoch: Int,
        direction: String,
    ): ByteArray {
        return listOf(
            HANDSHAKE_TAG,
            sessionId,
            macDeviceId,
            phoneDeviceId,
            keyEpoch.toString(),
            direction,
        ).joinToString(SEPARATOR).toByteArray(Charsets.UTF_8)
    }

    data class SecureSessionSummary(
        val sessionId: String,
        val macDeviceId: String,
        val keyEpoch: Int,
        val transcriptHash: ByteArray,
        val establishedAt: Long,
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is SecureSessionSummary) return false

            return sessionId == other.sessionId &&
                macDeviceId == other.macDeviceId &&
                keyEpoch == other.keyEpoch &&
                transcriptHash.contentEquals(other.transcriptHash) &&
                establishedAt == other.establishedAt
        }

        override fun hashCode(): Int {
            var result = sessionId.hashCode()
            result = 31 * result + macDeviceId.hashCode()
            result = 31 * result + keyEpoch
            result = 31 * result + transcriptHash.contentHashCode()
            result = 31 * result + establishedAt.hashCode()
            return result
        }
    }

    sealed class HandshakeResult {
        data class ClientHelloReady(val clientHelloJson: String) : HandshakeResult()
        data class ClientAuthReady(
            val clientAuthJson: String,
            val transcriptHash: ByteArray,
        ) : HandshakeResult()

        data class Success(val session: SecureSessionSummary) : HandshakeResult()
        data class RecoveryRequired(val message: String) : HandshakeResult()
        data class Error(val message: String) : HandshakeResult()
    }

    private data class PendingHandshake(
        val qrPayload: PairingQrPayload,
        val phoneIdentity: PhoneIdentitySnapshot,
        val clientHello: ClientHello,
        val ephemeralKeyPair: X25519KeyPair,
        val serverHello: ServerHello? = null,
        val transcriptHash: ByteArray? = null,
        val sessionKeys: SessionKeys? = null,
    )

    private data class ActiveSecureSession(
        val summary: SecureSessionSummary,
        val keys: SessionKeys,
        var phoneOutboundCounter: Long = 0,
        var macInboundCounter: Long = -1,
    )

    companion object {
        private const val CLOCK_SKEW_TOLERANCE_MS = 60_000L
        private const val HANDSHAKE_TAG = "remodex-e2ee-v1"
        private const val MAC_TO_PHONE_DIRECTION = "macToPhone"
        
        private const val CLIENT_NONCE_BYTES = 16
        private const val PROTOCOL_VERSION = 1
        private const val PROTOCOL_VERSION_QR = 2
        private const val PHONE_TO_MAC_DIRECTION = "phoneToMac"
        private const val RECOVERY_REQUIRED_MESSAGE = "Secure identity was invalidated; re-pair is required."
        private const val SEPARATOR = "|"
    }
}
