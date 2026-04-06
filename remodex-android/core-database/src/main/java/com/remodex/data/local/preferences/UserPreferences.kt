package com.remodex.data.local.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserPreferences @Inject constructor(
    private val dataStore: DataStore<Preferences>
) {

    val hasCompletedOnboarding: Flow<Boolean> = dataStore.data
        .map { it[KEY_ONBOARDING_COMPLETED] ?: false }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { it[KEY_ONBOARDING_COMPLETED] = completed }
    }

    val selectedModel: Flow<String?> = dataStore.data
        .map { it[KEY_SELECTED_MODEL] }

    suspend fun setSelectedModel(model: String) {
        dataStore.edit { it[KEY_SELECTED_MODEL] = model }
    }

    val reasoningEffort: Flow<String> = dataStore.data
        .map { it[KEY_REASONING_EFFORT] ?: "medium" }

    suspend fun setReasoningEffort(effort: String) {
        dataStore.edit { it[KEY_REASONING_EFFORT] = effort }
    }

    val accessMode: Flow<String> = dataStore.data
        .map { it[KEY_ACCESS_MODE] ?: "on_request" }

    suspend fun setAccessMode(mode: String) {
        dataStore.edit { it[KEY_ACCESS_MODE] = mode }
    }

    val collapsedSidebarGroups: Flow<Set<String>> = dataStore.data
        .map { prefs ->
            prefs[KEY_COLLAPSED_GROUPS]?.split(",")?.toSet() ?: emptySet()
        }

    suspend fun toggleSidebarGroup(group: String) {
        dataStore.edit { prefs ->
            val current = prefs[KEY_COLLAPSED_GROUPS]?.split(",")?.toSet() ?: emptySet()
            val updated = if (current.contains(group)) current - group else current + group
            prefs[KEY_COLLAPSED_GROUPS] = updated.joinToString(",")
        }
    }

    companion object {
        private val KEY_ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        private val KEY_SELECTED_MODEL = stringPreferencesKey("selected_model")
        private val KEY_REASONING_EFFORT = stringPreferencesKey("reasoning_effort")
        private val KEY_ACCESS_MODE = stringPreferencesKey("access_mode")
        private val KEY_COLLAPSED_GROUPS = stringPreferencesKey("collapsed_sidebar_groups")
    }
}
