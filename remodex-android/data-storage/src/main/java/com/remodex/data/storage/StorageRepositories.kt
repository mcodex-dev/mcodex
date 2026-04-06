package com.remodex.data.storage

import com.remodex.core.model.MessageItem
import com.remodex.core.model.ThreadSummary
import com.remodex.data.local.dao.MessageDao
import com.remodex.data.local.dao.ThreadDao
import com.remodex.data.local.entity.MessageEntity
import com.remodex.data.local.entity.ThreadEntity
import com.remodex.data.local.preferences.UserPreferences
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.SettingsState
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.UpdateSettingsRequest
import com.remodex.domain.repository.MessageRepository
import com.remodex.domain.repository.SessionRepository
import com.remodex.domain.repository.SettingsRepository
import com.remodex.domain.repository.ThreadRepository
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@Singleton
class ThreadRepositoryImpl @Inject constructor(
    private val threadDao: ThreadDao,
    private val sessionRepository: SessionRepository,
    private val applicationScope: CoroutineScope,
) : ThreadRepository {

    init {
        applicationScope.launch {
            sessionRepository.conversationEvents.collectLatest { event ->
                when (event) {
                    is ConversationEvent.ThreadsSynced -> upsertThreads(event.threads)
                    is ConversationEvent.ThreadUpserted -> reconcileThread(event.thread)
                    else -> Unit
                }
            }
        }
    }

    override fun observeThreads(): Flow<List<ThreadSummary>> =
        threadDao.getActiveThreads().map { threads -> threads.map(ThreadEntity::toSummary) }

    override suspend fun getThread(threadId: String): ThreadSummary? =
        threadDao.getThread(threadId)?.toSummary()

    override suspend fun createThread(): ThreadSummary {
        sessionRepository.createRemoteThread().getOrNull()?.let { remoteThread ->
            upsertThread(remoteThread)
            return remoteThread
        }

        val now = System.currentTimeMillis()
        val entity = ThreadEntity(
            id = UUID.randomUUID().toString(),
            title = "New chat",
            name = null,
            preview = null,
            createdAt = now,
            updatedAt = now,
            cwd = null,
            projectId = null,
            isArchived = false,
            forkedFromThreadId = null,
            parentThreadId = null,
            agentId = null,
            agentNickname = null,
            model = "gpt-5.4",
            modelProvider = "pinkgreen",
            syncState = "local"
        )
        threadDao.insertThread(entity)
        return entity.toSummary()
    }

    override suspend fun syncThreads(): Result<List<ThreadSummary>> {
        return sessionRepository.syncThreads().mapCatching { threads ->
            upsertThreads(threads)
            threads
        }
    }

    override suspend fun upsertThread(thread: ThreadSummary) {
        threadDao.insertThread(thread.toEntity())
    }

    override suspend fun upsertThreads(threads: List<ThreadSummary>) {
        threadDao.insertThreads(threads.map(ThreadSummary::toEntity))
    }

    override suspend fun archiveThread(threadId: String) {
        threadDao.archiveThread(threadId)
    }

    override suspend fun unarchiveThread(threadId: String) {
        threadDao.unarchiveThread(threadId)
    }

    override suspend fun deleteThread(threadId: String) {
        threadDao.deleteThread(threadId)
    }

    private suspend fun reconcileThread(remote: ThreadSummary) {
        val local = threadDao.getThread(remote.id)
        if (local == null) {
            threadDao.insertThread(remote.toEntity())
            return
        }

        if (remote.updatedAt < local.updatedAt && local.syncState != "local") {
            return
        }

        threadDao.insertThread(local.merge(remote))
    }
}

@Singleton
class MessageRepositoryImpl @Inject constructor(
    private val messageDao: MessageDao,
    private val threadDao: ThreadDao,
    private val sessionRepository: SessionRepository,
    private val applicationScope: CoroutineScope,
) : MessageRepository {

    init {
        applicationScope.launch {
            sessionRepository.conversationEvents.collectLatest { event ->
                when (event) {
                    is ConversationEvent.MessageUpserted -> reconcileRemoteMessage(event.message)
                    is ConversationEvent.MessageDelta -> applyMessageDelta(event)
                    is ConversationEvent.MessageCompleted -> applyMessageCompleted(event)
                    else -> Unit
                }
            }
        }
    }

    override fun observeMessages(threadId: String): Flow<List<MessageItem>> =
        messageDao.getMessagesForThread(threadId).map { messages -> messages.map(MessageEntity::toItem) }

    override suspend fun sendMessage(request: SendMessageRequest): Result<MessageItem> = runCatching {
        require(request.text.isNotBlank()) { "Message text must not be blank" }

        val localMessage = addOutgoingMessage(request.threadId, request.text)
        updateThreadPreview(request.threadId, request.text, localMessage.createdAt)

        sessionRepository.sendUserMessage(request).fold(
            onSuccess = {
                messageDao.updateDeliveryState(localMessage.id, "sent")
            },
            onFailure = { error ->
                messageDao.updateDeliveryState(localMessage.id, "failed")
                throw error
            },
        )

        requireNotNull(messageDao.getMessage(localMessage.id)).toItem()
    }

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = sessionRepository.stopTurn(request)

    override suspend fun addOutgoingMessage(threadId: String, text: String): MessageItem {
        val nextOrder = (messageDao.getMaxOrderIndex(threadId) ?: -1L) + 1L
        val entity = MessageEntity(
            id = UUID.randomUUID().toString(),
            threadId = threadId,
            role = "user",
            kind = "message",
            text = text,
            fileMentions = null,
            createdAt = System.currentTimeMillis(),
            turnId = null,
            itemId = null,
            isStreaming = false,
            deliveryState = "local",
            attachments = null,
            planState = null,
            orderIndex = nextOrder,
            subagentAction = null
        )
        messageDao.insertMessage(entity)
        return entity.toItem()
    }

    override suspend fun upsertMessage(message: MessageItem) {
        messageDao.insertMessage(message.toEntity())
    }

    override suspend fun upsertMessages(messages: List<MessageItem>) {
        messageDao.insertMessages(messages.map(MessageItem::toEntity))
    }

    override suspend fun replaceMessages(threadId: String, messages: List<MessageItem>) {
        messageDao.replaceMessages(threadId, messages.map(MessageItem::toEntity))
    }

    override suspend fun markMessageComplete(messageId: String) {
        messageDao.markMessageComplete(messageId)
    }

    override suspend fun updateMessageText(messageId: String, text: String?) {
        messageDao.updateMessageText(messageId, text)
    }

    private suspend fun reconcileRemoteMessage(remote: MessageItem) {
        val existing = findExistingMessage(remote.threadId, remote.id, remote.itemId)
        val merged = existing?.mergeWith(remote) ?: remote
        messageDao.insertMessage(merged.toEntity())
        updateThreadPreview(remote.threadId, merged.text, merged.createdAt)
    }

    private suspend fun applyMessageDelta(event: ConversationEvent.MessageDelta) {
        val existing = findExistingMessage(event.threadId, event.messageId, event.itemId)
        val merged = if (existing == null) {
            MessageItem(
                id = event.messageId,
                threadId = event.threadId,
                role = event.role,
                kind = event.kind,
                text = event.delta,
                createdAt = event.createdAt,
                turnId = event.turnId,
                itemId = event.itemId,
                isStreaming = true,
                deliveryState = "streaming",
                orderIndex = event.orderIndex,
            )
        } else {
            existing.copy(
                text = existing.text.appendDelta(event.delta),
                turnId = existing.turnId ?: event.turnId,
                itemId = existing.itemId ?: event.itemId,
                isStreaming = true,
                deliveryState = maxDeliveryState(existing.deliveryState, "streaming"),
                orderIndex = maxOf(existing.orderIndex, event.orderIndex),
            )
        }
        messageDao.insertMessage(merged.toEntity())
        updateThreadPreview(event.threadId, merged.text, merged.createdAt)
    }

    private suspend fun applyMessageCompleted(event: ConversationEvent.MessageCompleted) {
        val existing = findExistingMessage(event.threadId, event.messageId, event.itemId)
        val merged = if (existing == null) {
            MessageItem(
                id = event.messageId,
                threadId = event.threadId,
                role = event.role,
                kind = event.kind,
                text = event.finalText,
                createdAt = event.createdAt,
                turnId = event.turnId,
                itemId = event.itemId,
                isStreaming = false,
                deliveryState = "delivered",
                orderIndex = event.orderIndex,
            )
        } else {
            existing.copy(
                text = pickMostCompleteText(existing.text, event.finalText),
                turnId = existing.turnId ?: event.turnId,
                itemId = existing.itemId ?: event.itemId,
                isStreaming = false,
                deliveryState = maxDeliveryState(existing.deliveryState, "delivered"),
                orderIndex = maxOf(existing.orderIndex, event.orderIndex),
            )
        }
        messageDao.insertMessage(merged.toEntity())
        updateThreadPreview(event.threadId, merged.text, merged.createdAt)
    }

    private suspend fun findExistingMessage(
        threadId: String,
        messageId: String,
        itemId: String?,
    ): MessageItem? {
        return when {
            itemId != null -> messageDao.getMessageByItemId(threadId, itemId)?.toItem()
            else -> messageDao.getMessage(messageId)?.toItem()
        }
    }

    private suspend fun updateThreadPreview(threadId: String, preview: String?, updatedAt: Long) {
        val currentThread = threadDao.getThread(threadId) ?: return
        if (updatedAt < currentThread.updatedAt && !currentThread.preview.isNullOrBlank()) {
            return
        }
        threadDao.insertThread(
            currentThread.copy(
                preview = preview ?: currentThread.preview,
                updatedAt = maxOf(currentThread.updatedAt, updatedAt),
                syncState = if (currentThread.syncState == "local") currentThread.syncState else "synced",
            ),
        )
    }
}

@Singleton
class SettingsRepositoryImpl @Inject constructor(
    private val userPreferences: UserPreferences
) : SettingsRepository {
    override val onboardingCompleted: Flow<Boolean> = userPreferences.hasCompletedOnboarding

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        userPreferences.setOnboardingCompleted(completed)
    }

    override val reasoningEffort: Flow<String> = userPreferences.reasoningEffort

    override suspend fun setReasoningEffort(effort: String) {
        userPreferences.setReasoningEffort(effort)
    }

    override val accessMode: Flow<String> = userPreferences.accessMode

    override suspend fun setAccessMode(mode: String) {
        userPreferences.setAccessMode(mode)
    }

    override fun observeSettings(): Flow<SettingsState> {
        return combine(onboardingCompleted, reasoningEffort, accessMode) { completed, effort, mode ->
            SettingsState(
                onboardingCompleted = completed,
                reasoningEffort = effort,
                accessMode = mode,
            )
        }
    }

    override suspend fun updateSettings(update: UpdateSettingsRequest): Result<SettingsState> = runCatching {
        update.onboardingCompleted?.let(userPreferences::setOnboardingCompleted)
        update.reasoningEffort?.let(userPreferences::setReasoningEffort)
        update.accessMode?.let(userPreferences::setAccessMode)

        SettingsState(
            onboardingCompleted = update.onboardingCompleted ?: onboardingCompleted.firstValue(),
            reasoningEffort = update.reasoningEffort ?: reasoningEffort.firstValue(),
            accessMode = update.accessMode ?: accessMode.firstValue(),
        )
    }
}

private fun ThreadEntity.toSummary(): ThreadSummary = ThreadSummary(
    id = id,
    title = title ?: name,
    preview = preview,
    createdAt = createdAt,
    updatedAt = updatedAt,
    cwd = cwd,
    projectId = projectId,
    isArchived = isArchived,
    model = model,
    modelProvider = modelProvider,
    syncState = syncState
)

private fun ThreadSummary.toEntity(): ThreadEntity = ThreadEntity(
    id = id,
    title = title,
    name = null,
    preview = preview,
    createdAt = createdAt,
    updatedAt = updatedAt,
    cwd = cwd,
    projectId = projectId,
    isArchived = isArchived,
    forkedFromThreadId = null,
    parentThreadId = null,
    agentId = null,
    agentNickname = null,
    model = model,
    modelProvider = modelProvider,
    syncState = syncState
)

private fun ThreadEntity.merge(remote: ThreadSummary): ThreadEntity = copy(
    title = remote.title ?: title,
    preview = remote.preview ?: preview,
    createdAt = minOf(createdAt, remote.createdAt),
    updatedAt = maxOf(updatedAt, remote.updatedAt),
    cwd = remote.cwd ?: cwd,
    projectId = remote.projectId ?: projectId,
    isArchived = remote.isArchived,
    model = remote.model,
    modelProvider = remote.modelProvider,
    syncState = remote.syncState,
)

private fun MessageEntity.toItem(): MessageItem = MessageItem(
    id = id,
    threadId = threadId,
    role = role,
    kind = kind,
    text = text,
    createdAt = createdAt,
    turnId = turnId,
    itemId = itemId,
    isStreaming = isStreaming,
    deliveryState = deliveryState,
    orderIndex = orderIndex
)

private fun MessageItem.toEntity(): MessageEntity = MessageEntity(
    id = id,
    threadId = threadId,
    role = role,
    kind = kind,
    text = text,
    fileMentions = null,
    createdAt = createdAt,
    turnId = turnId,
    itemId = itemId,
    isStreaming = isStreaming,
    deliveryState = deliveryState,
    attachments = null,
    planState = null,
    orderIndex = orderIndex,
    subagentAction = null
)

private fun MessageItem.mergeWith(remote: MessageItem): MessageItem = copy(
    id = remote.id.ifBlank { id },
    role = remote.role.ifBlank { role },
    kind = remote.kind.ifBlank { kind },
    text = pickMostCompleteText(text, remote.text),
    createdAt = minOf(createdAt, remote.createdAt),
    turnId = turnId ?: remote.turnId,
    itemId = itemId ?: remote.itemId,
    isStreaming = if (deliveryPriority(remote.deliveryState) >= deliveryPriority(deliveryState)) {
        remote.isStreaming
    } else {
        isStreaming
    },
    deliveryState = maxDeliveryState(deliveryState, remote.deliveryState),
    orderIndex = maxOf(orderIndex, remote.orderIndex),
)

private fun String?.appendDelta(delta: String): String {
    if (delta.isEmpty()) return this.orEmpty()
    val existing = this.orEmpty()
    return when {
        existing.isEmpty() -> delta
        existing.endsWith(delta) -> existing
        else -> existing + delta
    }
}

private fun pickMostCompleteText(current: String?, incoming: String?): String? {
    return when {
        incoming.isNullOrBlank() -> current
        current.isNullOrBlank() -> incoming
        incoming.length >= current.length -> incoming
        else -> current
    }
}

private fun maxDeliveryState(current: String, incoming: String): String {
    return if (deliveryPriority(incoming) >= deliveryPriority(current)) incoming else current
}

private fun deliveryPriority(state: String): Int = when (state) {
    "local" -> 0
    "sending" -> 1
    "sent" -> 2
    "streaming" -> 3
    "failed" -> 4
    "delivered" -> 5
    else -> 0
}

private suspend fun Flow<Boolean>.firstValue(): Boolean = first()

private suspend fun Flow<String>.firstValue(): String = first()
