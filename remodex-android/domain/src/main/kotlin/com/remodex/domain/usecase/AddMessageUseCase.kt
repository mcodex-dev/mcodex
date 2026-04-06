package com.remodex.domain.usecase

import com.remodex.domain.repository.MessageRepository

class AddMessageUseCase(
    private val messageRepository: MessageRepository
) {
    suspend operator fun invoke(threadId: String, text: String) =
        messageRepository.addOutgoingMessage(threadId, text)
}
