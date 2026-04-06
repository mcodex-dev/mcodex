package com.remodex.domain.usecase

import com.remodex.domain.repository.SessionRepository

class ObserveSessionStateUseCase(
    private val sessionRepository: SessionRepository,
) {
    operator fun invoke() = sessionRepository.observeConnectionState()
}
