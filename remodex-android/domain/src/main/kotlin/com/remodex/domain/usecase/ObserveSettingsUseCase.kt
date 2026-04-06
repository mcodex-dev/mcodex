package com.remodex.domain.usecase

import com.remodex.domain.repository.SettingsRepository

class ObserveSettingsUseCase(
    private val settingsRepository: SettingsRepository,
) {
    operator fun invoke() = settingsRepository.observeSettings()
}
