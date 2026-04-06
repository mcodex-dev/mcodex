package com.remodex.ui.screens

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.remodex.pairing.PairingFailureReason
import com.remodex.pairing.PairingPhase
import com.remodex.pairing.PairingUiState
import com.remodex.security.BiometricHelper
import com.remodex.ui.viewmodel.QRScannerViewModel
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PairingFailurePathTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun expiredQrShowsClearRecoveryAction() {
        composeRule.setContent {
            QRScannerScreen(
                state = PairingUiState(
                    phase = PairingPhase.FAILED,
                    headline = "Pairing needs attention",
                    detail = "This pairing QR code has expired. Generate a new one from the Mac bridge.",
                    failureReason = PairingFailureReason.EXPIRED_QR,
                    primaryActionLabel = "Scan again",
                ),
                showScanner = false,
                onQRCodeScanned = {},
                onPrimaryAction = {},
                onSecondaryAction = {},
                onDismissError = {},
            )
        }

        composeRule.onNodeWithText("This pairing QR code has expired. Generate a new one from the Mac bridge.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Scan again").assertIsDisplayed()
    }

    @Test
    fun revokedSessionOffersForgetCurrentMacRecovery() {
        val pairingRepository = FakePairingRepository(
            reconnectHandler = {
                pairingState.value = PairingUiState(
                    phase = PairingPhase.FAILED,
                    headline = "Pairing needs attention",
                    detail = "This Android device is no longer trusted by the Mac. Scan a new QR code to reconnect.",
                    failureReason = PairingFailureReason.SESSION_REVOKED,
                    primaryActionLabel = "Scan again",
                    secondaryActionLabel = "Forget current Mac",
                    requiresBiometricRePair = true,
                )
                Result.failure(IllegalStateException("This Android device is no longer trusted by the Mac. Scan a new QR code to reconnect."))
            },
            savedPairing = true,
        )
        val viewModel = QRScannerViewModel(
            pairingRepository = pairingRepository,
            settingsRepository = FakeSettingsRepository(),
            biometricHelper = BiometricHelper(ApplicationProvider.getApplicationContext()),
        )

        composeRule.setContent {
            OnboardingScreen(
                onFinish = {},
                onOpenScanner = {},
                viewModel = viewModel,
            )
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            pairingRepository.pairingState.value.phase == PairingPhase.FAILED
        }

        composeRule.onNodeWithText("This Android device is no longer trusted by the Mac. Scan a new QR code to reconnect.")
            .assertIsDisplayed()
        composeRule.onNodeWithText("Forget current Mac").performClick()

        assertTrue(pairingRepository.clearSavedPairingCalled)
    }
}
