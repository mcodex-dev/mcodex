package com.remodex.domain.usecase

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveSettingsUseCaseTest {
    @Test
    fun emitsSettingsSnapshotOnHappyPath() = runTest {
        val repository = FakeSettingsRepository()
        val useCase = ObserveSettingsUseCase(repository)

        val result = useCase().first()

        assertEquals(sampleSettings, result)
    }

    @Test
    fun emitsUpdatedSettingsState() = runTest {
        val updated = sampleSettings.copy(accessMode = "on_request")
        val repository = FakeSettingsRepository().apply {
            updateResult = Result.success(updated)
        }
        repository.updateSettings(UpdateSettingsRequest(accessMode = "on_request"))
        val useCase = ObserveSettingsUseCase(repository)

        val result = useCase().first()

        assertEquals(updated, result)
    }
}
