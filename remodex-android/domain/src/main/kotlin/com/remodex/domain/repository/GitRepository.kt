package com.remodex.domain.repository

import com.remodex.core.model.GitBranchesResult
import com.remodex.core.model.GitCheckoutResult
import com.remodex.core.model.GitCommitResult
import com.remodex.core.model.GitCreateBranchResult
import com.remodex.core.model.GitLogResult
import com.remodex.core.model.GitPullResult
import com.remodex.core.model.GitPushResult
import com.remodex.core.model.GitStatusResult
import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult

interface GitRepository {
    suspend fun execute(action: GitAction): Result<GitActionResult>

    suspend fun getStatus(currentWorkingDirectory: String): GitStatusResult

    suspend fun getBranches(currentWorkingDirectory: String): GitBranchesResult

    suspend fun commit(message: String?, currentWorkingDirectory: String): GitCommitResult

    suspend fun push(currentWorkingDirectory: String): GitPushResult

    suspend fun pull(currentWorkingDirectory: String): GitPullResult

    suspend fun checkout(branch: String, currentWorkingDirectory: String): GitCheckoutResult

    suspend fun createBranch(name: String, currentWorkingDirectory: String): GitCreateBranchResult

    suspend fun getLog(currentWorkingDirectory: String, limit: Int = 10): GitLogResult
}
