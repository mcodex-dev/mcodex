package com.remodex.security.model

import kotlinx.serialization.Serializable

/**
 * iPhone identity state stored in secure storage
 */
@Serializable
data class CodexPhoneIdentityState(
    val deviceId: String,
    val identityKeyPair: Ed25519KeyPairSerializable,
    val createdAt: Long
)

@Serializable
data class Ed25519KeyPairSerializable(
    val publicKeyBase64: String,
    val privateKeyBase64: String
)

/**
 * Trusted Mac record for paired devices
 */
@Serializable
data class CodexTrustedMacRecord(
    val deviceId: String,
    val identityPublicKeyBase64: String,
    val relayUrl: String? = null,
    val nickname: String? = null,
    val pairedAt: Long,
    val lastResolvedSessionId: String? = null,
    val lastResolvedAt: Long? = null,
    val lastUsedAt: Long? = null,
)

/**
 * Registry of all trusted Mac devices
 */
@Serializable
data class CodexTrustedMacRegistry(
    val trustedMacs: List<CodexTrustedMacRecord>,
    val primaryMacId: String?
)

@Serializable
data class RelaySessionMetadata(
    val relayUrl: String,
    val sessionId: String,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val protocolVersion: Int,
    val lastAppliedBridgeOutboundSeq: Long = 0,
)

/**
 * Secure session state after handshake
 */
@Serializable
data class CodexSecureSession(
    val sessionId: String,
    val macDeviceId: String,
    val phoneToMacKeyBase64: String,
    val macToPhoneKeyBase64: String,
    val phoneOutboundCounter: Long = 0,
    val macInboundCounter: Long = 0,
    val establishedAt: Long
)

/**
 * Secure handshake state during connection
 */
data class SecureHandshakeState(
    val ephemeralKeyPair: X25519KeyPair,
    val macEphemeralPublicKey: X25519PublicKey? = null,
    val sharedSecret: ByteArray? = null,
    val phoneToMacKey: ByteArray? = null,
    val macToPhoneKey: ByteArray? = null,
    val transcript: ByteArray? = null,
    val phoneOutboundCounter: Long = 0,
    val macInboundCounter: Long = 0
)
