package com.remodex.domain.usecase

import com.remodex.core.model.BillingPackage
import com.remodex.core.model.BillingState
import com.remodex.core.model.ConnectionState
import com.remodex.core.model.GitBranchesResult
import com.remodex.core.model.GitChangedFile
import com.remodex.core.model.GitCheckoutResult
import com.remodex.core.model.GitCommit
import com.remodex.core.model.GitCommitResult
import com.remodex.core.model.GitCreateBranchResult
import com.remodex.core.model.GitDiffTotals
import com.remodex.core.model.GitLogResult
import com.remodex.core.model.GitPullResult
import com.remodex.core.model.GitPushResult
import com.remodex.core.model.GitStatusResult
import com.remodex.core.model.MessageItem
import com.remodex.core.model.PurchaseHost
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.model.ConversationEvent
import com.remodex.domain.model.EntitlementStatus
import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult
import com.remodex.domain.model.SendMessageAck
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.SettingsState
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.model.UpdateSettingsRequest
import com.remodex.domain.model.ValidatedPairingQr
import com.remodex.domain.repository.BillingRepository
import com.remodex.domain.repository.GitRepository
import com.remodex.domain.repository.MessageRepository
import com.remodex.domain.repository.PairingRepository
import com.remodex.domain.repository.SessionRepository
import com.remodex.domain.repository.SettingsRepository
import com.remodex.domain.repository.ThreadRepository
import com.remodex.network.RPCMessage
import com.remodex.pairing.PairingUiState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal val sampleThread = ThreadSummary(
    id = "thread-1",
    title = "Thread",
    preview = "Preview",
    createdAt = 1L,
    updatedAt = 2L,
    cwd = "/tmp",
    projectId = "project-1",
    isArchived = false,
    model = "gpt-5.4",
    modelProvider = "pinkgreen",
    syncState = "synced",
)

internal val sampleMessage = MessageItem(
    id = "message-1",
    threadId = sampleThread.id,
    role = "user",
    kind = "message",
    text = "hello",
    createdAt = 1L,
    turnId = "turn-1",
    itemId = "item-1",
    isStreaming = false,
    deliveryState = "sent",
    orderIndex = 1L,
)

internal val sampleQr = ValidatedPairingQr(
    relayUrl = "wss://relay.example/relay",
    sessionId = "session-1",
    macDeviceId = "mac-1",
    macIdentityPublicKey = "pub-key",
    expiresAt = 9_999_999L,
)

internal val sampleSettings = SettingsState(
    onboardingCompleted = true,
    reasoningEffort = "high",
    accessMode = "full_access",
)

internal val sampleEntitlements = EntitlementStatus(
    hasActiveSubscription = true,
    offerings = listOf(BillingPackage("pro", "Pro", "desc", "$9", "monthly")),
)

internal val sampleGitStatus = GitStatusResult(
    repoRoot = "/tmp",
    currentBranch = "main",
    trackingBranch = "origin/main",
    isDirty = true,
    aheadCount = 1,
    behindCount = 0,
    localOnlyCommitCount = 1,
    state = "dirty",
    canPush = true,
    isPublishedToRemote = true,
    files = listOf(GitChangedFile(path = "A.kt", status = "M")),
    repoDiffTotals = GitDiffTotals(additions = 4, deletions = 1),
)

internal class FakePairingRepository : PairingRepository {
    override val pairingState: MutableStateFlow<PairingUiState> = MutableStateFlow(PairingUiState())
    var validateResult: Result<ValidatedPairingQr> = Result.success(sampleQr)
    var bootstrapResult: Result<Unit> = Result.success(Unit)
    var pairResult: Result<Unit> = Result.success(Unit)

    override fun hasSavedPairing(): Boolean = true

    override suspend fun reconnectTrustedSession(): Result<Unit> = Result.success(Unit)

    override fun beginScanner() = Unit

    override fun clearFailure() = Unit

    override fun clearSavedPairing() = Unit

    override suspend fun validateQr(qrValue: String): Result<ValidatedPairingQr> = validateResult

    override suspend fun bootstrapTrust(validatedQr: ValidatedPairingQr): Result<Unit> = bootstrapResult

    override suspend fun pairWithQr(qrValue: String): Result<Unit> = pairResult
}

internal class FakeSessionRepository : SessionRepository {
    override val connectionState: MutableStateFlow<ConnectionState> = MutableStateFlow(ConnectionState.Disconnected)
    override val conversationEvents: MutableSharedFlow<ConversationEvent> = MutableSharedFlow()

    var resumeResult: Result<ConnectionState> = Result.success(ConnectionState.Connecting)
    var syncThreadsResult: Result<List<ThreadSummary>> = Result.success(listOf(sampleThread))
    var createRemoteThreadResult: Result<ThreadSummary> = Result.success(sampleThread)
    var sendUserMessageResult: Result<SendMessageAck> = Result.success(SendMessageAck(sampleThread.id, "turn-1"))
    var stopTurnResult: Result<Unit> = Result.success(Unit)

    override fun observeConnectionState(): StateFlow<ConnectionState> = connectionState

    override suspend fun connect(url: String, sessionId: String, validatedQr: ValidatedPairingQr?) = Unit

    override suspend fun resumeSession(): Result<ConnectionState> = resumeResult

    override fun disconnect() = Unit

    override fun sendMessage(message: RPCMessage) = Unit

    override suspend fun sendAndAwaitResponse(message: RPCMessage): RPCMessage = RPCMessage(id = message.id)

    override suspend fun syncThreads(): Result<List<ThreadSummary>> = syncThreadsResult

    override suspend fun createRemoteThread(): Result<ThreadSummary> = createRemoteThreadResult

    override suspend fun sendUserMessage(request: SendMessageRequest): Result<SendMessageAck> = sendUserMessageResult

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = stopTurnResult
}

internal class FakeThreadRepository : ThreadRepository {
    val observedThreads = MutableStateFlow(emptyList<ThreadSummary>())
    var getThreadResult: ThreadSummary? = sampleThread
    var createThreadResult: ThreadSummary = sampleThread
    var syncResult: Result<List<ThreadSummary>> = Result.success(listOf(sampleThread))

    override fun observeThreads(): Flow<List<ThreadSummary>> = observedThreads

    override suspend fun getThread(threadId: String): ThreadSummary? = getThreadResult

    override suspend fun createThread(): ThreadSummary = createThreadResult

    override suspend fun syncThreads(): Result<List<ThreadSummary>> = syncResult

    override suspend fun upsertThread(thread: ThreadSummary) = Unit

    override suspend fun upsertThreads(threads: List<ThreadSummary>) = Unit

    override suspend fun archiveThread(threadId: String) = Unit

    override suspend fun unarchiveThread(threadId: String) = Unit

    override suspend fun deleteThread(threadId: String) = Unit
}

internal class FakeMessageRepository : MessageRepository {
    val observedMessages = MutableStateFlow(emptyList<MessageItem>())
    var sendResult: Result<MessageItem> = Result.success(sampleMessage)
    var stopResult: Result<Unit> = Result.success(Unit)

    override fun observeMessages(threadId: String): Flow<List<MessageItem>> = observedMessages

    override suspend fun sendMessage(request: SendMessageRequest): Result<MessageItem> = sendResult

    override suspend fun stopTurn(request: StopTurnRequest): Result<Unit> = stopResult

    override suspend fun addOutgoingMessage(threadId: String, text: String): MessageItem = sampleMessage

    override suspend fun upsertMessage(message: MessageItem) = Unit

    override suspend fun upsertMessages(messages: List<MessageItem>) = Unit

    override suspend fun replaceMessages(threadId: String, messages: List<MessageItem>) = Unit

    override suspend fun markMessageComplete(messageId: String) = Unit

    override suspend fun updateMessageText(messageId: String, text: String?) = Unit
}

internal class FakeSettingsRepository : SettingsRepository {
    private val onboarding = MutableStateFlow(false)
    private val reasoning = MutableStateFlow("medium")
    private val access = MutableStateFlow("on_request")
    private val settings = MutableStateFlow(sampleSettings)

    var updateResult: Result<SettingsState> = Result.success(sampleSettings)

    override val onboardingCompleted: Flow<Boolean> = onboarding
    override suspend fun setOnboardingCompleted(completed: Boolean) {
        onboarding.value = completed
    }

    override val reasoningEffort: Flow<String> = reasoning
    override suspend fun setReasoningEffort(effort: String) {
        reasoning.value = effort
    }

    override val accessMode: Flow<String> = access
    override suspend fun setAccessMode(mode: String) {
        access.value = mode
    }

    override fun observeSettings(): Flow<SettingsState> = settings

    override suspend fun updateSettings(update: UpdateSettingsRequest): Result<SettingsState> {
        update.onboardingCompleted?.let { onboarding.value = it }
        update.reasoningEffort?.let { reasoning.value = it }
        update.accessMode?.let { access.value = it }
        updateResult.getOrNull()?.let { settings.value = it }
        return updateResult
    }
}

internal class FakeBillingRepository : BillingRepository {
    override val state: MutableStateFlow<BillingState> = MutableStateFlow(BillingState())
    var checkResult: Result<EntitlementStatus> = Result.success(sampleEntitlements)

    override suspend fun checkEntitlements(): Result<EntitlementStatus> = checkResult

    override suspend fun fetchOfferings() = Unit

    override suspend fun purchasePackage(host: PurchaseHost, packageId: String) = Unit

    override suspend fun restorePurchases() = Unit
}

internal class FakeGitRepository : GitRepository {
    var executeResult: Result<GitActionResult> = Result.success(GitActionResult.Status(sampleGitStatus))

    override suspend fun execute(action: GitAction): Result<GitActionResult> = executeResult

    override suspend fun getStatus(currentWorkingDirectory: String): GitStatusResult = sampleGitStatus

    override suspend fun getBranches(currentWorkingDirectory: String): GitBranchesResult = GitBranchesResult(
        branches = listOf("feature/git", "main"),
        currentBranch = "main",
        defaultBranch = "main",
    )

    override suspend fun commit(message: String?, currentWorkingDirectory: String): GitCommitResult =
        GitCommitResult(commitHash = "abc1234", branch = "main", summary = message ?: "Changes from Codex")

    override suspend fun push(currentWorkingDirectory: String): GitPushResult =
        GitPushResult(branch = "main", remote = "origin", status = sampleGitStatus)

    override suspend fun pull(currentWorkingDirectory: String): GitPullResult =
        GitPullResult(success = true, status = sampleGitStatus)

    override suspend fun checkout(branch: String, currentWorkingDirectory: String): GitCheckoutResult =
        GitCheckoutResult(currentBranch = branch, trackingBranch = "origin/$branch", status = sampleGitStatus)

    override suspend fun createBranch(name: String, currentWorkingDirectory: String): GitCreateBranchResult =
        GitCreateBranchResult(branchName = name, status = sampleGitStatus)

    override suspend fun getLog(currentWorkingDirectory: String, limit: Int): GitLogResult =
        GitLogResult(listOf(GitCommit("abc", "me", "today", "msg")))
}
