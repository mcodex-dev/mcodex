package com.remodex.domain.repository

import com.remodex.core.model.MessageItem
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun observeMessages(threadId: String): Flow<List<MessageItem>>

    suspend fun sendMessage(request: SendMessageRequest): Result<MessageItem>

    suspend fun stopTurn(request: StopTurnRequest): Result<Unit>

    suspend fun addOutgoingMessage(threadId: String, text: String): MessageItem

    suspend fun upsertMessage(message: MessageItem)

    suspend fun upsertMessages(messages: List<MessageItem>)

    suspend fun replaceMessages(threadId: String, messages: List<MessageItem>)

    suspend fun markMessageComplete(messageId: String)

    suspend fun updateMessageText(messageId: String, text: String?)
}
