package com.remodex.domain.repository

import com.remodex.core.model.BillingState
import com.remodex.core.model.PurchaseHost
import com.remodex.domain.model.EntitlementStatus
import kotlinx.coroutines.flow.StateFlow

interface BillingRepository {
    val state: StateFlow<BillingState>

    suspend fun checkEntitlements(): Result<EntitlementStatus>

    suspend fun fetchOfferings()

    suspend fun purchasePackage(host: PurchaseHost, packageId: String)

    suspend fun restorePurchases()
}
