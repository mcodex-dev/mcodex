package com.remodex.data.local

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.remodex.data.local.entity.ChangeSetEntity
import com.remodex.data.local.entity.MessageEntity
import com.remodex.data.local.entity.ThreadEntity
import java.util.UUID

internal class FakeDatabasePassphraseStore(
    initialPassphrase: ByteArray = ByteArray(32) { 7 },
    var replacementPassphrase: ByteArray = ByteArray(32) { 9 }
) : DatabasePassphraseStore {
    var currentPassphrase: ByteArray = initialPassphrase.copyOf()
    var clearCalls: Int = 0

    override fun getOrCreatePassphrase(): ByteArray = currentPassphrase.copyOf()

    override fun clearPassphrase() {
        clearCalls += 1
        currentPassphrase = replacementPassphrase.copyOf()
    }
}

internal fun testContext(): Context = ApplicationProvider.getApplicationContext()

internal fun uniqueDatabaseName(prefix: String): String = "$prefix-${UUID.randomUUID()}.db"

internal fun deleteDatabaseArtifacts(context: Context, databaseName: String) {
    context.deleteDatabase(databaseName)
    val databasePath = context.getDatabasePath(databaseName)
    listOf("-shm", "-wal", "-journal").forEach { suffix ->
        databasePath.parentFile?.resolve(databasePath.name + suffix)?.delete()
    }
}

internal fun sampleThread(
    id: String = UUID.randomUUID().toString(),
    title: String = "Thread"
): ThreadEntity {
    val now = System.currentTimeMillis()
    return ThreadEntity(
        id = id,
        title = title,
        name = null,
        preview = "Preview",
        createdAt = now,
        updatedAt = now,
        cwd = "/tmp/project",
        projectId = "project-1",
        isArchived = false,
        forkedFromThreadId = null,
        parentThreadId = null,
        agentId = null,
        agentNickname = null,
        model = "gpt-5.4",
        modelProvider = "pinkgreen",
        syncState = "local"
    )
}

internal fun sampleMessage(
    threadId: String,
    id: String = UUID.randomUUID().toString(),
    orderIndex: Long = 0L,
    text: String = "hello"
): MessageEntity = MessageEntity(
    id = id,
    threadId = threadId,
    role = "assistant",
    kind = "chat",
    text = text,
    fileMentions = null,
    createdAt = System.currentTimeMillis(),
    turnId = "turn-1",
    itemId = "item-1",
    isStreaming = false,
    deliveryState = "confirmed",
    attachments = null,
    planState = null,
    orderIndex = orderIndex,
    subagentAction = null
)

internal fun sampleChangeSet(
    threadId: String,
    id: String = UUID.randomUUID().toString()
): ChangeSetEntity = ChangeSetEntity(
    id = id,
    threadId = threadId,
    turnId = "turn-$id",
    assistantMessageId = "assistant-$id",
    repoRoot = "/tmp/project",
    createdAt = System.currentTimeMillis(),
    finalizedAt = System.currentTimeMillis(),
    status = "ready",
    source = "turnDiff",
    forwardPatch = "diff --git a/file b/file",
    inversePatch = "diff --git a/file b/file",
    patchHash = "hash-$id",
    fileChangesJson = "[]",
    unsupportedReasonsJson = "[]",
    revertedAt = null,
    revertAttemptedAt = null,
    lastRevertError = null,
    fallbackPatchCount = 0
)
