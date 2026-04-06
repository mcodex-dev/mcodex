package com.remodex.billing

import android.app.Activity
import kotlinx.coroutines.test.runTest
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillingManagerTest {

    @Test
    fun fetchOfferingsOrdersMonthlyBeforeAnnualAndOtherPackages() = runTest {
        val manager = createManager(
            client = FakeRevenueCatBillingClient(
                offerings = RevenueCatOfferingsSnapshot(
                    currentOfferingId = "default",
                    packages = listOf(
                        packageSnapshot(id = "lifetime", type = "LIFETIME", sortOrder = 2),
                        packageSnapshot(id = "annual", type = "ANNUAL", sortOrder = 1),
                        packageSnapshot(id = "monthly", type = "MONTHLY", sortOrder = 0),
                    ),
                ),
            ),
        )

        manager.fetchOfferings()

        assertEquals(listOf("monthly", "annual", "lifetime"), manager.state.value.offerings.map { it.id })
        assertEquals("default", manager.state.value.currentOfferingId)
    }

    @Test
    fun purchaseCancellationClearsLoadingWithoutShowingError() = runTest {
        val manager = createManager(
            client = FakeRevenueCatBillingClient(
                purchaseFailure = BillingException(BillingErrorCode.Cancelled, "cancelled"),
            ),
        )

        manager.purchasePackage(mockk<Activity>(relaxed = true), "monthly")

        assertFalse(manager.state.value.isLoading)
        assertNull(manager.state.value.error)
    }

    @Test
    fun restoreWithoutEntitlementShowsRestoreMessage() = runTest {
        val manager = createManager(
            client = FakeRevenueCatBillingClient(
                restoreCustomerState = RevenueCatCustomerState(
                    hasActiveEntitlement = false,
                    managementUrl = null,
                ),
            ),
        )

        manager.restorePurchases()

        assertEquals("No active purchases were found to restore.", manager.state.value.error)
        assertFalse(manager.state.value.hasActiveSubscription)
    }

    @Test
    fun checkEntitlementsRefreshesSubscriptionState() = runTest {
        val manager = createManager(
            client = FakeRevenueCatBillingClient(
                customerState = RevenueCatCustomerState(
                    hasActiveEntitlement = true,
                    managementUrl = "https://example.com/manage",
                ),
            ),
        )

        val result = manager.checkEntitlements()

        assertTrue(result.isSuccess)
        assertTrue(manager.state.value.hasActiveSubscription)
        assertEquals("https://example.com/manage", manager.state.value.managementUrl)
    }

    private fun createManager(
        client: FakeRevenueCatBillingClient = FakeRevenueCatBillingClient(),
        config: RevenueCatBillingConfig = RevenueCatBillingConfig(
            apiKey = "public_test_key",
            entitlementId = "Pro",
            offeringId = "default",
        ),
    ): BillingManager {
        return BillingManager(
            billingClient = client,
            configProvider = FakeRevenueCatBillingConfigProvider(config),
        ).also { it.initialize() }
    }
}

private class FakeRevenueCatBillingConfigProvider(
    private val config: RevenueCatBillingConfig,
) : RevenueCatBillingConfigProvider {
    override fun get(): RevenueCatBillingConfig = config
}

private class FakeRevenueCatBillingClient(
    private val offerings: RevenueCatOfferingsSnapshot = RevenueCatOfferingsSnapshot(
        currentOfferingId = "default",
        packages = listOf(packageSnapshot()),
    ),
    private val customerState: RevenueCatCustomerState = RevenueCatCustomerState(
        hasActiveEntitlement = false,
        managementUrl = null,
    ),
    private val restoreCustomerState: RevenueCatCustomerState = customerState,
    private val purchaseFailure: Throwable? = null,
) : RevenueCatBillingClient {

    private var listener: ((RevenueCatCustomerState) -> Unit)? = null

    override fun configure(apiKey: String) = Unit

    override fun setCustomerInfoListener(listener: (RevenueCatCustomerState) -> Unit) {
        this.listener = listener
    }

    override suspend fun getCustomerInfo(): RevenueCatCustomerState = customerState

    override suspend fun getOfferings(preferredOfferingId: String?): RevenueCatOfferingsSnapshot = offerings

    override suspend fun purchase(activity: Activity, packageId: String): RevenueCatCustomerState {
        purchaseFailure?.let { throw it }
        return customerState.also { listener?.invoke(it) }
    }

    override suspend fun restorePurchases(): RevenueCatCustomerState {
        return restoreCustomerState.also { listener?.invoke(it) }
    }

    override suspend fun syncPurchases(): RevenueCatCustomerState = customerState
}

private fun packageSnapshot(
    id: String = "monthly",
    type: String = "MONTHLY",
    sortOrder: Int = 0,
) = RevenueCatPackageSnapshot(
    id = id,
    title = id.replaceFirstChar(Char::titlecase),
    description = "$id plan",
    price = "$9.99",
    type = type,
    offeringId = "default",
    sortOrder = sortOrder,
)
