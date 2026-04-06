package com.remodex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.domain.model.SettingsState
import com.remodex.domain.model.UpdateSettingsRequest
import com.remodex.domain.usecase.ObserveSettingsUseCase
import com.remodex.domain.usecase.UpdateSettingsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    observeSettingsUseCase: ObserveSettingsUseCase,
    private val updateSettingsUseCase: UpdateSettingsUseCase,
) : ViewModel() {

    val settings: StateFlow<SettingsState> = observeSettingsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = SettingsState(
                onboardingCompleted = false,
                reasoningEffort = "medium",
                accessMode = "on_request",
            ),
        )

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    fun updateReasoningEffort(reasoningEffort: String) {
        updateSettings(UpdateSettingsRequest(reasoningEffort = reasoningEffort))
    }

    fun updateAccessMode(accessMode: String) {
        updateSettings(UpdateSettingsRequest(accessMode = accessMode))
    }

    private fun updateSettings(update: UpdateSettingsRequest) {
        viewModelScope.launch {
            _isSaving.value = true
            updateSettingsUseCase(update)
            _isSaving.value = false
        }
    }
}
