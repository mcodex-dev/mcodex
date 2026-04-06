package com.remodex.data.git

import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult
import com.remodex.domain.repository.GitRepository
import com.remodex.service.git.GitActionsService
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GitRepositoryImpl @Inject constructor(
    private val gitActionsService: GitActionsService
) : GitRepository {

    override suspend fun execute(action: GitAction): Result<GitActionResult> = runCatching {
        when (action) {
            is GitAction.Status -> GitActionResult.Status(gitActionsService.getStatus(action.currentWorkingDirectory))
            is GitAction.Branches -> GitActionResult.Branches(gitActionsService.getBranches(action.currentWorkingDirectory))
            is GitAction.Commit -> GitActionResult.Commit(
                gitActionsService.commit(action.message, action.currentWorkingDirectory)
            )
            is GitAction.Push -> GitActionResult.Push(gitActionsService.push(action.currentWorkingDirectory))
            is GitAction.Pull -> GitActionResult.Pull(gitActionsService.pull(action.currentWorkingDirectory))
            is GitAction.Checkout -> GitActionResult.Checkout(
                gitActionsService.checkout(action.branch, action.currentWorkingDirectory)
            )
            is GitAction.CreateBranch -> GitActionResult.CreateBranch(
                gitActionsService.createBranch(action.name, action.currentWorkingDirectory)
            )
            is GitAction.Log -> GitActionResult.Log(
                gitActionsService.getLog(action.currentWorkingDirectory, action.limit)
            )
        }
    }

    override suspend fun getStatus(currentWorkingDirectory: String) =
        gitActionsService.getStatus(currentWorkingDirectory)

    override suspend fun getBranches(currentWorkingDirectory: String) =
        gitActionsService.getBranches(currentWorkingDirectory)

    override suspend fun commit(message: String?, currentWorkingDirectory: String) =
        gitActionsService.commit(message, currentWorkingDirectory)

    override suspend fun push(currentWorkingDirectory: String) =
        gitActionsService.push(currentWorkingDirectory)

    override suspend fun pull(currentWorkingDirectory: String) =
        gitActionsService.pull(currentWorkingDirectory)

    override suspend fun checkout(branch: String, currentWorkingDirectory: String) =
        gitActionsService.checkout(branch, currentWorkingDirectory)

    override suspend fun createBranch(name: String, currentWorkingDirectory: String) =
        gitActionsService.createBranch(name, currentWorkingDirectory)

    override suspend fun getLog(currentWorkingDirectory: String, limit: Int) =
        gitActionsService.getLog(currentWorkingDirectory, limit)
}
