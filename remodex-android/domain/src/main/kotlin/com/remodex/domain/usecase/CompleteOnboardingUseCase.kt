package com.remodex.domain.usecase

import com.remodex.domain.repository.SettingsRepository

class CompleteOnboardingUseCase(
    private val settingsRepository: SettingsRepository
) {
    suspend operator fun invoke() {
        settingsRepository.setOnboardingCompleted(true)
    }
}
