package com.remodex.domain.usecase

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CheckEntitlementsUseCaseTest {
    @Test
    fun returnsEntitlementsOnHappyPath() = runTest {
        val repository = FakeBillingRepository()
        val useCase = CheckEntitlementsUseCase(repository)

        val result = useCase()

        assertTrue(result.isSuccess)
        assertEquals(sampleEntitlements, result.getOrNull())
    }

    @Test
    fun surfacesEntitlementFailure() = runTest {
        val repository = FakeBillingRepository().apply {
            checkResult = Result.failure(IllegalStateException("billing unavailable"))
        }
        val useCase = CheckEntitlementsUseCase(repository)

        val result = useCase()

        assertTrue(result.isFailure)
        assertEquals("billing unavailable", result.exceptionOrNull()?.message)
    }
}
