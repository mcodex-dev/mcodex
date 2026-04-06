package com.remodex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.core.model.BillingState
import com.remodex.core.model.PurchaseHost
import com.remodex.domain.usecase.CheckEntitlementsUseCase
import com.remodex.domain.usecase.FetchBillingOfferingsUseCase
import com.remodex.domain.usecase.ObserveBillingStateUseCase
import com.remodex.domain.usecase.PurchaseBillingPackageUseCase
import com.remodex.domain.usecase.RestoreBillingPurchasesUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class PaywallViewModel @Inject constructor(
    observeBillingStateUseCase: ObserveBillingStateUseCase,
    private val checkEntitlementsUseCase: CheckEntitlementsUseCase,
    private val fetchBillingOfferingsUseCase: FetchBillingOfferingsUseCase,
    private val purchaseBillingPackageUseCase: PurchaseBillingPackageUseCase,
    private val restoreBillingPurchasesUseCase: RestoreBillingPurchasesUseCase
) : ViewModel() {

    val state: StateFlow<BillingState> = observeBillingStateUseCase()

    fun fetchOfferings() {
        viewModelScope.launch {
            checkEntitlementsUseCase()
            fetchBillingOfferingsUseCase()
        }
    }

    fun purchasePackage(host: PurchaseHost, packageId: String) {
        viewModelScope.launch {
            purchaseBillingPackageUseCase(host, packageId)
        }
    }

    fun restorePurchases() {
        viewModelScope.launch {
            restoreBillingPurchasesUseCase()
        }
    }
}
