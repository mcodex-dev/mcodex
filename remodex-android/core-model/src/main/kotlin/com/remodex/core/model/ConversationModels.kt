package com.remodex.core.model

data class ThreadSummary(
    val id: String,
    val title: String?,
    val preview: String?,
    val createdAt: Long,
    val updatedAt: Long,
    val cwd: String?,
    val projectId: String?,
    val isArchived: Boolean,
    val model: String,
    val modelProvider: String,
    val syncState: String
)

data class MessageItem(
    val id: String,
    val threadId: String,
    val role: String,
    val kind: String,
    val text: String?,
    val createdAt: Long,
    val turnId: String?,
    val itemId: String?,
    val isStreaming: Boolean,
    val deliveryState: String,
    val orderIndex: Long
)
