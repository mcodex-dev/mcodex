package com.remodex.domain.model

data class SettingsState(
    val onboardingCompleted: Boolean,
    val reasoningEffort: String,
    val accessMode: String,
)

data class UpdateSettingsRequest(
    val onboardingCompleted: Boolean? = null,
    val reasoningEffort: String? = null,
    val accessMode: String? = null,
)
