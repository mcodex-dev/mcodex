package com.remodex.security

import com.remodex.protocol.EncryptedEnvelope
import com.remodex.protocol.EnvelopeSender
import com.remodex.protocol.HandshakeMode
import com.remodex.protocol.PairingQrPayload
import com.remodex.protocol.ProtocolJson
import com.remodex.protocol.ServerHello
import java.util.Base64
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SecureTransportManagerTest {
    @Test
    fun `pairing qr validation rejects expired payload`() {
        val manager = SecureTransportManager(testSecureStore(), Ed25519X25519Engine(testSecureStore()))

        try {
            manager.validatePairingQrPayload(validQrPayload(expiresAt = 1L), nowMillis = 120_000L)
            org.junit.Assert.fail("Expired QR must be rejected")
        } catch (error: IllegalArgumentException) {
            assertTrue(error.message!!.contains("expired"))
        }
    }

    @Test
    fun `process server hello rejects unsupported protocol version`() {
        val secureStore = testSecureStore()
        val engine = Ed25519X25519Engine(secureStore)
        val manager = SecureTransportManager(secureStore, engine)
        val qrPayload = validQrPayload()

        val clientHelloJson = when (val result = manager.initiateHandshake(qrPayload, HandshakeMode.TrustedReconnect)) {
            is SecureTransportManager.HandshakeResult.ClientHelloReady -> result.clientHelloJson
            else -> error("Expected client hello")
        }
        val clientHello = ProtocolJson.canonical.decodeFromString(
            com.remodex.protocol.ClientHello.serializer(),
            clientHelloJson,
        )

        val serverHello = ServerHello(
            protocolVersion = 99,
            sessionId = clientHello.sessionId,
            handshakeMode = clientHello.handshakeMode,
            macDeviceId = qrPayload.macDeviceId,
            macIdentityPublicKey = qrPayload.macIdentityPublicKey,
            macEphemeralPublicKey = Base64.getEncoder().encodeToString(engine.generateEphemeralKeyPair().publicKey.bytes),
            serverNonce = "server-nonce",
            keyEpoch = 0,
            expiresAtForTranscript = System.currentTimeMillis() + 60_000L,
            macSignature = Base64.getEncoder().encodeToString(ByteArray(64)),
            clientNonce = clientHello.clientNonce,
        )

        val result = manager.processServerHello(
            ProtocolJson.canonical.encodeToString(ServerHello.serializer(), serverHello),
        )

        assertTrue(result is SecureTransportManager.HandshakeResult.Error)
        assertTrue((result as SecureTransportManager.HandshakeResult.Error).message.contains("protocol version"))
    }

    @Test
    fun `derive session keys matches ios bridge info prefix`() {
        val engine = Ed25519X25519Engine(testSecureStore())
        val sharedSecret = ByteArray(32) { index -> (index + 1).toByte() }
        val transcriptHash = engine.sha256("transcript".encodeToByteArray())
        val prefix = "remodex-e2ee-v1|session-123|mac-1|phone-1|7"

        val keys = engine.deriveSessionKeys(
            sharedSecret = sharedSecret,
            transcriptHash = transcriptHash,
            phoneToMacInfo = "$prefix|phoneToMac".encodeToByteArray(),
            macToPhoneInfo = "$prefix|macToPhone".encodeToByteArray(),
        )

        val expectedPhone = engine.hkdfSha256(
            ikm = sharedSecret,
            salt = transcriptHash,
            info = "$prefix|phoneToMac".encodeToByteArray(),
            length = 32,
        )
        val expectedMac = engine.hkdfSha256(
            ikm = sharedSecret,
            salt = transcriptHash,
            info = "$prefix|macToPhone".encodeToByteArray(),
            length = 32,
        )

        assertEquals(expectedPhone.toHex(), keys.phoneToMacKey.toHex())
        assertEquals(expectedMac.toHex(), keys.macToPhoneKey.toHex())
    }

    @Test
    fun `decrypt message rejects malformed base64 envelope`() {
        val secureStore = testSecureStore()
        val engine = Ed25519X25519Engine(secureStore)
        val manager = SecureTransportManager(secureStore, engine)
        val sessionField = SecureTransportManager::class.java.getDeclaredField("currentSession")
        sessionField.isAccessible = true
        val summary = SecureTransportManager.SecureSessionSummary(
            sessionId = "session-123",
            macDeviceId = "mac-1",
            keyEpoch = 0,
            transcriptHash = ByteArray(32),
            establishedAt = 1L,
        )
        val activeSessionClass = Class.forName("com.remodex.security.SecureTransportManager\$ActiveSecureSession")
        val constructor = activeSessionClass.getDeclaredConstructor(
            SecureTransportManager.SecureSessionSummary::class.java,
            SessionKeys::class.java,
            java.lang.Long.TYPE,
            java.lang.Long.TYPE,
        )
        constructor.isAccessible = true
        val activeSession = constructor.newInstance(
            summary,
            SessionKeys(ByteArray(32), ByteArray(32)),
            0L,
            -1L,
        )
        sessionField.set(manager, activeSession)

        val envelope = EncryptedEnvelope(
            sessionId = "session-123",
            keyEpoch = 0,
            sender = EnvelopeSender.Mac,
            counter = 0,
            ciphertext = "***not-base64***",
            tag = "also-not-base64",
        )

        assertNull(manager.decryptMessage(envelope))
    }

    private fun validQrPayload(expiresAt: Long = System.currentTimeMillis() + 120_000L): PairingQrPayload {
        return PairingQrPayload(
            relay = "wss://relay.example/relay",
            sessionId = "session-123",
            macDeviceId = "mac-1",
            macIdentityPublicKey = Base64.getEncoder().encodeToString(ByteArray(32) { index -> index.toByte() }),
            expiresAt = expiresAt,
        )
    }
}
