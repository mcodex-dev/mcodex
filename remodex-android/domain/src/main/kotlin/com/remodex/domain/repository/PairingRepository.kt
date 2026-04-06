package com.remodex.domain.repository

import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.pairing.PairingUiState
import kotlinx.coroutines.flow.StateFlow

interface PairingRepository {
    val pairingState: StateFlow<PairingUiState>

    fun hasSavedPairing(): Boolean

    suspend fun reconnectTrustedSession(): Result<Unit>

    fun beginScanner()

    fun clearFailure()

    fun clearSavedPairing()

    suspend fun validateQr(qrValue: String): Result<ValidatedPairingQr>

    suspend fun bootstrapTrust(validatedQr: ValidatedPairingQr): Result<Unit>

    suspend fun pairWithQr(qrValue: String): Result<Unit>
}
