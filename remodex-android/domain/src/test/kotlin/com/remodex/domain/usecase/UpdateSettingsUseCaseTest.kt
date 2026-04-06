package com.remodex.domain.usecase

import com.remodex.domain.model.UpdateSettingsRequest
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateSettingsUseCaseTest {
    @Test
    fun updatesSettingsOnHappyPath() = runTest {
        val repository = FakeSettingsRepository()
        val useCase = UpdateSettingsUseCase(repository)

        val result = useCase(UpdateSettingsRequest(reasoningEffort = "low"))

        assertTrue(result.isSuccess)
        assertEquals(sampleSettings, result.getOrNull())
    }

    @Test
    fun surfacesUpdateFailure() = runTest {
        val repository = FakeSettingsRepository().apply {
            updateResult = Result.failure(IllegalArgumentException("invalid setting"))
        }
        val useCase = UpdateSettingsUseCase(repository)

        val result = useCase(UpdateSettingsRequest(accessMode = "bad"))

        assertTrue(result.isFailure)
        assertEquals("invalid setting", result.exceptionOrNull()?.message)
    }
}
