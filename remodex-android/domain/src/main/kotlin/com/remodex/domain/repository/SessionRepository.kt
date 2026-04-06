package com.remodex.domain.repository

import com.remodex.core.model.ConnectionState
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.network.RPCMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface SessionRepository {
    val connectionState: StateFlow<ConnectionState>

    val conversationEvents: Flow<ConversationEvent>

    fun observeConnectionState(): StateFlow<ConnectionState>

    suspend fun connect(
        url: String = "",
        sessionId: String = "",
        validatedQr: ValidatedPairingQr? = null,
    )

    suspend fun resumeSession(): Result<ConnectionState>

    fun disconnect()

    fun sendMessage(message: RPCMessage)

    suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage

    suspend fun syncThreads(): Result<List<ThreadSummary>>

    suspend fun createRemoteThread(): Result<ThreadSummary>

    suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck>

    suspend fun stopTurn(request: StopTurnRequest): Result<Unit>
}
