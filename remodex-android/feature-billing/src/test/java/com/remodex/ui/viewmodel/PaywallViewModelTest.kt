package com.remodex.ui.viewmodel

import com.remodex.core.model.BillingState
import com.remodex.core.model.PurchaseHost
import com.remodex.domain.model.EntitlementStatus
import com.remodex.domain.repository.BillingRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class PaywallViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun fetchOfferingsChecksEntitlementsBeforeRefreshingOfferings() = runTest {
        val repository = RecordingBillingRepository()
        val viewModel = PaywallViewModel(repository)

        viewModel.fetchOfferings()
        mainDispatcherRule.dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("checkEntitlements", "fetchOfferings"), repository.calls)
    }

    @Test
    fun purchasePackageDelegatesHostAndPackageId() = runTest {
        val repository = RecordingBillingRepository()
        val viewModel = PaywallViewModel(repository)
        val host = TestPurchaseHost(raw = Any())

        viewModel.purchasePackage(host = host, packageId = "annual")
        mainDispatcherRule.dispatcher.scheduler.advanceUntilIdle()

        assertSame(host, repository.purchasedHost)
        assertEquals("annual", repository.purchasedPackageId)
    }

    @Test
    fun restorePurchasesDelegatesToRepository() = runTest {
        val repository = RecordingBillingRepository()
        val viewModel = PaywallViewModel(repository)

        viewModel.restorePurchases()
        mainDispatcherRule.dispatcher.scheduler.advanceUntilIdle()

        assertTrue(repository.restoreCalled)
    }
}

private class RecordingBillingRepository : BillingRepository {
    override val state: StateFlow<BillingState> = MutableStateFlow(BillingState())

    val calls = mutableListOf<String>()
    var purchasedHost: PurchaseHost? = null
    var purchasedPackageId: String? = null
    var restoreCalled = false

    override suspend fun checkEntitlements(): Result<EntitlementStatus> {
        calls += "checkEntitlements"
        return Result.success(EntitlementStatus(false, emptyList()))
    }

    override suspend fun fetchOfferings() {
        calls += "fetchOfferings"
    }

    override suspend fun purchasePackage(host: PurchaseHost, packageId: String) {
        purchasedHost = host
        purchasedPackageId = packageId
    }

    override suspend fun restorePurchases() {
        restoreCalled = true
    }
}

private data class TestPurchaseHost(
    override val raw: Any,
) : PurchaseHost

@OptIn(ExperimentalCoroutinesApi::class)
private class MainDispatcherRule(
    val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {

    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}
