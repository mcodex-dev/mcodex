package com.remodex.data.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import app.cash.turbine.test
import com.remodex.core.model.MessageItem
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class FlowEmissionTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private var databaseName: String? = null
    private var database: AppDatabase? = null

    private val passphraseStore = object : DatabasePassphraseStore {
        override fun getOrCreatePassphrase(): ByteArray = ByteArray(32) { 5 }
        override fun clearPassphrase() = Unit
    }

    @After
    fun tearDown() {
        database?.close()
        databaseName?.let { deleteDatabaseArtifacts(it) }
    }

    @Test
    fun reactiveQueriesEmitUpdatesAfterRepositoryWrites() = runTest {
        databaseName = "flow-emission-${System.nanoTime()}.db"
        database = EncryptedDatabaseProvider(passphraseStore, DatabaseRecoveryMonitor())
            .openDatabase(context, requireNotNull(databaseName))

        val fakeSessionRepository = FakeSessionRepository()
        val threadRepository = ThreadRepositoryImpl(
            requireNotNull(database).threadDao(),
            fakeSessionRepository,
            backgroundScope,
        )
        val messageRepository = MessageRepositoryImpl(
            requireNotNull(database).messageDao(),
            requireNotNull(database).threadDao(),
            fakeSessionRepository,
            backgroundScope,
        )

        threadRepository.observeThreads().test {
            assertEquals(emptyList<ThreadSummary>(), awaitItem())

            val createdThread = threadRepository.createThread()
            val emittedThreads = awaitItem()
            assertEquals(createdThread.id, emittedThreads.single().id)

            messageRepository.observeMessages(createdThread.id).test {
                assertEquals(emptyList<MessageItem>(), awaitItem())

                val emittedMessage = messageRepository.addOutgoingMessage(createdThread.id, "Persisted first")

                val messages = awaitItem()
                assertEquals(emittedMessage.id, messages.single().id)
                cancelAndIgnoreRemainingEvents()
            }

            cancelAndIgnoreRemainingEvents()
        }
    }

    private fun deleteDatabaseArtifacts(databaseName: String) {
        context.deleteDatabase(databaseName)
        val databasePath = context.getDatabasePath(databaseName)
        listOf("-shm", "-wal", "-journal").forEach { suffix ->
            databasePath.parentFile?.resolve(databasePath.name + suffix)?.delete()
        }
    }

    private class FakeSessionRepository : SessionRepository {
        override val connectionState: MutableStateFlow<com.remodex.core.model.ConnectionState> =
            MutableStateFlow(com.remodex.core.model.ConnectionState.Disconnected)
        override val conversationEvents: MutableSharedFlow<ConversationEvent> = MutableSharedFlow()

        override fun observeConnectionState(): StateFlow<com.remodex.core.model.ConnectionState> = connectionState
    override suspend fun connect(url: String, sessionId: String, validatedQr: ValidatedPairingQr?) = Unit
        override suspend fun resumeSession(): Result<com.remodex.core.model.ConnectionState> = Result.success(connectionState.value)
        override fun disconnect() = Unit
        override fun sendMessage(message: RPCMessage) = Unit
        override suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage = RPCMessage(id = message.id)
        override suspend fun syncThreads(): Result<List<ThreadSummary>> = Result.success(emptyList())
        override suspend fun createRemoteThread(): Result<ThreadSummary> = Result.failure(IllegalStateException("unused"))
        override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> =
            Result.success(SendMessageAck(request.threadId, "turn-1"))
        override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = Result.success(Unit)
    }
}
