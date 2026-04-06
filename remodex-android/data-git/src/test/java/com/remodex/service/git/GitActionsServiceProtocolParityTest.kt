package com.remodex.service.git

import com.remodex.core.model.GitChangedFile
import com.remodex.core.model.GitDiffTotals
import com.remodex.core.model.GitStatusResult
import com.remodex.core.model.ConnectionState
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.repository.SessionRepository
import com.remodex.network.RPCError
import com.remodex.network.RPCMessage
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.content
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GitActionsServiceProtocolParityTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun `status sends cwd and decodes iOS-compatible repo sync payload`() = runTest {
        val sessionRepository = RecordingSessionRepository(
            responses = ArrayDeque(
                listOf(
                    rpcResult(
                        """
                        {
                          "repoRoot": "/tmp/project",
                          "branch": "feature/git",
                          "tracking": "origin/feature/git",
                          "dirty": true,
                          "ahead": 2,
                          "behind": 1,
                          "localOnlyCommitCount": 3,
                          "state": "dirty_and_behind",
                          "canPush": true,
                          "publishedToRemote": true,
                          "files": [
                            {"path": "src/Main.kt", "status": "M"},
                            {"path": "README.md", "status": "??"}
                          ],
                          "diff": {"additions": 12, "deletions": 5, "binaryFiles": 1}
                        }
                        """.trimIndent(),
                    ),
                ),
            ),
        )
        val service = GitActionsService(sessionRepository)

        val result = service.getStatus(" /tmp/project ")

        assertEquals("git/status", sessionRepository.recordedMessages.single().method)
        assertEquals(
            "/tmp/project",
            sessionRepository.recordedMessages.single().params?.get("cwd")?.jsonPrimitive?.content,
        )
        assertEquals(
            GitStatusResult(
                repoRoot = "/tmp/project",
                currentBranch = "feature/git",
                trackingBranch = "origin/feature/git",
                isDirty = true,
                aheadCount = 2,
                behindCount = 1,
                localOnlyCommitCount = 3,
                state = "dirty_and_behind",
                canPush = true,
                isPublishedToRemote = true,
                files = listOf(
                    GitChangedFile(path = "src/Main.kt", status = "M"),
                    GitChangedFile(path = "README.md", status = "??"),
                ),
                repoDiffTotals = GitDiffTotals(additions = 12, deletions = 5, binaryFiles = 1),
            ),
            result,
        )
    }

    @Test
    fun `commit omits blank message and decode matches bridge payload`() = runTest {
        val sessionRepository = RecordingSessionRepository(
            responses = ArrayDeque(
                listOf(
                    rpcResult(
                        """
                        {
                          "hash": "abc1234",
                          "branch": "feature/git",
                          "summary": "2 files changed"
                        }
                        """.trimIndent(),
                    ),
                ),
            ),
        )
        val service = GitActionsService(sessionRepository)

        val result = service.commit("   ", "/tmp/project")

        val params = requireNotNull(sessionRepository.recordedMessages.single().params)
        assertEquals("git/commit", sessionRepository.recordedMessages.single().method)
        assertEquals("/tmp/project", params.getValue("cwd").jsonPrimitive.content)
        assertNull(params["message"])
        assertEquals("abc1234", result.commitHash)
        assertEquals("feature/git", result.branch)
        assertEquals("2 files changed", result.summary)
    }

    @Test
    fun `push pull branches checkout and createBranch preserve protocol parity`() = runTest {
        val sessionRepository = RecordingSessionRepository(
            responses = ArrayDeque(
                listOf(
                    rpcResult(
                        """
                        {
                          "branch": "feature/git",
                          "remote": "origin",
                          "status": {
                            "repoRoot": "/tmp/project",
                            "branch": "feature/git",
                            "tracking": "origin/feature/git",
                            "dirty": false,
                            "ahead": 0,
                            "behind": 0,
                            "localOnlyCommitCount": 0,
                            "state": "up_to_date",
                            "canPush": false,
                            "publishedToRemote": true,
                            "files": []
                          }
                        }
                        """.trimIndent(),
                    ),
                    rpcResult(
                        """
                        {
                          "success": true,
                          "status": {
                            "repoRoot": "/tmp/project",
                            "branch": "feature/git",
                            "tracking": "origin/feature/git",
                            "dirty": false,
                            "ahead": 0,
                            "behind": 0,
                            "localOnlyCommitCount": 0,
                            "state": "up_to_date",
                            "canPush": false,
                            "publishedToRemote": true,
                            "files": []
                          }
                        }
                        """.trimIndent(),
                    ),
                    rpcResult(
                        """
                        {
                          "branches": ["feature/git", "main"],
                          "branchesCheckedOutElsewhere": ["release"],
                          "worktreePathByBranch": {"release": "/tmp/worktrees/release"},
                          "localCheckoutPath": "/tmp/project",
                          "current": "feature/git",
                          "default": "main"
                        }
                        """.trimIndent(),
                    ),
                    rpcResult(
                        """
                        {
                          "current": "main",
                          "tracking": "origin/main",
                          "status": {
                            "repoRoot": "/tmp/project",
                            "branch": "main",
                            "tracking": "origin/main",
                            "dirty": false,
                            "ahead": 0,
                            "behind": 0,
                            "localOnlyCommitCount": 0,
                            "state": "up_to_date",
                            "canPush": false,
                            "publishedToRemote": true,
                            "files": []
                          }
                        }
                        """.trimIndent(),
                    ),
                    rpcResult(
                        """
                        {
                          "branch": "feature/new-branch",
                          "status": {
                            "repoRoot": "/tmp/project",
                            "branch": "feature/new-branch",
                            "tracking": null,
                            "dirty": false,
                            "ahead": 0,
                            "behind": 0,
                            "localOnlyCommitCount": 0,
                            "state": "needs_publish",
                            "canPush": true,
                            "publishedToRemote": false,
                            "files": []
                          }
                        }
                        """.trimIndent(),
                    ),
                ),
            ),
        )
        val service = GitActionsService(sessionRepository)

        val push = service.push("/tmp/project")
        val pull = service.pull("/tmp/project")
        val branches = service.getBranches("/tmp/project")
        val checkout = service.checkout("main", "/tmp/project")
        val createBranch = service.createBranch("feature/new-branch", "/tmp/project")

        assertEquals(listOf("git/push", "git/pull", "git/branches", "git/checkout", "git/createBranch"), sessionRepository.recordedMessages.mapNotNull { it.method })
        assertEquals("feature/git", push.branch)
        assertEquals("origin", push.remote)
        assertTrue(pull.success)
        assertEquals(listOf("feature/git", "main"), branches.branches)
        assertEquals(listOf("release"), branches.branchesCheckedOutElsewhere)
        assertEquals("/tmp/worktrees/release", branches.worktreePathByBranch["release"])
        assertEquals("main", checkout.currentBranch)
        assertEquals("origin/main", checkout.trackingBranch)
        assertEquals("feature/new-branch", createBranch.branchName)

        val checkoutParams = requireNotNull(sessionRepository.recordedMessages[3].params)
        assertEquals("main", checkoutParams.getValue("branch").jsonPrimitive.content)

        val createBranchParams = requireNotNull(sessionRepository.recordedMessages[4].params)
        assertEquals("feature/new-branch", createBranchParams.getValue("name").jsonPrimitive.content)
    }

    @Test
    fun `bridge error code is preserved for git failures`() = runTest {
        val sessionRepository = RecordingSessionRepository(
            responses = ArrayDeque(
                listOf(
                    RPCMessage(
                        id = "git-test-error",
                        error = RPCError(
                            code = -32000,
                            message = "Nothing to commit.",
                            data = buildJsonObject { put("errorCode", "nothing_to_commit") },
                        ),
                    ),
                ),
            ),
        )
        val service = GitActionsService(sessionRepository)

        val error = runCatching {
            service.commit("Ship it", "/tmp/project")
        }.exceptionOrNull() as GitException

        assertEquals("nothing_to_commit", error.code)
        assertEquals("Nothing to commit.", error.message)
    }

    @Test
    fun `blank working directory fails before sending rpc`() = runTest {
        val sessionRepository = RecordingSessionRepository()
        val service = GitActionsService(sessionRepository)

        val error = runCatching {
            service.getStatus("   ")
        }.exceptionOrNull() as GitException

        assertEquals("missing_working_directory", error.code)
        assertTrue(error.message!!.contains("selected local folder", ignoreCase = true))
        assertFalse(sessionRepository.recordedMessages.isNotEmpty())
    }

    private fun rpcResult(resultJson: String): RPCMessage {
        return RPCMessage(
            id = "git-test",
            result = json.parseToJsonElement(resultJson),
        )
    }
}

private class RecordingSessionRepository(
    private val responses: ArrayDeque<RPCMessage> = ArrayDeque(),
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
        return responses.removeFirstOrNull() ?: error("No queued RPC response for ${message.method}")
    }

    override suspend fun syncThreads() = Result.success(emptyList<com.remodex.core.model.ThreadSummary>())

    override suspend fun createRemoteThread(): Result<com.remodex.core.model.ThreadSummary> {
        error("Not used in git tests")
    }

    override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> {
        error("Not used in git tests")
    }

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = Result.success(Unit)
}
