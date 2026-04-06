package com.remodex.domain.usecase

import com.remodex.core.model.ConnectionState
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeSessionUseCaseTest {
    @Test
    fun resumesStoredSessionOnHappyPath() = runTest {
        val repository = FakeSessionRepository().apply {
            resumeResult = Result.success(ConnectionState.Connecting)
        }
        val useCase = ResumeSessionUseCase(repository)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(ConnectionState.Connecting, result.getOrNull())
    }

    @Test
    fun surfacesResumeFailure() = runTest {
        val repository = FakeSessionRepository().apply {
            resumeResult = Result.failure(IllegalStateException("missing pairing"))
        }
        val useCase = ResumeSessionUseCase(repository)

        val result = useCase()

        assertTrue(result.isFailure)
        assertEquals("missing pairing", result.exceptionOrNull()?.message)
    }
}
