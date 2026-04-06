package com.remodex.domain.repository

import com.remodex.domain.model.SettingsState
import com.remodex.domain.model.UpdateSettingsRequest
import kotlinx.coroutines.flow.Flow

interface SettingsRepository {
    val onboardingCompleted: Flow<Boolean>

    suspend fun setOnboardingCompleted(completed: Boolean)

    val reasoningEffort: Flow<String>

    suspend fun setReasoningEffort(effort: String)

    val accessMode: Flow<String>

    suspend fun setAccessMode(mode: String)

    fun observeSettings(): Flow<SettingsState>

    suspend fun updateSettings(update: UpdateSettingsRequest): Result<SettingsState>
}
