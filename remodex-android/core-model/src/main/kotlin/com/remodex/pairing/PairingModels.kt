package com.remodex.pairing

enum class PairingPhase {
    IDLE,
    SCANNING,
    VALIDATING,
    HANDSHAKING,
    CONNECTED,
    FAILED,
}

enum class PairingFailureReason {
    INVALID_QR,
    EXPIRED_QR,
    DUPLICATE_SCAN,
    ALREADY_PAIRED,
    TRUST_CONFLICT,
    SESSION_REVOKED,
    KEYSTORE_INVALIDATED,
    UNSUPPORTED_QR,
    HANDSHAKE_FAILED,
    TRANSPORT_ERROR,
    UNKNOWN,
}

data class PairingUiState(
    val phase: PairingPhase = PairingPhase.IDLE,
    val headline: String = "Pair your Mac",
    val detail: String = "Scan the QR code from Remodex on your Mac to establish a trusted encrypted session.",
    val failureReason: PairingFailureReason? = null,
    val primaryActionLabel: String? = null,
    val secondaryActionLabel: String? = null,
    val requiresBiometricRePair: Boolean = false,
    val canOpenScanner: Boolean = true,
    val isTerminal: Boolean = false,
) {
    val isBusy: Boolean = phase == PairingPhase.VALIDATING || phase == PairingPhase.HANDSHAKING
}
