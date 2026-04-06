package com.remodex.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.model.SettingsState
import com.remodex.domain.model.UpdateSettingsRequest
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.repository.SettingsRepository
import com.remodex.pairing.PairingPhase
import com.remodex.pairing.PairingUiState
import com.remodex.security.BiometricHelper
import com.remodex.ui.viewmodel.QRScannerViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PairingHappyPathTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun freshPairSuccessCompletesOnboarding() {
        val pairingRepository = FakePairingRepository(
            pairHandler = {
                pairingState.value = PairingUiState(
                    phase = PairingPhase.CONNECTED,
                    headline = "Paired successfully",
                    detail = "Trusted pairing is ready.",
                )
                Result.success(Unit)
            },
        )
        val settingsRepository = FakeSettingsRepository()
        val viewModel = QRScannerViewModel(
            pairingRepository = pairingRepository,
            settingsRepository = settingsRepository,
            biometricHelper = BiometricHelper(ApplicationProvider.getApplicationContext()),
        )
        var completed = false

        composeRule.setContent {
            QRScannerScreen(
                onPairingComplete = { completed = true },
                viewModel = viewModel,
                showScanner = false,
            )
        }

        composeRule.runOnIdle {
            viewModel.onQRCodeScanned("fresh-qr")
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            completed && settingsRepository.completed.value
        }

        assertTrue(completed)
        assertTrue(settingsRepository.completed.value)
    }
}

class FakePairingRepository(
    private val pairHandler: suspend FakePairingRepository.() -> Result<Unit> = { Result.success(Unit) },
    private val reconnectHandler: suspend FakePairingRepository.() -> Result<Unit> = { Result.success(Unit) },
    private val savedPairing: Boolean = false,
) : PairingRepository {
    override val pairingState = MutableStateFlow(PairingUiState())
    var clearSavedPairingCalled = false

    override fun hasSavedPairing(): Boolean = savedPairing

    override suspend fun pairWithQr(qrValue: String): Result<Unit> = pairHandler()

    override suspend fun validateQr(qrValue: String): Result<ValidatedPairingQr> = Result.success(
        ValidatedPairingQr(
            relayUrl = "wss://relay.example/relay",
            sessionId = "session-1",
            macDeviceId = "mac-1",
            macIdentityPublicKey = "pub-key",
            expiresAt = Long.MAX_VALUE,
        ),
    )

    override suspend fun bootstrapTrust(validatedQr: ValidatedPairingQr): Result<Unit> = Result.success(Unit)

    override suspend fun reconnectTrustedSession(): Result<Unit> = reconnectHandler()

    override fun clearFailure() {
        pairingState.value = PairingUiState()
    }

    override fun beginScanner() {
        pairingState.value = PairingUiState(
            phase = PairingPhase.SCANNING,
            headline = "Scan the pairing QR",
            detail = "Point your camera at the QR code shown by Remodex on your Mac.",
        )
    }

    override fun clearSavedPairing() {
        clearSavedPairingCalled = true
        pairingState.value = PairingUiState(
            phase = PairingPhase.SCANNING,
            headline = "Scan the pairing QR",
            detail = "Point your camera at the QR code shown by Remodex on your Mac.",
        )
    }
}

class FakeSettingsRepository : SettingsRepository {
    val completed = MutableStateFlow(false)

    override val onboardingCompleted: Flow<Boolean> = completed
    override val reasoningEffort: Flow<String> = flowOf("medium")
    override val accessMode: Flow<String> = flowOf("on-request")

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        this.completed.value = completed
    }

    override suspend fun setReasoningEffort(effort: String) = Unit

    override suspend fun setAccessMode(mode: String) = Unit

    override fun observeSettings(): Flow<SettingsState> {
        return flowOf(SettingsState(onboardingCompleted = completed.value, reasoningEffort = "medium", accessMode = "on-request"))
    }

    override suspend fun updateSettings(update: UpdateSettingsRequest): Result<SettingsState> {
        return Result.success(
            SettingsState(
                onboardingCompleted = update.onboardingCompleted ?: completed.value,
                reasoningEffort = update.reasoningEffort ?: "medium",
                accessMode = update.accessMode ?: "on-request",
            ),
        )
    }
}
