package com.remodex.domain.model

import com.remodex.core.model.BillingPackage

data class EntitlementStatus(
    val hasActiveSubscription: Boolean,
    val offerings: List<BillingPackage>,
)
