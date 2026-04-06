package com.remodex.domain.usecase

import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.repository.MessageRepository

class SendMessageUseCase(
    private val messageRepository: MessageRepository,
) {
    suspend operator fun invoke(request: SendMessageRequest) = messageRepository.sendMessage(request)
}
