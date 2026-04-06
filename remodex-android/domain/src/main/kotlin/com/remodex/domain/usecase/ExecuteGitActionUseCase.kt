package com.remodex.domain.usecase

import com.remodex.domain.model.GitAction
import com.remodex.domain.repository.GitRepository

class ExecuteGitActionUseCase(
    private val gitRepository: GitRepository,
) {
    suspend operator fun invoke(action: GitAction) = gitRepository.execute(action)
}
