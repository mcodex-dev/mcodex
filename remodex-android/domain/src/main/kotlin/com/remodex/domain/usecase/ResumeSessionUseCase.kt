package com.remodex.domain.usecase

import com.remodex.domain.repository.SessionRepository

class ResumeSessionUseCase(
    private val sessionRepository: SessionRepository,
) {
    suspend operator fun invoke() = sessionRepository.resumeSession()
}
