package com.remodex.data.git

import com.remodex.core.model.ConnectionState
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.repository.SessionRepository
import com.remodex.network.RPCMessage
import com.remodex.service.git.GitActionsService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GitRepositoryWorkflowTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `repository executes full git workflow with cwd scoped rpc commands`() = runTest {
        val sessionRepository = WorkflowSessionRepository(
            responses = ArrayDeque(
                listOf(
                    rpcResult("""{"repoRoot":"/tmp/project","branch":"feature/git","tracking":"origin/feature/git","dirty":true,"ahead":1,"behind":0,"localOnlyCommitCount":1,"state":"dirty","canPush":true,"publishedToRemote":true,"files":[{"path":"src/Main.kt","status":"M"}],"diff":{"additions":4,"deletions":1,"binaryFiles":0}}"""),
                    rpcResult("""{"hash":"abc1234","branch":"feature/git","summary":"1 file changed"}"""),
                    rpcResult("""{"branch":"feature/git","remote":"origin","status":{"repoRoot":"/tmp/project","branch":"feature/git","tracking":"origin/feature/git","dirty":false,"ahead":0,"behind":0,"localOnlyCommitCount":0,"state":"up_to_date","canPush":false,"publishedToRemote":true,"files":[]}}"""),
                    rpcResult("""{"branches":["feature/git","main"],"branchesCheckedOutElsewhere":[],"worktreePathByBranch":{},"localCheckoutPath":"/tmp/project","current":"feature/git","default":"main"}"""),
                    rpcResult("""{"current":"main","tracking":"origin/main","status":{"repoRoot":"/tmp/project","branch":"main","tracking":"origin/main","dirty":false,"ahead":0,"behind":0,"localOnlyCommitCount":0,"state":"up_to_date","canPush":false,"publishedToRemote":true,"files":[]}}"""),
                    rpcResult("""{"branch":"feature/new-branch","status":{"repoRoot":"/tmp/project","branch":"feature/new-branch","tracking":null,"dirty":false,"ahead":0,"behind":0,"localOnlyCommitCount":0,"state":"needs_publish","canPush":true,"publishedToRemote":false,"files":[]}}"""),
                ),
            ),
        )
        val repository = GitRepositoryImpl(GitActionsService(sessionRepository))
        val cwd = "/tmp/project"

        val status = repository.execute(GitAction.Status(cwd)).getOrThrow() as GitActionResult.Status
        val commit = repository.execute(GitAction.Commit("Ship it", cwd)).getOrThrow() as GitActionResult.Commit
        val push = repository.execute(GitAction.Push(cwd)).getOrThrow() as GitActionResult.Push
        val branches = repository.execute(GitAction.Branches(cwd)).getOrThrow() as GitActionResult.Branches
        val checkout = repository.execute(GitAction.Checkout("main", cwd)).getOrThrow() as GitActionResult.Checkout
        val createBranch = repository.execute(GitAction.CreateBranch("feature/new-branch", cwd)).getOrThrow() as GitActionResult.CreateBranch

        assertEquals("feature/git", status.value.currentBranch)
        assertEquals("abc1234", commit.value.commitHash)
        assertEquals("origin", push.value.remote)
        assertEquals(listOf("feature/git", "main"), branches.value.branches)
        assertEquals("main", checkout.value.currentBranch)
        assertEquals("feature/new-branch", createBranch.value.branchName)
        assertTrue(sessionRepository.recordedMessages.all { it.params?.get("cwd")?.toString()?.contains(cwd) == true })
        assertEquals(
            listOf("git/status", "git/commit", "git/push", "git/branches", "git/checkout", "git/createBranch"),
            sessionRepository.recordedMessages.mapNotNull { it.method },
        )
    }

    private fun rpcResult(resultJson: String): RPCMessage {
        return RPCMessage(
            id = "git-workflow",
            result = json.parseToJsonElement(resultJson),
        )
    }
}

private class WorkflowSessionRepository(
    private val responses: ArrayDeque<RPCMessage>,
) : SessionRepository {
    override val connectionState: StateFlow<ConnectionState> = MutableStateFlow(ConnectionState.Disconnected)
    override val conversationEvents: Flow<ConversationEvent> = MutableSharedFlow()

    val recordedMessages = mutableListOf<RPCMessage>()

    override fun observeConnectionState(): StateFlow<ConnectionState> = connectionState

    override suspend fun connect(url: String, sessionId: String, validatedQr: ValidatedPairingQr?) = Unit

    override suspend fun resumeSession(): Result<ConnectionState> = Result.success(ConnectionState.Connecting)

    override fun disconnect() = Unit

    override fun sendMessage(message: RPCMessage) = Unit

    override suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage {
        recordedMessages += message
        return responses.removeFirst()
    }

    override suspend fun syncThreads() = Result.success(emptyList<com.remodex.core.model.ThreadSummary>())

    override suspend fun createRemoteThread(): Result<com.remodex.core.model.ThreadSummary> {
        error("Not used in git workflow tests")
    }

    override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> {
        error("Not used in git workflow tests")
    }

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = Result.success(Unit)
}
