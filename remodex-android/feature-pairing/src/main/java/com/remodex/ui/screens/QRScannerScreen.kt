package com.remodex.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import com.remodex.pairing.PairingUiState
import com.remodex.ui.components.camera.CameraXQRScanner
import com.remodex.ui.viewmodel.QRScannerViewModel

@Composable
fun QRScannerScreen(
    onPairingComplete: () -> Unit,
    viewModel: QRScannerViewModel = hiltViewModel(),
    showScanner: Boolean = true,
) {
    val state by viewModel.pairingState.collectAsState()
    val isPaired by viewModel.isPaired.collectAsState()
    val activity = LocalContext.current as? FragmentActivity

    LaunchedEffect(Unit) {
        viewModel.beginScanner()
    }

    LaunchedEffect(isPaired) {
        if (isPaired) {
            onPairingComplete()
        }
    }

    QRScannerScreen(
        state = state,
        showScanner = showScanner,
        onQRCodeScanned = viewModel::onQRCodeScanned,
        onPrimaryAction = { viewModel.onPrimaryActionRequested(activity) },
        onSecondaryAction = viewModel::onSecondaryActionRequested,
        onDismissError = viewModel::clearError,
    )
}

@Composable
fun QRScannerScreen(
    state: PairingUiState,
    showScanner: Boolean = true,
    onQRCodeScanned: (String) -> Unit,
    onPrimaryAction: () -> Unit,
    onSecondaryAction: () -> Unit,
    onDismissError: () -> Unit,
) {
    val isProcessing = state.isBusy || state.phase == PairingPhase.FAILED || state.phase == PairingPhase.CONNECTED

    BackHandler(enabled = state.phase == PairingPhase.FAILED) {
        onDismissError()
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        if (showScanner) {
            CameraXQRScanner(
                onQRCodeScanned = onQRCodeScanned,
                isProcessing = isProcessing
            )
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(24.dp)
        ) {
            Text(
                text = state.headline,
                style = MaterialTheme.typography.headlineMedium
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = state.detail,
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(32.dp))

            if (isProcessing) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(16.dp))
                Text("Working…")
            }

            if (state.phase == PairingPhase.FAILED) {
                Spacer(modifier = Modifier.height(16.dp))
                Card(shape = RoundedCornerShape(20.dp)) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = state.detail,
                            color = MaterialTheme.colorScheme.error,
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(onClick = onPrimaryAction, modifier = Modifier.fillMaxWidth()) {
                            Text(state.primaryActionLabel ?: "Continue")
                        }
                        state.secondaryActionLabel?.let { label ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(onClick = onSecondaryAction, modifier = Modifier.fillMaxWidth()) {
                                Text(label)
                            }
                        }
                    }
                }
            }
        }
    }
}
