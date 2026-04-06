package com.remodex.domain.usecase

import com.remodex.domain.repository.GitRepository

class GetGitStatusUseCase(
    private val gitRepository: GitRepository
) {
    suspend operator fun invoke(currentWorkingDirectory: String) = gitRepository.getStatus(currentWorkingDirectory)
}
