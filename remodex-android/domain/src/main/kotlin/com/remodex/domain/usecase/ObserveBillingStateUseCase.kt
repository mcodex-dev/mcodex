package com.remodex.domain.usecase

import com.remodex.domain.repository.BillingRepository

class ObserveBillingStateUseCase(
    private val billingRepository: BillingRepository
) {
    operator fun invoke() = billingRepository.state
}
