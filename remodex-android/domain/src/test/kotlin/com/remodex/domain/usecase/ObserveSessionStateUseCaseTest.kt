package com.remodex.domain.usecase

import com.remodex.core.model.ConnectionState
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveSessionStateUseCaseTest {
    @Test
    fun exposesCurrentSessionStateOnHappyPath() {
        val repository = FakeSessionRepository().apply {
            connectionState.value = ConnectionState.Connecting
        }
        val useCase = ObserveSessionStateUseCase(repository)

        val flow = useCase()

        assertEquals(ConnectionState.Connecting, flow.value)
    }

    @Test
    fun exposesErrorSessionState() {
        val errorState = ConnectionState.error(sessionId = "s1", attempt = 2, detail = "offline")
        val repository = FakeSessionRepository().apply {
            connectionState.value = errorState
        }
        val useCase = ObserveSessionStateUseCase(repository)

        val flow = useCase()

        assertEquals(errorState, flow.value)
    }
}
