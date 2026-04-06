package com.remodex.domain.usecase

import com.remodex.domain.repository.MessageRepository

class ObserveMessagesUseCase(
    private val messageRepository: MessageRepository
) {
    operator fun invoke(threadId: String) = messageRepository.observeMessages(threadId)
}
