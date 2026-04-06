package com.remodex.domain.usecase

import com.remodex.domain.repository.PairingRepository

class PairWithQrCodeUseCase(
    private val pairingRepository: PairingRepository
) {
    suspend operator fun invoke(qrValue: String) = pairingRepository.pairWithQr(qrValue)
}
