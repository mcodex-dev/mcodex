package com.remodex.domain.usecase

import com.remodex.domain.model.StopTurnRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StopTurnUseCaseTest {
    @Test
    fun stopsTurnOnHappyPath() = runTest {
        val repository = FakeMessageRepository()
        val useCase = StopTurnUseCase(repository)

        val result = useCase(StopTurnRequest(sampleThread.id, "turn-1"))

        assertTrue(result.isSuccess)
    }

    @Test
    fun surfacesStopFailure() = runTest {
        val repository = FakeMessageRepository().apply {
            stopResult = Result.failure(IllegalStateException("cannot stop"))
        }
        val useCase = StopTurnUseCase(repository)

        val result = useCase(StopTurnRequest(sampleThread.id, null))

        assertTrue(result.isFailure)
        assertEquals("cannot stop", result.exceptionOrNull()?.message)
    }
}
