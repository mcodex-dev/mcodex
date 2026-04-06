package com.remodex.data.session

import com.remodex.pairing.PairingFailureReason
import com.remodex.pairing.PairingPhase
import com.remodex.pairing.PairingUiState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class PairingStateMachine @Inject constructor() {
    private val _state = MutableStateFlow(PairingUiState())
    val state: StateFlow<PairingUiState> = _state.asStateFlow()

    fun beginScanner() {
        _state.value = PairingUiState(
            phase = PairingPhase.SCANNING,
            headline = "Scan the pairing QR",
            detail = "Point your camera at the QR code shown by Remodex on your Mac.",
            primaryActionLabel = "Scanning…",
        )
    }

    fun validating() {
        _state.value = PairingUiState(
            phase = PairingPhase.VALIDATING,
            headline = "Checking the QR code",
            detail = "Verifying version, expiry, and trusted Mac identity before opening the secure channel.",
            canOpenScanner = false,
        )
    }

    fun handshaking(detail: String) {
        _state.value = PairingUiState(
            phase = PairingPhase.HANDSHAKING,
            headline = "Securing the connection",
            detail = detail,
            canOpenScanner = false,
        )
    }

    fun connected(detail: String) {
        _state.value = PairingUiState(
            phase = PairingPhase.CONNECTED,
            headline = "Paired successfully",
            detail = detail,
            primaryActionLabel = "Continue",
            isTerminal = true,
        )
    }

    fun failed(
        reason: PairingFailureReason,
        detail: String,
        primaryActionLabel: String,
        secondaryActionLabel: String? = null,
        requiresBiometricRePair: Boolean = false,
    ) {
        _state.value = PairingUiState(
            phase = PairingPhase.FAILED,
            headline = "Pairing needs attention",
            detail = detail,
            failureReason = reason,
            primaryActionLabel = primaryActionLabel,
            secondaryActionLabel = secondaryActionLabel,
            requiresBiometricRePair = requiresBiometricRePair,
            canOpenScanner = true,
            isTerminal = true,
        )
    }

    fun clearFailure() {
        _state.value = PairingUiState()
    }
}
