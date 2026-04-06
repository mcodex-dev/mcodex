package com.remodex.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ValidatePairingQrUseCaseTest {
    @Test
    fun returnsValidatedQrOnHappyPath() = runTest {
        val repository = FakePairingRepository()
        val useCase = ValidatePairingQrUseCase(repository)

        val result = useCase("qr")

        assertTrue(result.isSuccess)
        assertEquals(sampleQr, result.getOrNull())
    }

    @Test
    fun surfacesValidationFailure() = runTest {
        val repository = FakePairingRepository().apply {
            validateResult = Result.failure(IllegalArgumentException("bad qr"))
        }
        val useCase = ValidatePairingQrUseCase(repository)

        val result = useCase("qr")

        assertTrue(result.isFailure)
        assertEquals("bad qr", result.exceptionOrNull()?.message)
    }
}
