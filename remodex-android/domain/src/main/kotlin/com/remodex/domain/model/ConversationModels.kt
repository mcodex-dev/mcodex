package com.remodex.domain.model

import com.remodex.core.model.MessageItem
import com.remodex.core.model.ThreadSummary

data class SendMessageRequest(
    val threadId: String,
    val text: String,
)

data class SendMessageAck(
    val threadId: String,
    val turnId: String? = null,
)

data class StopTurnRequest(
    val threadId: String,
    val turnId: String? = null,
)

sealed interface ConversationEvent {
    data class ThreadsSynced(val threads: List<ThreadSummary>) : ConversationEvent

    data class ThreadUpserted(val thread: ThreadSummary) : ConversationEvent

    data class MessageUpserted(val message: MessageItem) : ConversationEvent

    data class MessageDelta(
        val threadId: String,
        val messageId: String,
        val delta: String,
        val createdAt: Long,
        val turnId: String? = null,
        val itemId: String? = null,
        val orderIndex: Long = createdAt,
        val kind: String = "message",
        val role: String = "assistant",
    ) : ConversationEvent

    data class MessageCompleted(
        val threadId: String,
        val messageId: String,
        val finalText: String? = null,
        val createdAt: Long,
        val turnId: String? = null,
        val itemId: String? = null,
        val orderIndex: Long = createdAt,
        val kind: String = "message",
        val role: String = "assistant",
    ) : ConversationEvent
}
