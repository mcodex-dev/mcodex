package com.remodex.billing

import android.app.Activity
import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// STUB IMPLEMENTATION - Replace with real RevenueCat integration

public data class RevenueCatBillingConfig(
    val apiKey: String,
    val entitlementId: String,
    val offeringId: String?,
)

public data class RevenueCatCustomerState(
    val hasActiveEntitlement: Boolean,
    val managementUrl: String?,
)

public data class RevenueCatPackageSnapshot(
    val id: String,
    val title: String,
    val description: String,
    val price: String,
    val type: String,
    val offeringId: String?,
    val sortOrder: Int,
)

public data class RevenueCatOfferingsSnapshot(
    val currentOfferingId: String?,
    val packages: List<RevenueCatPackageSnapshot>,
)

public enum class BillingErrorCode {
    Cancelled,
    AlreadyOwned,
    Pending,
    PurchaseNotAllowed,
    StoreProblem,
    ReceiptAlreadyInUse,
    Configuration,
    Unknown,
}

public class BillingException(
    val code: BillingErrorCode,
    override val message: String,
) : IllegalStateException(message)

public interface RevenueCatBillingClient {
    fun configure(apiKey: String)
    fun setCustomerInfoListener(listener: (RevenueCatCustomerState) -> Unit)
    suspend fun getCustomerInfo(): RevenueCatCustomerState
    suspend fun getOfferings(preferredOfferingId: String?): RevenueCatOfferingsSnapshot
    suspend fun purchase(activity: Activity, packageId: String): RevenueCatCustomerState
    suspend fun restorePurchases(): RevenueCatCustomerState
    suspend fun syncPurchases(): RevenueCatCustomerState
}

public interface RevenueCatBillingConfigProvider {
    fun get(): RevenueCatBillingConfig
}

@Singleton
internal class ManifestRevenueCatBillingConfigProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : RevenueCatBillingConfigProvider {
    override fun get(): RevenueCatBillingConfig {
        // STUB - Return dummy config
        return RevenueCatBillingConfig(
            apiKey = "stub-key",
            entitlementId = "stub-entitlement",
            offeringId = null,
        )
    }
}

@Singleton
internal class DefaultRevenueCatBillingClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val configProvider: RevenueCatBillingConfigProvider,
) : RevenueCatBillingClient {
    
    private var listener: ((RevenueCatCustomerState) -> Unit)? = null
    
    override fun configure(apiKey: String) {
        // STUB - No-op
    }
    
    override fun setCustomerInfoListener(listener: (RevenueCatCustomerState) -> Unit) {
        this.listener = listener
    }
    
    override suspend fun getCustomerInfo(): RevenueCatCustomerState {
        return RevenueCatCustomerState(
            hasActiveEntitlement = true,
            managementUrl = null,
        )
    }
    
    override suspend fun getOfferings(preferredOfferingId: String?): RevenueCatOfferingsSnapshot {
        return RevenueCatOfferingsSnapshot(
            currentOfferingId = null,
            packages = emptyList(),
        )
    }
    
    override suspend fun purchase(activity: Activity, packageId: String): RevenueCatCustomerState {
        return getCustomerInfo()
    }
    
    override suspend fun restorePurchases(): RevenueCatCustomerState {
        return getCustomerInfo()
    }
    
    override suspend fun syncPurchases(): RevenueCatCustomerState {
        return getCustomerInfo()
    }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class BillingModule {
    @Binds
    abstract fun bindBillingClient(
        impl: DefaultRevenueCatBillingClient,
    ): RevenueCatBillingClient
    
    @Binds
    abstract fun bindBillingConfigProvider(
        impl: ManifestRevenueCatBillingConfigProvider,
    ): RevenueCatBillingConfigProvider
}
