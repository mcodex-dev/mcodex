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
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryLevel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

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
        pairingFlowLog(
            step = "QR scanned",
            detail = "length=${qrValue.length}",
        )
        viewModelScope.launch {
            try {
                pairWithQrCodeUseCase(qrValue)
                    .onSuccess {
                        pairingFlowLog(step = "pairing success", detail = "Onboarding completion requested")
                        completeOnboardingSafely(step = "pairing onboarding completion failed")
                    }
                    .onFailure { error ->
                        pairingFlowLog(
                            step = "pairing failed reason",
                            detail = error.message ?: "QR scan pairing request failed",
                            throwable = error,
                            sentryLevel = SentryLevel.ERROR,
                            captureEvent = true,
                            captureException = true,
                        )
                    }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                pairingFlowLog(
                    step = "pairing failed reason",
                    detail = error.message ?: "QR scan pairing request failed",
                    throwable = error,
                    sentryLevel = SentryLevel.ERROR,
                    captureEvent = true,
                    captureException = true,
                )
            }
        }
    }

    fun attemptTrustedReconnect() {
        if (!pairingRepository.hasSavedPairing()) {
            return
        }
        viewModelScope.launch {
            try {
                pairingRepository.reconnectTrustedSession()
                    .onSuccess {
                        completeOnboardingSafely(step = "trusted reconnect onboarding completion failed")
                    }
            } catch (error: Throwable) {
                if (error is CancellationException) throw error
                pairingFlowLog(
                    step = "trusted reconnect failed reason",
                    detail = error.message ?: "Trusted reconnect failed",
                    throwable = error,
                    sentryLevel = SentryLevel.ERROR,
                    captureEvent = true,
                    captureException = true,
                )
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

    private suspend fun completeOnboardingSafely(step: String) {
        try {
            completeOnboardingUseCase()
        } catch (error: Throwable) {
            if (error is CancellationException) throw error
            pairingFlowLog(
                step = step,
                detail = error.message ?: "Finishing setup failed",
                throwable = error,
                sentryLevel = SentryLevel.ERROR,
                captureEvent = true,
                captureException = true,
            )
        }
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

private const val PAIRING_DEBUG_TAG = "PairingDebug"

private fun pairingFlowLog(
    step: String,
    detail: String? = null,
    throwable: Throwable? = null,
    sentryLevel: SentryLevel = SentryLevel.INFO,
    captureEvent: Boolean = false,
    captureException: Boolean = false,
) {
    val message = buildString {
        append("PairingFlow | ")
        append(step)
        if (!detail.isNullOrBlank()) {
            append(" | ")
            append(detail)
        }
    }
    if (throwable != null) {
        Timber.tag(PAIRING_DEBUG_TAG).w(throwable, message)
    } else {
        Timber.tag(PAIRING_DEBUG_TAG).d(message)
    }
    runCatching {
        val breadcrumb = Breadcrumb()
        breadcrumb.setCategory("pairing.flow")
        breadcrumb.setType("debug")
        breadcrumb.setLevel(sentryLevel)
        breadcrumb.setMessage(message)
        Sentry.addBreadcrumb(breadcrumb)
        if (captureException && throwable != null) {
            Sentry.captureException(throwable)
        }
        if (captureEvent) {
            Sentry.captureMessage(message)
        }
    }
}
