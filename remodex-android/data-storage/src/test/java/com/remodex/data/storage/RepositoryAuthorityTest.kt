package com.remodex.data.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.remodex.core.model.ConnectionState
import com.remodex.core.model.ThreadSummary
import com.remodex.data.local.AppDatabase
import com.remodex.data.local.DatabasePassphraseStore
import com.remodex.data.local.DatabaseRecoveryMonitor
import com.remodex.data.local.EncryptedDatabaseProvider
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.repository.SessionRepository
import com.remodex.network.RPCMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RepositoryAuthorityTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private var databaseName: String? = null
    private var database: AppDatabase? = null

    private val passphraseStore = object : DatabasePassphraseStore {
        override fun getOrCreatePassphrase(): ByteArray = ByteArray(32) { 7 }
        override fun clearPassphrase() = Unit
    }

    @After
    fun tearDown() {
        database?.close()
        databaseName?.let { deleteDatabaseArtifacts(it) }
    }

    @Test
    fun newerLocalThreadStateBeatsOlderTransportEvent() = runTest {
        val fakeSessionRepository = FakeSessionRepository()
        val threadRepository = newThreadRepository(fakeSessionRepository, backgroundScope)

        val local = sampleThread(id = "thread-1", title = "Local", updatedAt = 200L)
        threadRepository.upsertThread(local)

        fakeSessionRepository.conversationEvents.emit(
            ConversationEvent.ThreadUpserted(sampleThread(id = "thread-1", title = "Older remote", updatedAt = 100L)),
        )
        runCurrent()

        assertEquals("Local", threadRepository.getThread("thread-1")?.title)

        fakeSessionRepository.conversationEvents.emit(
            ConversationEvent.ThreadUpserted(sampleThread(id = "thread-1", title = "Newest remote", updatedAt = 300L)),
        )
        runCurrent()

        assertEquals("Newest remote", threadRepository.getThread("thread-1")?.title)
    }

    @Test
    fun localQueuedMessageRemainsAuthoritativeWhenTransportSendFails() = runTest {
        val fakeSessionRepository = FakeSessionRepository().apply {
            sendMessageResult = Result.failure(IllegalStateException("offline"))
        }
        val threadRepository = newThreadRepository(fakeSessionRepository, backgroundScope)
        val messageRepository = newMessageRepository(fakeSessionRepository, backgroundScope)
        threadRepository.upsertThread(sampleThread(id = "thread-2"))

        val result = messageRepository.sendMessage(SendMessageRequest("thread-2", "Hello local"))
        val persisted = messageRepository.observeMessages("thread-2").first()

        assertTrue(result.isFailure)
        assertEquals(1, persisted.size)
        assertEquals("Hello local", persisted.single().text)
        assertEquals("failed", persisted.single().deliveryState)
    }

    @Test
    fun outOfOrderStreamingEventsDoNotDuplicateOrDowngradeMessageState() = runTest {
        val fakeSessionRepository = FakeSessionRepository()
        val threadRepository = newThreadRepository(fakeSessionRepository, backgroundScope)
        val messageRepository = newMessageRepository(fakeSessionRepository, backgroundScope)
        threadRepository.upsertThread(sampleThread(id = "thread-3"))

        fakeSessionRepository.conversationEvents.emit(
            ConversationEvent.MessageCompleted(
                threadId = "thread-3",
                messageId = "assistant-1",
                finalText = "Hello there",
                createdAt = 20L,
                itemId = "item-1",
            ),
        )
        runCurrent()

        fakeSessionRepository.conversationEvents.emit(
            ConversationEvent.MessageDelta(
                threadId = "thread-3",
                messageId = "assistant-1",
                delta = "Hello",
                createdAt = 10L,
                itemId = "item-1",
            ),
        )
        runCurrent()

        val persisted = messageRepository.observeMessages("thread-3").first()

        assertEquals(1, persisted.size)
        assertEquals("Hello there", persisted.single().text)
        assertFalse(persisted.single().isStreaming)
        assertEquals("delivered", persisted.single().deliveryState)
    }

    private fun newThreadRepository(
        fakeSessionRepository: FakeSessionRepository,
        scope: CoroutineScope,
    ): ThreadRepositoryImpl {
        databaseName = "authority-${System.nanoTime()}.db"
        database = EncryptedDatabaseProvider(passphraseStore, DatabaseRecoveryMonitor())
            .openDatabase(context, requireNotNull(databaseName))
        return ThreadRepositoryImpl(requireNotNull(database).threadDao(), fakeSessionRepository, scope)
    }

    private fun newMessageRepository(
        fakeSessionRepository: FakeSessionRepository,
        scope: CoroutineScope,
    ): MessageRepositoryImpl {
        return MessageRepositoryImpl(
            requireNotNull(database).messageDao(),
            requireNotNull(database).threadDao(),
            fakeSessionRepository,
            scope,
        )
    }

    private fun deleteDatabaseArtifacts(databaseName: String) {
        context.deleteDatabase(databaseName)
        val databasePath = context.getDatabasePath(databaseName)
        listOf("-shm", "-wal", "-journal").forEach { suffix ->
            databasePath.parentFile?.resolve(databasePath.name + suffix)?.delete()
        }
    }

    private fun sampleThread(id: String = "thread-1", title: String = "Thread", updatedAt: Long = 2L): ThreadSummary {
        return ThreadSummary(
            id = id,
            title = title,
            preview = null,
            createdAt = 1L,
            updatedAt = updatedAt,
            cwd = "/tmp",
            projectId = "project-1",
            isArchived = false,
            model = "gpt-5.4",
            modelProvider = "pinkgreen",
            syncState = "synced",
        )
    }

    private class FakeSessionRepository : SessionRepository {
        override val connectionState: MutableStateFlow<ConnectionState> = MutableStateFlow(ConnectionState.Disconnected)
        override val conversationEvents: MutableSharedFlow<ConversationEvent> = MutableSharedFlow()
        var sendMessageResult: Result<SendMessageAck> = Result.success(SendMessageAck("thread-1", "turn-1"))

        override fun observeConnectionState(): StateFlow<ConnectionState> = connectionState
    override suspend fun connect(url: String, sessionId: String, validatedQr: ValidatedPairingQr?) = Unit
        override suspend fun resumeSession(): Result<ConnectionState> = Result.success(connectionState.value)
        override fun disconnect() = Unit
        override fun sendMessage(message: RPCMessage) = Unit
        override suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage = RPCMessage(id = message.id)
        override suspend fun syncThreads(): Result<List<ThreadSummary>> = Result.success(emptyList())
        override suspend fun createRemoteThread(): Result<ThreadSummary> = Result.failure(IllegalStateException("unused"))
        override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> = sendMessageResult
        override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = Result.success(Unit)
    }
}
