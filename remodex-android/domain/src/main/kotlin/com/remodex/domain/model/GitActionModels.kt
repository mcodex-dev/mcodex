package com.remodex.domain.model

import com.remodex.core.model.GitBranchesResult
import com.remodex.core.model.GitCheckoutResult
import com.remodex.core.model.GitCommitResult
import com.remodex.core.model.GitCreateBranchResult
import com.remodex.core.model.GitLogResult
import com.remodex.core.model.GitPullResult
import com.remodex.core.model.GitPushResult
import com.remodex.core.model.GitStatusResult

sealed interface GitAction {
    data class Status(val currentWorkingDirectory: String) : GitAction
    data class Branches(val currentWorkingDirectory: String) : GitAction
    data class Commit(val message: String?, val currentWorkingDirectory: String) : GitAction
    data class Push(val currentWorkingDirectory: String) : GitAction
    data class Pull(val currentWorkingDirectory: String) : GitAction
    data class Checkout(val branch: String, val currentWorkingDirectory: String) : GitAction
    data class CreateBranch(val name: String, val currentWorkingDirectory: String) : GitAction
    data class Log(val currentWorkingDirectory: String, val limit: Int = 10) : GitAction
}

sealed interface GitActionResult {
    data class Status(val value: GitStatusResult) : GitActionResult
    data class Branches(val value: GitBranchesResult) : GitActionResult
    data class Commit(val value: GitCommitResult) : GitActionResult
    data class Push(val value: GitPushResult) : GitActionResult
    data class Pull(val value: GitPullResult) : GitActionResult
    data class Checkout(val value: GitCheckoutResult) : GitActionResult
    data class CreateBranch(val value: GitCreateBranchResult) : GitActionResult
    data class Log(val value: GitLogResult) : GitActionResult
}
