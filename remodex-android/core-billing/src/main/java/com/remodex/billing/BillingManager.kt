package com.remodex.billing

import android.app.Activity
import com.remodex.core.model.BillingPackage
import com.remodex.core.model.BillingState
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

@Singleton
class BillingManager @Inject constructor(
    private val billingClient: RevenueCatBillingClient,
    private val configProvider: RevenueCatBillingConfigProvider,
) {

    private val _state = MutableStateFlow(BillingState())
    val state: StateFlow<BillingState> = _state.asStateFlow()

    private var config: RevenueCatBillingConfig? = null
    private var isConfigured = false

    fun initialize() {
        if (isConfigured) return

        val billingConfig = configProvider.get()
        config = billingConfig

        if (billingConfig.apiKey.isBlank()) {
            Timber.w("RevenueCat API key missing; billing is disabled until configured.")
            return
        }

        billingClient.configure(billingConfig.apiKey)
        billingClient.setCustomerInfoListener(::applyCustomerState)
        isConfigured = true
    }

    suspend fun checkEntitlements(): Result<Boolean> {
        if (!ensureConfigured()) {
            return Result.failure(IllegalStateException(MISSING_CONFIGURATION_MESSAGE))
        }

        return runCatching {
            val customerState = billingClient.getCustomerInfo()
            applyCustomerState(customerState)
            customerState.hasActiveEntitlement
        }.onFailure { throwable ->
            _state.value = _state.value.copy(error = throwable.toUserFacingMessage())
        }
    }

    suspend fun fetchOfferings() {
        if (!ensureConfigured()) return

        _state.value = _state.value.copy(isLoading = true, error = null)

        try {
            val offerings = billingClient.getOfferings(config?.offeringId)
            _state.value = _state.value.copy(
                offerings = offerings.packages.toUiPackages(),
                currentOfferingId = offerings.currentOfferingId,
                isLoading = false,
                error = null,
            )
        } catch (throwable: Throwable) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = throwable.toUserFacingMessage(),
            )
        }
    }

    suspend fun purchasePackage(activity: Activity, packageId: String) {
        if (!ensureConfigured()) return

        _state.value = _state.value.copy(isLoading = true, error = null)

        try {
            val customerState = billingClient.purchase(activity = activity, packageId = packageId)
            applyCustomerState(customerState)
        } catch (throwable: Throwable) {
            if (throwable is BillingException && throwable.code == BillingErrorCode.Cancelled) {
                _state.value = _state.value.copy(isLoading = false, error = null)
                return
            }

            _state.value = _state.value.copy(
                isLoading = false,
                error = throwable.toUserFacingMessage(),
            )
        }
    }

    suspend fun restorePurchases() {
        if (!ensureConfigured()) return

        _state.value = _state.value.copy(isLoading = true, error = null)

        try {
            val customerState = billingClient.restorePurchases()
            val error = if (customerState.hasActiveEntitlement) null else NO_PURCHASES_TO_RESTORE_MESSAGE
            applyCustomerState(customerState, error = error)
        } catch (throwable: Throwable) {
            _state.value = _state.value.copy(
                isLoading = false,
                error = throwable.toUserFacingMessage(),
            )
        }
    }

    suspend fun syncPurchases() {
        if (!ensureConfigured()) return

        runCatching { billingClient.syncPurchases() }
            .onSuccess(::applyCustomerState)
            .onFailure { Timber.w(it, "Failed to sync purchases") }
    }

    private fun ensureConfigured(): Boolean {
        initialize()
        val billingReady = isConfigured
        if (!billingReady) {
            _state.value = _state.value.copy(error = MISSING_CONFIGURATION_MESSAGE)
        }
        return billingReady
    }

    private fun applyCustomerState(
        customerState: RevenueCatCustomerState,
        error: String? = null,
    ) {
        _state.value = _state.value.copy(
            isLoading = false,
            error = error,
            hasActiveSubscription = customerState.hasActiveEntitlement,
            managementUrl = customerState.managementUrl,
        )
    }

    private fun List<RevenueCatPackageSnapshot>.toUiPackages(): List<BillingPackage> {
        return sortedBy { it.sortOrder }.map { packageSnapshot ->
            BillingPackage(
                id = packageSnapshot.id,
                title = packageSnapshot.title,
                description = packageSnapshot.description,
                price = packageSnapshot.price,
                type = packageSnapshot.type,
                offeringId = packageSnapshot.offeringId,
            )
        }
    }

    private fun Throwable.toUserFacingMessage(): String {
        return when (this) {
            is BillingException -> when (code) {
                BillingErrorCode.Cancelled -> ""
                BillingErrorCode.AlreadyOwned ->
                    "This subscription is already active. Try restoring purchases if access has not updated yet."
                BillingErrorCode.Pending ->
                    "Your purchase is pending approval. Access will unlock automatically once Google Play completes it."
                BillingErrorCode.PurchaseNotAllowed ->
                    "Purchases are not allowed for this Google Play account right now."
                BillingErrorCode.StoreProblem ->
                    "Google Play reported a store problem while processing the purchase. Please try again."
                BillingErrorCode.ReceiptAlreadyInUse ->
                    "This purchase is already linked to another account. Restore purchases on that account or contact support."
                BillingErrorCode.Configuration -> MISSING_CONFIGURATION_MESSAGE
                BillingErrorCode.Unknown -> message ?: FALLBACK_ERROR_MESSAGE
            }
            else -> message ?: FALLBACK_ERROR_MESSAGE
        }
    }

    private companion object {
        const val FALLBACK_ERROR_MESSAGE = "Billing is temporarily unavailable. Please try again."
        const val MISSING_CONFIGURATION_MESSAGE = "Billing is not configured on this build."
        const val NO_PURCHASES_TO_RESTORE_MESSAGE = "No active purchases were found to restore."
    }
}
