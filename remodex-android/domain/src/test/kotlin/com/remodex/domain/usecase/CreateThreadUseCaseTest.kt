package com.remodex.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CreateThreadUseCaseTest {
    @Test
    fun createsThreadOnHappyPath() = runTest {
        val repository = FakeThreadRepository()
        val useCase = CreateThreadUseCase(repository)

        val thread = useCase()

        assertEquals(sampleThread.id, thread.id)
    }

    @Test
    fun returnsRepositoryThreadEvenWhenItIsFallbackLocalState() = runTest {
        val fallback = sampleThread.copy(syncState = "local")
        val repository = FakeThreadRepository().apply {
            createThreadResult = fallback
        }
        val useCase = CreateThreadUseCase(repository)

        val thread = useCase()

        assertNotNull(thread)
        assertEquals("local", thread.syncState)
    }
}
