package com.remodex.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.platform.LocalContext
import com.remodex.pairing.PairingPhase
import com.remodex.ui.viewmodel.QRScannerViewModel

@Composable
fun OnboardingScreen(
    onFinish: () -> Unit,
    onOpenScanner: () -> Unit,
    viewModel: QRScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.pairingState.collectAsState()
    val isPaired by viewModel.isPaired.collectAsState()
    val activity = LocalContext.current as? FragmentActivity

    LaunchedEffect(Unit) {
        viewModel.attemptTrustedReconnect()
    }

    LaunchedEffect(isPaired) {
        if (isPaired) {
            onFinish()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Welcome to Remodex",
                style = MaterialTheme.typography.headlineLarge,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Control Codex from your Android device",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            Text(
                text = "1. Install remodex on your Mac",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "2. Run remodex up on your Mac",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "3. Scan the QR code to pair",
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(24.dp))

            when (state.phase) {
                PairingPhase.HANDSHAKING, PairingPhase.VALIDATING -> {
                    CircularProgressIndicator()
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = state.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                    )
                }
                PairingPhase.FAILED -> {
                    Text(
                        text = state.detail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = { viewModel.onPrimaryActionRequested(activity) }, modifier = Modifier.fillMaxWidth()) {
                        Text(state.primaryActionLabel ?: "Try again")
                    }
                    state.secondaryActionLabel?.let { label ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = viewModel::onSecondaryActionRequested, modifier = Modifier.fillMaxWidth()) {
                            Text(label)
                        }
                    }
                }
                else -> Unit
            }

            Spacer(modifier = Modifier.height(48.dp))

            Button(
                onClick = {
                    if (state.phase == PairingPhase.CONNECTED) {
                        onFinish()
                    } else {
                        onOpenScanner()
                    }
                },
                modifier = Modifier.padding(horizontal = 32.dp)
            ) {
                Text(if (state.phase == PairingPhase.CONNECTED) "Continue" else "Scan QR code")
            }
        }
    }
}
