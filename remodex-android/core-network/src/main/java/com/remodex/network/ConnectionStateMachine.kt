package com.remodex.network

import com.remodex.core.model.ConnectionPhase
import com.remodex.core.model.ConnectionState
import io.sentry.Breadcrumb
import io.sentry.Sentry
import io.sentry.SentryLevel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import timber.log.Timber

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
        if (currentState !in allowedFrom) {
            val failure = IllegalStateException("Invalid transition from $currentState to ${next.phase}")
            connectionStateLog(
                step = "invalid transition",
                detail = failure.message,
                throwable = failure,
                sentryLevel = SentryLevel.ERROR,
                captureEvent = true,
                captureException = true,
            )
            _state.value = ConnectionState.error(
                sessionId = next.sessionId ?: _state.value.sessionId,
                attempt = maxOf(next.attempt, _state.value.attempt),
                detail = "Connection state changed unexpectedly.",
            )
            return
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

private const val PAIRING_DEBUG_TAG = "PairingDebug"

private fun connectionStateLog(
    step: String,
    detail: String? = null,
    throwable: Throwable? = null,
    sentryLevel: SentryLevel = SentryLevel.INFO,
    captureEvent: Boolean = false,
    captureException: Boolean = false,
) {
    val message = buildString {
        append("PairingFlow | ")
        append(step)
        if (!detail.isNullOrBlank()) {
            append(" | ")
            append(detail)
        }
    }
    if (throwable != null) {
        Timber.tag(PAIRING_DEBUG_TAG).w(throwable, message)
    } else {
        Timber.tag(PAIRING_DEBUG_TAG).d(message)
    }
    runCatching {
        val breadcrumb = Breadcrumb()
        breadcrumb.setCategory("pairing.connection")
        breadcrumb.setType("debug")
        breadcrumb.setLevel(sentryLevel)
        breadcrumb.setMessage(message)
        Sentry.addBreadcrumb(breadcrumb)
        if (captureException && throwable != null) {
            Sentry.captureException(throwable)
        }
        if (captureEvent) {
            Sentry.captureMessage(message)
        }
    }
}
