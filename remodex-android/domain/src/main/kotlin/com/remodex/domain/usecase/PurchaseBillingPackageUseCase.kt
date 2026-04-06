package com.remodex.domain.usecase

import com.remodex.core.model.PurchaseHost
import com.remodex.domain.repository.BillingRepository

class PurchaseBillingPackageUseCase(
    private val billingRepository: BillingRepository
) {
    suspend operator fun invoke(host: PurchaseHost, packageId: String) =
        billingRepository.purchasePackage(host, packageId)
}
