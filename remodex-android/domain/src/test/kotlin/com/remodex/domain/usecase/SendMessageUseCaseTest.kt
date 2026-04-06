package com.remodex.domain.usecase

import com.remodex.domain.model.SendMessageRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SendMessageUseCaseTest {
    @Test
    fun sendsMessageOnHappyPath() = runTest {
        val repository = FakeMessageRepository()
        val useCase = SendMessageUseCase(repository)

        val result = useCase(SendMessageRequest(sampleThread.id, "hello"))

        assertTrue(result.isSuccess)
        assertEquals(sampleMessage.id, result.getOrNull()?.id)
    }

    @Test
    fun surfacesSendFailure() = runTest {
        val repository = FakeMessageRepository().apply {
            sendResult = Result.failure(IllegalStateException("send failed"))
        }
        val useCase = SendMessageUseCase(repository)

        val result = useCase(SendMessageRequest(sampleThread.id, "hello"))

        assertTrue(result.isFailure)
        assertEquals("send failed", result.exceptionOrNull()?.message)
    }
}
