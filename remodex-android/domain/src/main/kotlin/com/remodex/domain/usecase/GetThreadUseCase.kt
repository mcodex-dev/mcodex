package com.remodex.domain.usecase

import com.remodex.domain.repository.ThreadRepository

class GetThreadUseCase(
    private val threadRepository: ThreadRepository
) {
    suspend operator fun invoke(threadId: String) = threadRepository.getThread(threadId)
}
