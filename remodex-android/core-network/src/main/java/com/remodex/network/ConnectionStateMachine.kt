package com.remodex.network

import com.remodex.core.model.ConnectionPhase
import com.remodex.core.model.ConnectionState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ConnectionStateMachine {
    enum class State {
        DISCONNECTED,
        CONNECTING,
        CONNECTED,
        AUTHENTICATED,
        READY,
        ERROR,
    }

    private val _state = MutableStateFlow(ConnectionState.Disconnected)
    val state: StateFlow<ConnectionState> = _state.asStateFlow()

    fun onConnectRequested(sessionId: String?, attempt: Int) {
        transition(
            allowedFrom = setOf(State.DISCONNECTED, State.ERROR, State.READY, State.CONNECTED, State.AUTHENTICATED),
            next = ConnectionState(
                phase = ConnectionPhase.CONNECTING,
                sessionId = sessionId,
                attempt = attempt,
            ),
        )
    }

    fun onSocketOpened(sessionId: String?) {
        transition(
            allowedFrom = setOf(State.CONNECTING),
            next = ConnectionState.connected(sessionId),
        )
    }

    fun onAuthenticated() {
        val current = _state.value
        transition(
            allowedFrom = setOf(State.CONNECTED),
            next = ConnectionState.authenticated(current.sessionId),
        )
    }

    fun onReady(lastReceivedSequence: Long) {
        val current = _state.value
        transition(
            allowedFrom = setOf(State.AUTHENTICATED, State.CONNECTED),
            next = ConnectionState.ready(current.sessionId, lastReceivedSequence),
        )
    }

    fun onDisconnected() {
        _state.value = ConnectionState.Disconnected
    }

    fun onError(detail: String, attempt: Int) {
        val current = _state.value
        _state.value = ConnectionState.error(
            sessionId = current.sessionId,
            attempt = attempt,
            detail = detail,
        )
    }

    private fun transition(allowedFrom: Set<State>, next: ConnectionState) {
        val currentState = currentState()
        require(currentState in allowedFrom) {
            "Invalid transition from $currentState to ${next.phase}"
        }
        _state.value = next
    }

    fun currentState(): State {
        return when (_state.value.phase) {
            ConnectionPhase.DISCONNECTED -> State.DISCONNECTED
            ConnectionPhase.CONNECTING -> State.CONNECTING
            ConnectionPhase.CONNECTED -> State.CONNECTED
            ConnectionPhase.AUTHENTICATED -> State.AUTHENTICATED
            ConnectionPhase.READY -> State.READY
            ConnectionPhase.ERROR -> State.ERROR
        }
    }
}
