package com.remodex.network

import com.remodex.core.model.ConnectionState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

data class RealtimeConnectionConfig(
    val url: String,
    val sessionId: String,
    val certificatePins: List<String> = emptyList(),
    val heartbeatIntervalMillis: Long = 30_000,
    val autoReconnect: Boolean = true,
)

interface RealtimeTransport {
    val connectionState: StateFlow<ConnectionState>
    val inboundMessages: Flow<String>

    suspend fun connect(config: RealtimeConnectionConfig)

    fun disconnect(reason: String = "Client disconnected")

    fun sendRaw(text: String): Boolean

    fun markAuthenticated()

    fun markReady(lastReceivedSequence: Long)

    fun markError(detail: String)
}
