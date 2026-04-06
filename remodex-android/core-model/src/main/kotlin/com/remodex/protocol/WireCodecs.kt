package com.remodex.protocol

import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.serialization.encodeToString

private const val HANDSHAKE_DOMAIN = "remodex-e2ee-v1"
private const val CLIENT_AUTH_SUFFIX = "client-auth"
private const val TRUSTED_SESSION_RESOLVE_DOMAIN = "remodex-trusted-session-resolve-v1"

object WireCodecs {
    fun buildHandshakeTranscript(
        clientHello: ClientHello,
        serverHello: ServerHello,
    ): ByteArray {
        return lengthPrefixed(
            HANDSHAKE_DOMAIN.toByteArray(StandardCharsets.UTF_8),
            clientHello.sessionId.toByteArray(StandardCharsets.UTF_8),
            clientHello.protocolVersion.toString().toByteArray(StandardCharsets.UTF_8),
            ProtocolJson.canonical.encodeToString(HandshakeMode.serializer(), clientHello.handshakeMode)
                .trim('"')
                .toByteArray(StandardCharsets.UTF_8),
            serverHello.keyEpoch.toString().toByteArray(StandardCharsets.UTF_8),
            serverHello.macDeviceId.toByteArray(StandardCharsets.UTF_8),
            clientHello.phoneDeviceId.toByteArray(StandardCharsets.UTF_8),
            Base64.getDecoder().decode(serverHello.macIdentityPublicKey),
            Base64.getDecoder().decode(clientHello.phoneIdentityPublicKey),
            Base64.getDecoder().decode(serverHello.macEphemeralPublicKey),
            Base64.getDecoder().decode(clientHello.phoneEphemeralPublicKey),
            clientHello.clientNonce.toByteArray(StandardCharsets.UTF_8),
            serverHello.serverNonce.toByteArray(StandardCharsets.UTF_8),
            serverHello.expiresAtForTranscript.toString().toByteArray(StandardCharsets.UTF_8),
        )
    }

    fun buildClientAuthTranscript(
        clientHello: ClientHello,
        serverHello: ServerHello,
    ): ByteArray {
        return lengthPrefixed(
            buildHandshakeTranscript(clientHello, serverHello),
            CLIENT_AUTH_SUFFIX.toByteArray(StandardCharsets.UTF_8),
        )
    }

    fun buildTrustedSessionResolveTranscript(request: TrustedSessionResolveRequest): ByteArray {
        return lengthPrefixed(
            TRUSTED_SESSION_RESOLVE_DOMAIN.toByteArray(StandardCharsets.UTF_8),
            request.macDeviceId.toByteArray(StandardCharsets.UTF_8),
            request.phoneDeviceId.toByteArray(StandardCharsets.UTF_8),
            Base64.getDecoder().decode(request.phoneIdentityPublicKey),
            request.nonce.toByteArray(StandardCharsets.UTF_8),
            request.timestamp.toString().toByteArray(StandardCharsets.UTF_8),
        )
    }

    fun buildEnvelopeNonce(
        sender: EnvelopeSender,
        counter: Long,
    ): ByteArray {
        require(counter >= 0) { "counter must be monotonic and non-negative" }

        val nonce = ByteArray(12)
        nonce[0] = when (sender) {
            EnvelopeSender.Mac -> 1
            EnvelopeSender.Iphone -> 2
        }

        for (index in 0 until 8) {
            val shift = (7 - index) * 8
            nonce[index + 4] = ((counter ushr shift) and 0xFF).toByte()
        }

        return nonce
    }

    fun envelopeAad(): ByteArray = byteArrayOf()

    private fun lengthPrefixed(vararg parts: ByteArray): ByteArray {
        val capacity = parts.sumOf { 4 + it.size }
        val output = ByteArray(capacity)
        var offset = 0

        parts.forEach { part ->
            val size = part.size
            output[offset] = ((size ushr 24) and 0xFF).toByte()
            output[offset + 1] = ((size ushr 16) and 0xFF).toByte()
            output[offset + 2] = ((size ushr 8) and 0xFF).toByte()
            output[offset + 3] = (size and 0xFF).toByte()
            offset += 4
            part.copyInto(output, destinationOffset = offset)
            offset += size
        }

        return output
    }
}
