package com.remodex.domain.usecase

import com.remodex.domain.repository.ThreadRepository
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

class ObserveThreadsUseCase(
    private val threadRepository: ThreadRepository,
) {
    operator fun invoke(refresh: Boolean = true) = flow {
        if (refresh) {
            threadRepository.syncThreads()
        }
        emitAll(threadRepository.observeThreads())
    }
}
