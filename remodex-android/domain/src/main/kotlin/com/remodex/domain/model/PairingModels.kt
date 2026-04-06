package com.remodex.domain.model

data class ValidatedPairingQr(
    val relayUrl: String,
    val sessionId: String,
    val macDeviceId: String,
    val macIdentityPublicKey: String,
    val expiresAt: Long,
)
