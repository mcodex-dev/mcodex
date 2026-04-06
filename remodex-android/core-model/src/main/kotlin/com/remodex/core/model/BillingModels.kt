package com.remodex.core.model

data class BillingState(
    val offerings: List<BillingPackage> = emptyList(),
    val isLoading: Boolean = false,
    val error: String? = null,
    val hasActiveSubscription: Boolean = false,
    val currentOfferingId: String? = null,
    val managementUrl: String? = null,
)

data class BillingPackage(
    val id: String,
    val title: String,
    val description: String,
    val price: String,
    val type: String,
    val offeringId: String? = null,
)

interface PurchaseHost {
    val raw: Any
}
