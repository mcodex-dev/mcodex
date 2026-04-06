package com.remodex.data.billing

import com.remodex.billing.BillingManager
import com.remodex.core.model.BillingState
import com.remodex.core.model.PurchaseHost
import com.remodex.domain.model.EntitlementStatus
import com.remodex.domain.repository.BillingRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.StateFlow

@Singleton
class BillingRepositoryImpl @Inject constructor(
    private val billingManager: BillingManager
) : BillingRepository {

    override val state: StateFlow<BillingState> = billingManager.state

    override suspend fun checkEntitlements(): Result<EntitlementStatus> {
        return billingManager.checkEntitlements().map { hasActiveSubscription ->
            EntitlementStatus(
                hasActiveSubscription = hasActiveSubscription,
                offerings = state.value.offerings,
            )
        }
    }

    override suspend fun fetchOfferings() = billingManager.fetchOfferings()

    override suspend fun purchasePackage(host: PurchaseHost, packageId: String) {
        val activity = host.raw as? android.app.Activity
            ?: throw IllegalArgumentException("PurchaseHost.raw must be an Activity")

        billingManager.purchasePackage(activity = activity, packageId = packageId)
    }

    override suspend fun restorePurchases() = billingManager.restorePurchases()
}
