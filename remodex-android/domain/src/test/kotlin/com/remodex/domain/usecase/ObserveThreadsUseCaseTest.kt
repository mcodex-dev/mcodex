package com.remodex.domain.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ObserveThreadsUseCaseTest {
    @Test
    fun triggersSyncAndEmitsObservedThreadsOnHappyPath() = runTest {
        val repository = FakeThreadRepository().apply {
            observedThreads.value = listOf(sampleThread)
        }
        val useCase = ObserveThreadsUseCase(repository)

        val result = useCase().first()

        assertEquals(listOf(sampleThread), result)
    }

    @Test
    fun stillEmitsLocalThreadsWhenSyncFails() = runTest {
        val repository = FakeThreadRepository().apply {
            observedThreads.value = listOf(sampleThread)
            syncResult = Result.failure(IllegalStateException("offline"))
        }
        val useCase = ObserveThreadsUseCase(repository)

        val result = useCase().first()

        assertTrue(result.isNotEmpty())
        assertEquals(sampleThread.id, result.single().id)
    }
}
