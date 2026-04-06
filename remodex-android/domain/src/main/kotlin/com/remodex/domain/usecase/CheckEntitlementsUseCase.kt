package com.remodex.domain.usecase

import com.remodex.domain.repository.BillingRepository

class CheckEntitlementsUseCase(
    private val billingRepository: BillingRepository,
) {
    suspend operator fun invoke() = billingRepository.checkEntitlements()
}
