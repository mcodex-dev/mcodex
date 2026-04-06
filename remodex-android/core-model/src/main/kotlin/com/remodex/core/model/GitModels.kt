package com.remodex.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class GitDiffTotals(
    val additions: Int = 0,
    val deletions: Int = 0,
    val binaryFiles: Int = 0,
)

@Serializable
data class GitChangedFile(
    val path: String,
    val status: String,
)

@Serializable
data class GitStatusResult(
    val repoRoot: String? = null,
    @SerialName("branch")
    val currentBranch: String? = null,
    @SerialName("tracking")
    val trackingBranch: String? = null,
    @SerialName("dirty")
    val isDirty: Boolean = false,
    @SerialName("ahead")
    val aheadCount: Int = 0,
    @SerialName("behind")
    val behindCount: Int = 0,
    val localOnlyCommitCount: Int = 0,
    val state: String = "up_to_date",
    val canPush: Boolean = false,
    @SerialName("publishedToRemote")
    val isPublishedToRemote: Boolean = false,
    val files: List<GitChangedFile> = emptyList(),
    @SerialName("diff")
    val repoDiffTotals: GitDiffTotals? = null,
)

@Serializable
data class GitCommitResult(
    @SerialName("hash")
    val commitHash: String = "",
    val branch: String = "",
    val summary: String = "",
)

@Serializable
data class GitPushResult(
    val branch: String = "",
    val remote: String? = null,
    val status: GitStatusResult? = null,
)

@Serializable
data class GitPullResult(
    val success: Boolean = false,
    val status: GitStatusResult? = null,
)

@Serializable
data class GitBranchesResult(
    val branches: List<String> = emptyList(),
    val branchesCheckedOutElsewhere: List<String> = emptyList(),
    val worktreePathByBranch: Map<String, String> = emptyMap(),
    val localCheckoutPath: String? = null,
    @SerialName("current")
    val currentBranch: String? = null,
    @SerialName("default")
    val defaultBranch: String? = null,
)

@Serializable
data class GitCheckoutResult(
    @SerialName("current")
    val currentBranch: String = "",
    @SerialName("tracking")
    val trackingBranch: String? = null,
    val status: GitStatusResult? = null,
)

@Serializable
data class GitCreateBranchResult(
    @SerialName("branch")
    val branchName: String = "",
    val status: GitStatusResult? = null,
)

@Serializable
data class GitStashResult(
    val success: Boolean,
    val stashIndex: Int? = null
)

@Serializable
data class GitStashPopResult(
    val success: Boolean,
    val hasConflicts: Boolean = false
)

@Serializable
data class GitResetResult(
    val success: Boolean,
    val status: GitStatusResult? = null,
)

@Serializable
data class GitRemoteUrlResult(
    val url: String? = null,
    val ownerRepo: String? = null,
)

@Serializable
data class GitLogResult(
    val commits: List<GitCommit>
)

@Serializable
data class GitCommit(
    val hash: String,
    val author: String,
    val date: String,
    val message: String
)
