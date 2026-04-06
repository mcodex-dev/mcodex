package com.remodex.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "threads",
    indices = [
        Index(value = ["is_archived"]),
        Index(value = ["updated_at"])
    ]
)
data class ThreadEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "title")
    val title: String?,

    @ColumnInfo(name = "name")
    val name: String?,

    @ColumnInfo(name = "preview")
    val preview: String?,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "updated_at")
    val updatedAt: Long,

    @ColumnInfo(name = "cwd")
    val cwd: String?,

    @ColumnInfo(name = "project_id")
    val projectId: String?,

    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,

    @ColumnInfo(name = "forked_from_thread_id")
    val forkedFromThreadId: String?,

    @ColumnInfo(name = "parent_thread_id")
    val parentThreadId: String?,

    @ColumnInfo(name = "agent_id")
    val agentId: String?,

    @ColumnInfo(name = "agent_nickname")
    val agentNickname: String?,

    @ColumnInfo(name = "model")
    val model: String,

    @ColumnInfo(name = "model_provider")
    val modelProvider: String,

    @ColumnInfo(name = "sync_state")
    val syncState: String
)
