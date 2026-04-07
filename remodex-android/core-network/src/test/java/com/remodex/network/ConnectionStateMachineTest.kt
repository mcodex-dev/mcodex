package com.remodex.network

import com.remodex.core.model.ConnectionPhase
import org.junit.Assert.assertEquals
import org.junit.Test

class ConnectionStateMachineTest {
    @Test
    fun `state machine follows handshake lifecycle`() {
        val machine = ConnectionStateMachine()

        machine.onConnectRequested(sessionId = "session-1", attempt = 0)
        assertEquals(ConnectionPhase.CONNECTING, machine.state.value.phase)

        machine.onSocketOpened(sessionId = "session-1")
        assertEquals(ConnectionPhase.CONNECTED, machine.state.value.phase)

        machine.onAuthenticated()
        assertEquals(ConnectionPhase.AUTHENTICATED, machine.state.value.phase)

        machine.onReady(lastReceivedSequence = 41)
        assertEquals(ConnectionPhase.READY, machine.state.value.phase)
        assertEquals(41, machine.state.value.lastReceivedSequence)

        machine.onDisconnected()
        assertEquals(ConnectionPhase.DISCONNECTED, machine.state.value.phase)
    }

    @Test
    fun `state machine rejects invalid ready transition`() {
        val machine = ConnectionStateMachine()

        machine.onReady(lastReceivedSequence = 0)

        assertEquals(ConnectionPhase.ERROR, machine.state.value.phase)
        assertEquals("Connection state changed unexpectedly.", machine.state.value.detail)
    }
}
