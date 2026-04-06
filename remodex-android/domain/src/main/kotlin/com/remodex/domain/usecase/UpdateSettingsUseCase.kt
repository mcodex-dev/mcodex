package com.remodex.domain.usecase

import com.remodex.domain.model.UpdateSettingsRequest
import com.remodex.domain.repository.SettingsRepository

class UpdateSettingsUseCase(
    private val settingsRepository: SettingsRepository,
) {
    suspend operator fun invoke(request: UpdateSettingsRequest) = settingsRepository.updateSettings(request)
}
