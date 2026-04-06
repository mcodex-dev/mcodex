package com.remodex.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "change_sets",
    foreignKeys = [
        ForeignKey(
            entity = ThreadEntity::class,
            parentColumns = ["id"],
            childColumns = ["thread_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["thread_id", "created_at"]),
        Index(value = ["assistant_message_id"]),
        Index(value = ["turn_id"], unique = true)
    ]
)
data class ChangeSetEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: String,

    @ColumnInfo(name = "thread_id")
    val threadId: String,

    @ColumnInfo(name = "turn_id")
    val turnId: String,

    @ColumnInfo(name = "assistant_message_id")
    val assistantMessageId: String?,

    @ColumnInfo(name = "repo_root")
    val repoRoot: String?,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "finalized_at")
    val finalizedAt: Long?,

    @ColumnInfo(name = "status")
    val status: String,

    @ColumnInfo(name = "source")
    val source: String,

    @ColumnInfo(name = "forward_patch")
    val forwardPatch: String,

    @ColumnInfo(name = "inverse_patch")
    val inversePatch: String?,

    @ColumnInfo(name = "patch_hash")
    val patchHash: String,

    @ColumnInfo(name = "file_changes_json")
    val fileChangesJson: String?,

    @ColumnInfo(name = "unsupported_reasons_json")
    val unsupportedReasonsJson: String?,

    @ColumnInfo(name = "reverted_at")
    val revertedAt: Long?,

    @ColumnInfo(name = "revert_attempted_at")
    val revertAttemptedAt: Long?,

    @ColumnInfo(name = "last_revert_error")
    val lastRevertError: String?,

    @ColumnInfo(name = "fallback_patch_count")
    val fallbackPatchCount: Int
)
