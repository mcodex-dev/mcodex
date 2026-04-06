package com.remodex.domain.usecase

import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.repository.MessageRepository

class StopTurnUseCase(
    private val messageRepository: MessageRepository,
) {
    suspend operator fun invoke(request: StopTurnRequest) = messageRepository.stopTurn(request)
}
