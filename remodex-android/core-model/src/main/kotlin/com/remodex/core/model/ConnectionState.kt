package com.remodex.core.model

enum class ConnectionPhase {
    DISCONNECTED,
    CONNECTING,
    CONNECTED,
    AUTHENTICATED,
    READY,
    ERROR,
}

data class ConnectionState(
    val phase: ConnectionPhase = ConnectionPhase.DISCONNECTED,
    val sessionId: String? = null,
    val attempt: Int = 0,
    val detail: String? = null,
    val lastReceivedSequence: Long = -1,
) {
    companion object {
        val Disconnected = ConnectionState(phase = ConnectionPhase.DISCONNECTED)
        val Connecting = ConnectionState(phase = ConnectionPhase.CONNECTING)

        fun connected(sessionId: String?): ConnectionState {
            return ConnectionState(
                phase = ConnectionPhase.CONNECTED,
                sessionId = sessionId,
            )
        }

        fun authenticated(sessionId: String?): ConnectionState {
            return ConnectionState(
                phase = ConnectionPhase.AUTHENTICATED,
                sessionId = sessionId,
            )
        }

        fun ready(sessionId: String?, lastReceivedSequence: Long): ConnectionState {
            return ConnectionState(
                phase = ConnectionPhase.READY,
                sessionId = sessionId,
                lastReceivedSequence = lastReceivedSequence,
            )
        }

        fun error(sessionId: String?, attempt: Int, detail: String?): ConnectionState {
            return ConnectionState(
                phase = ConnectionPhase.ERROR,
                sessionId = sessionId,
                attempt = attempt,
                detail = detail,
            )
        }
    }
}
