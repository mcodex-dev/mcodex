package com.remodex.service.git

import com.remodex.core.model.GitBranchesResult
import com.remodex.core.model.GitCheckoutResult
import com.remodex.core.model.GitCommitResult
import com.remodex.core.model.GitCreateBranchResult
import com.remodex.core.model.GitLogResult
import com.remodex.core.model.GitPullResult
import com.remodex.core.model.GitPushResult
import com.remodex.core.model.GitRemoteUrlResult
import com.remodex.core.model.GitResetResult
import com.remodex.core.model.GitStashPopResult
import com.remodex.core.model.GitStashResult
import com.remodex.core.model.GitStatusResult
import com.remodex.domain.repository.SessionRepository
import com.remodex.network.RPCMessage
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitActionsService @Inject constructor(
    private val sessionRepository: SessionRepository,
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getStatus(currentWorkingDirectory: String): GitStatusResult {
        return sendGitCommand("git/status", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun commit(message: String?, currentWorkingDirectory: String): GitCommitResult {
        return sendGitCommand(
            method = "git/commit",
            params = paramsWithWorkingDirectory(currentWorkingDirectory) {
                if (!message.isNullOrBlank()) {
                    put("message", JsonPrimitive(message))
                }
            },
        )
    }

    suspend fun push(currentWorkingDirectory: String): GitPushResult {
        return sendGitCommand("git/push", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun pull(currentWorkingDirectory: String): GitPullResult {
        return sendGitCommand("git/pull", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun getBranches(currentWorkingDirectory: String): GitBranchesResult {
        return sendGitCommand("git/branches", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun checkout(branch: String, currentWorkingDirectory: String): GitCheckoutResult {
        return sendGitCommand(
            method = "git/checkout",
            params = paramsWithWorkingDirectory(currentWorkingDirectory) {
                put("branch", JsonPrimitive(branch))
            },
        )
    }

    suspend fun createBranch(name: String, currentWorkingDirectory: String): GitCreateBranchResult {
        return sendGitCommand(
            method = "git/createBranch",
            params = paramsWithWorkingDirectory(currentWorkingDirectory) {
                put("name", JsonPrimitive(name))
            },
        )
    }

    suspend fun stash(currentWorkingDirectory: String): GitStashResult {
        return sendGitCommand("git/stash", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun stashPop(currentWorkingDirectory: String): GitStashPopResult {
        return sendGitCommand("git/stashPop", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun resetToRemote(currentWorkingDirectory: String): GitResetResult {
        return sendGitCommand(
            method = "git/resetToRemote",
            params = paramsWithWorkingDirectory(currentWorkingDirectory) {
                put("confirm", JsonPrimitive("discard_runtime_changes"))
            },
        )
    }

    suspend fun getRemoteUrl(currentWorkingDirectory: String): GitRemoteUrlResult {
        return sendGitCommand("git/remoteUrl", paramsWithWorkingDirectory(currentWorkingDirectory))
    }

    suspend fun getLog(currentWorkingDirectory: String, limit: Int = 10): GitLogResult {
        return sendGitCommand(
            method = "git/log",
            params = paramsWithWorkingDirectory(currentWorkingDirectory) {
                put("limit", JsonPrimitive(limit))
            },
        )
    }

    private suspend inline fun <reified T> sendGitCommand(
        method: String,
        params: JsonObject,
    ): T {
        val rpcMessage = RPCMessage(
            id = generateId(),
            method = method,
            params = params,
        )

        return try {
            val response = sessionRepository.sendAndAwaitResponse(rpcMessage)
            val result = response.result
            if (result != null) {
                json.decodeFromJsonElement(result)
            } else {
                throw response.toGitException()
            }
        } catch (e: GitException) {
            Timber.e(e, "Git command failed: $method")
            throw e
        } catch (e: Exception) {
            Timber.e(e, "Git command failed: $method")
            throw e
        }
    }

    private fun paramsWithWorkingDirectory(
        currentWorkingDirectory: String,
        builder: kotlinx.serialization.json.JsonObjectBuilder.() -> Unit = {},
    ): JsonObject {
        val normalizedWorkingDirectory = normalizeWorkingDirectory(currentWorkingDirectory)
        return buildJsonObject {
            put("cwd", JsonPrimitive(normalizedWorkingDirectory))
            builder()
        }
    }

    private fun normalizeWorkingDirectory(currentWorkingDirectory: String): String {
        val normalized = currentWorkingDirectory.trim()
        if (normalized.isEmpty()) {
            throw GitException(
                message = "The selected local folder is not available on this Mac.",
                code = "missing_working_directory",
            )
        }
        return normalized
    }

    private fun generateId(): String {
        return "git-${System.currentTimeMillis()}-${(0..9999).random()}"
    }

    private fun RPCMessage.toGitException(): GitException {
        val errorCode = (error?.data as? JsonObject)
            ?.get("errorCode")
            ?.jsonPrimitive
            ?.contentOrNull
        return GitException(
            message = error?.message ?: "Unknown error",
            code = errorCode,
        )
    }
}

class GitException(
    message: String,
    val code: String? = null,
) : Exception(message)
