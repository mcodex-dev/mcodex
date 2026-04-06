package com.remodex.billing

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.revenuecat.purchases.CacheFetchPolicy
import com.revenuecat.purchases.CustomerInfo
import com.revenuecat.purchases.Purchases
import com.revenuecat.purchases.PurchasesConfiguration
import com.revenuecat.purchases.awaitCustomerInfo
import com.revenuecat.purchases.awaitOfferings
import com.revenuecat.purchases.awaitPurchase
import com.revenuecat.purchases.awaitRestore
import com.revenuecat.purchases.awaitSyncPurchases
import com.revenuecat.purchases.models.PackageType
import com.revenuecat.purchases.models.PurchaseParams
import com.revenuecat.purchases.PurchasesErrorCode
import com.revenuecat.purchases.PurchasesException
import com.revenuecat.purchases.PurchasesTransactionException
import com.revenuecat.purchases.interfaces.UpdatedCustomerInfoListener
import com.revenuecat.purchases.models.Offerings
import com.revenuecat.purchases.models.Package

internal data class RevenueCatBillingConfig(
    val apiKey: String,
    val entitlementId: String,
    val offeringId: String?,
)

internal data class RevenueCatCustomerState(
    val hasActiveEntitlement: Boolean,
    val managementUrl: String?,
)

internal data class RevenueCatPackageSnapshot(
    val id: String,
    val title: String,
    val description: String,
    val price: String,
    val type: String,
    val offeringId: String?,
    val sortOrder: Int,
)

internal data class RevenueCatOfferingsSnapshot(
    val currentOfferingId: String?,
    val packages: List<RevenueCatPackageSnapshot>,
)

internal enum class BillingErrorCode {
    Cancelled,
    AlreadyOwned,
    Pending,
    PurchaseNotAllowed,
    StoreProblem,
    ReceiptAlreadyInUse,
    Configuration,
    Unknown,
}

internal class BillingException(
    val code: BillingErrorCode,
    override val message: String,
) : IllegalStateException(message)

internal interface RevenueCatBillingClient {
    fun configure(apiKey: String)

    fun setCustomerInfoListener(listener: (RevenueCatCustomerState) -> Unit)

    suspend fun getCustomerInfo(): RevenueCatCustomerState

    suspend fun getOfferings(preferredOfferingId: String?): RevenueCatOfferingsSnapshot

    suspend fun purchase(activity: Activity, packageId: String): RevenueCatCustomerState

    suspend fun restorePurchases(): RevenueCatCustomerState

    suspend fun syncPurchases(): RevenueCatCustomerState
}

internal interface RevenueCatBillingConfigProvider {
    fun get(): RevenueCatBillingConfig
}

@Singleton
internal class ManifestRevenueCatBillingConfigProvider @Inject constructor(
    @ApplicationContext private val context: Context,
) : RevenueCatBillingConfigProvider {
    override fun get(): RevenueCatBillingConfig {
        val metadata = context.packageManager.getApplicationInfo(
            context.packageName,
            PackageManager.GET_META_DATA,
        ).metaData ?: Bundle()

        return RevenueCatBillingConfig(
            apiKey = metadata.getString(REVENUECAT_API_KEY).orEmpty(),
            entitlementId = metadata.getString(REVENUECAT_ENTITLEMENT_ID).orEmpty().ifBlank {
                DEFAULT_ENTITLEMENT_ID
            },
            offeringId = metadata.getString(REVENUECAT_OFFERING_ID)?.takeIf(String::isNotBlank),
        )
    }

    private companion object {
        const val REVENUECAT_API_KEY = "com.revenuecat.api_key"
        const val REVENUECAT_ENTITLEMENT_ID = "com.remodex.billing.entitlement_id"
        const val REVENUECAT_OFFERING_ID = "com.remodex.billing.offering_id"
        const val DEFAULT_ENTITLEMENT_ID = "Pro"
    }
}

@Singleton
internal class DefaultRevenueCatBillingClient @Inject constructor(
    @ApplicationContext private val context: Context,
    private val configProvider: RevenueCatBillingConfigProvider,
) : RevenueCatBillingClient {

    private var configuredApiKey: String? = null
    private var availablePackages: Map<String, Package> = emptyMap()

    override fun configure(apiKey: String) {
        if (configuredApiKey == apiKey && Purchases.isConfigured) {
            return
        }

        Purchases.configure(
            PurchasesConfiguration.Builder(context, apiKey).build(),
        )
        configuredApiKey = apiKey
    }

    override fun setCustomerInfoListener(listener: (RevenueCatCustomerState) -> Unit) {
        Purchases.sharedInstance.updatedCustomerInfoListener = UpdatedCustomerInfoListener { customerInfo ->
            listener(customerInfo.toCustomerState())
        }
    }

    override suspend fun getCustomerInfo(): RevenueCatCustomerState {
        return Purchases.sharedInstance.awaitCustomerInfo(CacheFetchPolicy.FETCH_CURRENT).toCustomerState()
    }

    override suspend fun getOfferings(preferredOfferingId: String?): RevenueCatOfferingsSnapshot {
        return withContext(Dispatchers.IO) {
            val offerings = Purchases.sharedInstance.awaitOfferings()
            val selectedOffering = offerings.offeringForIdentifier(preferredOfferingId)
                ?: offerings.current
                ?: offerings.all.values.firstOrNull()

            val packages = selectedOffering?.availablePackages.orEmpty()
            availablePackages = packages.associateBy { it.identifier }

            RevenueCatOfferingsSnapshot(
                currentOfferingId = selectedOffering?.identifier ?: offerings.current?.identifier,
                packages = packages.toSnapshots(selectedOffering?.identifier),
            )
        }
    }

    override suspend fun purchase(activity: Activity, packageId: String): RevenueCatCustomerState {
        val packageToPurchase = availablePackages[packageId]
            ?: throw BillingException(
                code = BillingErrorCode.Configuration,
                message = "Billing package $packageId is unavailable.",
            )

        return try {
            val (_, customerInfo) = Purchases.sharedInstance.awaitPurchase(
                PurchaseParams.Builder(activity, packageToPurchase).build(),
            )
            customerInfo.toCustomerState()
        } catch (throwable: Throwable) {
            throw throwable.toBillingException()
        }
    }

    override suspend fun restorePurchases(): RevenueCatCustomerState {
        return try {
            Purchases.sharedInstance.awaitRestore().toCustomerState()
        } catch (throwable: Throwable) {
            throw throwable.toBillingException()
        }
    }

    override suspend fun syncPurchases(): RevenueCatCustomerState {
        return try {
            Purchases.sharedInstance.awaitSyncPurchases().toCustomerState()
        } catch (throwable: Throwable) {
            throw throwable.toBillingException()
        }
    }

    private fun Offerings.offeringForIdentifier(identifier: String?): com.revenuecat.purchases.models.Offering? {
        return identifier?.takeIf(String::isNotBlank)?.let(all::get)
    }

    private fun List<Package>.toSnapshots(offeringId: String?): List<RevenueCatPackageSnapshot> {
        return map { packageItem ->
            RevenueCatPackageSnapshot(
                id = packageItem.identifier,
                title = packageItem.product.title,
                description = packageItem.product.description,
                price = packageItem.product.price.formatted,
                type = packageItem.packageType.name,
                offeringId = offeringId,
                sortOrder = packageItem.packageType.sortOrder,
            )
        }
    }

    private fun CustomerInfo.toCustomerState(): RevenueCatCustomerState {
        val entitlementId = configProvider.get().entitlementId
        return RevenueCatCustomerState(
            hasActiveEntitlement = entitlementId in entitlements.active.keys,
            managementUrl = managementURL?.toString(),
        )
    }

    private fun Throwable.toBillingException(): BillingException {
        return when (this) {
            is BillingException -> this
            is PurchasesTransactionException -> when {
                userCancelled -> BillingException(BillingErrorCode.Cancelled, message ?: "Purchase cancelled")
                else -> toMappedPurchasesException(error.code, error.message)
            }
            is PurchasesException -> toMappedPurchasesException(error.code, error.message)
            else -> BillingException(BillingErrorCode.Unknown, message ?: "Billing failed")
        }
    }

    private fun toMappedPurchasesException(
        code: PurchasesErrorCode,
        message: String,
    ): BillingException {
        val errorCode = when (code) {
            PurchasesErrorCode.ProductAlreadyPurchasedError -> BillingErrorCode.AlreadyOwned
            PurchasesErrorCode.PaymentPendingError -> BillingErrorCode.Pending
            PurchasesErrorCode.PurchaseNotAllowedError -> BillingErrorCode.PurchaseNotAllowed
            PurchasesErrorCode.StoreProblemError -> BillingErrorCode.StoreProblem
            PurchasesErrorCode.ReceiptAlreadyInUseError -> BillingErrorCode.ReceiptAlreadyInUse
            else -> BillingErrorCode.Unknown
        }
        return BillingException(errorCode, message)
    }

    private val PackageType.sortOrder: Int
        get() = when (this) {
            PackageType.MONTHLY -> 0
            PackageType.ANNUAL -> 1
            else -> 2
        }
}

@Module
@InstallIn(SingletonComponent::class)
internal abstract class RevenueCatBillingModule {

    @Binds
    @Singleton
    abstract fun bindRevenueCatBillingClient(
        impl: DefaultRevenueCatBillingClient,
    ): RevenueCatBillingClient

    @Binds
    @Singleton
    abstract fun bindRevenueCatBillingConfigProvider(
        impl: ManifestRevenueCatBillingConfigProvider,
    ): RevenueCatBillingConfigProvider
}
