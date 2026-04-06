package com.remodex.domain.usecase

import com.remodex.domain.repository.ThreadRepository

class CreateThreadUseCase(
    private val threadRepository: ThreadRepository
) {
    suspend operator fun invoke() = threadRepository.createThread()
}
