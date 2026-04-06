package com.remodex.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["thread_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["thread_id", "order_index"]),
        Index(value = ["thread_id", "created_at"])
    ]
)
data class MessageEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "thread_id")
    val threadId: String,

    @ColumnInfo(name = "role")
    val role: String,

    @ColumnInfo(name = "kind")
    val kind: String,

    @ColumnInfo(name = "text")
    val text: String?,

    @ColumnInfo(name = "file_mentions")
    val fileMentions: String?,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "turn_id")
    val turnId: String?,

    @ColumnInfo(name = "item_id")
    val itemId: String?,

    @ColumnInfo(name = "is_streaming")
    val isStreaming: Boolean = false,

    @ColumnInfo(name = "delivery_state")
    val deliveryState: String,

    @ColumnInfo(name = "attachments")
    val attachments: String?,

    @ColumnInfo(name = "plan_state")
    val planState: String?,

    @ColumnInfo(name = "order_index")
    val orderIndex: Long,

    @ColumnInfo(name = "subagent_action")
    val subagentAction: String?
)
