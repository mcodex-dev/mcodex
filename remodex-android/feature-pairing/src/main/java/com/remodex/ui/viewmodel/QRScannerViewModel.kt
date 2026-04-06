package com.remodex.ui.viewmodel

import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.pairing.PairingFailureReason
import com.remodex.pairing.PairingPhase
import com.remodex.pairing.PairingUiState
import com.remodex.security.BiometricHelper
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.usecase.CompleteOnboardingUseCase
import com.remodex.domain.usecase.PairWithQrCodeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class QRScannerViewModel @Inject constructor(
    private val pairingRepository: PairingRepository,
    private val pairWithQrCodeUseCase: PairWithQrCodeUseCase,
    private val completeOnboardingUseCase: CompleteOnboardingUseCase,
    private val biometricHelper: BiometricHelper,
) : ViewModel() {
    val pairingState: StateFlow<PairingUiState> = pairingRepository.pairingState

    val isPaired: StateFlow<Boolean> = pairingState
        .map { it.phase == PairingPhase.CONNECTED }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onQRCodeScanned(qrValue: String) {
        viewModelScope.launch {
            pairWithQrCodeUseCase(qrValue)
                .onSuccess {
                    completeOnboardingUseCase()
                }
        }
    }

    fun attemptTrustedReconnect() {
        if (!pairingRepository.hasSavedPairing()) {
            return
        }
        viewModelScope.launch {
            pairingRepository.reconnectTrustedSession()
                .onSuccess {
                    completeOnboardingUseCase()
                }
        }
    }

    fun beginScanner() {
        pairingRepository.beginScanner()
    }

    fun onPrimaryActionRequested(activity: FragmentActivity? = null) {
        val state = pairingState.value
        when (state.failureReason) {
            PairingFailureReason.TRUST_CONFLICT -> pairingRepository.clearSavedPairing()
            PairingFailureReason.ALREADY_PAIRED -> attemptTrustedReconnect()
            PairingFailureReason.KEYSTORE_INVALIDATED,
            PairingFailureReason.SESSION_REVOKED,
            -> authenticateForHighSecurityRepair(activity)
            else -> {
                pairingRepository.clearFailure()
                pairingRepository.beginScanner()
            }
        }
    }

    fun onSecondaryActionRequested() {
        pairingRepository.clearSavedPairing()
    }

    fun clearError() {
        pairingRepository.clearFailure()
    }

    private fun authenticateForHighSecurityRepair(activity: FragmentActivity?) {
        if (activity == null || !biometricHelper.isBiometricAvailable()) {
            pairingRepository.clearSavedPairing()
            return
        }
        biometricHelper.authenticate(
            activity = activity,
            title = "Confirm it's you",
            subtitle = "Authenticate before replacing the saved secure pairing",
            onSuccess = {
                pairingRepository.clearSavedPairing()
            },
            onError = { _, _ ->
                pairingRepository.clearFailure()
            },
        )
    }
}
        }
    }

    fun attemptTrustedReconnect() {
        if (!pairingRepository.hasSavedPairing()) {
            return
        }
        viewModelScope.launch {
            pairingRepository.reconnectTrustedSession()
                .onSuccess {
                    settingsRepository.setOnboardingCompleted(true)
                }
        }
    }

    fun beginScanner() {
        pairingRepository.beginScanner()
    }

    fun onPrimaryActionRequested(activity: FragmentActivity? = null) {
        val state = pairingState.value
        when (state.failureReason) {
            PairingFailureReason.TRUST_CONFLICT -> pairingRepository.clearSavedPairing()
            PairingFailureReason.ALREADY_PAIRED -> attemptTrustedReconnect()
            PairingFailureReason.KEYSTORE_INVALIDATED,
            PairingFailureReason.SESSION_REVOKED,
            -> authenticateForHighSecurityRepair(activity)
            else -> {
                pairingRepository.clearFailure()
                pairingRepository.beginScanner()
            }
        }
    }

    fun onSecondaryActionRequested() {
        pairingRepository.clearSavedPairing()
    }

    fun clearError() {
        pairingRepository.clearFailure()
    }

    private fun authenticateForHighSecurityRepair(activity: FragmentActivity?) {
        if (activity == null || !biometricHelper.isBiometricAvailable()) {
            pairingRepository.clearSavedPairing()
            return
        }
        biometricHelper.authenticate(
            activity = activity,
            title = "Confirm it’s you",
            subtitle = "Authenticate before replacing the saved secure pairing",
            onSuccess = {
                pairingRepository.clearSavedPairing()
            },
            onError = { _, _ ->
                pairingRepository.clearFailure()
            },
        )
    }
}
