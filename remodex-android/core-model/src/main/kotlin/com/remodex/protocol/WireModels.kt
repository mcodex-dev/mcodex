package com.remodex.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

@Serializable
data class PairingQrPayload(
    val v: Int = 2,
    val relay: String,
    val sessionId: String,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val expiresAt: Long
)

@Serializable
data class TrustedSessionResolveRequest(
    val macDeviceId: String,
    val phoneDeviceId: String,
    val phoneIdentityPublicKey: String,
    val nonce: String,
    val timestamp: Long,
    val signature: String
)

@Serializable
data class TrustedSessionResolveSuccessResponse(
    val ok: Boolean = true,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val displayName: String? = null,
    val sessionId: String
)

@Serializable
data class TrustedSessionResolveErrorResponse(
    val ok: Boolean = false,
    val error: String,
    val code: String
)

@Serializable
enum class HandshakeMode {
    @SerialName("qr_bootstrap")
    QrBootstrap,

    @SerialName("trusted_reconnect")
    TrustedReconnect,
}

@Serializable
data class ClientHello(
    val kind: String = "clientHello",
    val protocolVersion: Int,
    val sessionId: String,
    val handshakeMode: HandshakeMode,
    val phoneDeviceId: String,
    val phoneIdentityPublicKey: String,
    val phoneEphemeralPublicKey: String,
    val clientNonce: String,
)

@Serializable
data class ServerHello(
    val kind: String = "serverHello",
    val protocolVersion: Int,
    val sessionId: String,
    val handshakeMode: HandshakeMode,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val macEphemeralPublicKey: String,
    val serverNonce: String,
    val keyEpoch: Int,
    val expiresAtForTranscript: Long,
    val macSignature: String,
    val clientNonce: String? = null,
)

@Serializable
data class ClientAuth(
    val kind: String = "clientAuth",
    val sessionId: String,
    val phoneDeviceId: String,
    val keyEpoch: Int,
    val phoneSignature: String,
)

@Serializable
data class SecureReady(
    val kind: String = "secureReady",
    val sessionId: String,
    val keyEpoch: Int,
    val macDeviceId: String,
)

@Serializable
data class ResumeState(
    val kind: String = "resumeState",
    val sessionId: String,
    val keyEpoch: Int,
    val lastAppliedBridgeOutboundSeq: Long,
)

@Serializable
data class SecureError(
    val kind: String = "secureError",
    val code: String,
    val message: String,
)

@Serializable
enum class EnvelopeSender {
    @SerialName("iphone")
    Iphone,

    @SerialName("mac")
    Mac,
}

@Serializable
data class EncryptedEnvelope(
    val kind: String = "encryptedEnvelope",
    val v: Int = 1,
    val sessionId: String,
    val keyEpoch: Int,
    val sender: EnvelopeSender,
    val counter: Long,
    val ciphertext: String,
    val tag: String,
)

@Serializable
data class EncryptedPayload(
    val bridgeOutboundSeq: Long? = null,
    val payloadText: String,
)

@Serializable
data class JsonRpcWireMessage(
    val jsonrpc: String = "2.0",
    val id: JsonElement? = null,
    val method: String? = null,
    val params: JsonElement? = null,
    val result: JsonElement? = null,
    val error: JsonRpcWireError? = null,
)

@Serializable
data class JsonRpcWireError(
    val code: Int,
    val message: String,
    val data: JsonElement? = null,
)

object ProtocolErrorCodes {
    val trustedSessionResolve = listOf(
        "invalid_request",
        "resolve_request_expired",
        "resolve_request_replayed",
        "session_unavailable",
        "phone_not_trusted",
        "invalid_signature",
        "invalid_json",
        "body_too_large",
        "rate_limited",
        "internal_error",
    )

    val secureError = listOf(
        "update_required",
        "invalid_client_hello",
        "invalid_handshake_mode",
        "expired_qr",
        "invalid_server_hello",
        "invalid_server_signature",
        "invalid_client_auth",
        "invalid_client_signature",
        "secure_channel_unavailable",
        "invalid_envelope",
        "replayed_counter",
        "decrypt_failed",
        "invalid_payload",
    )

    val relayCloseCodes = mapOf(
        "invalid_session_or_role" to 4000,
        "previous_mac_replaced" to 4001,
        "session_unavailable_or_mac_disconnected" to 4002,
        "previous_phone_replaced" to 4003,
        "mac_temporarily_unavailable" to 4004,
    )
}
