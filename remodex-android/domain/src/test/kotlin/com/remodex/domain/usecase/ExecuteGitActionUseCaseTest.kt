package com.remodex.domain.usecase

import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertTrue
import org.junit.Test

class ExecuteGitActionUseCaseTest {
    @Test
    fun executesGitActionOnHappyPath() = runTest {
        val repository = FakeGitRepository()
        val useCase = ExecuteGitActionUseCase(repository)

        val result = useCase(GitAction.Status("/tmp/project"))

        assertTrue(result.getOrNull() is GitActionResult.Status)
    }

    @Test
    fun surfacesGitExecutionFailure() = runTest {
        val repository = FakeGitRepository().apply {
            executeResult = Result.failure(IllegalStateException("git failed"))
        }
        val useCase = ExecuteGitActionUseCase(repository)

        val result = useCase(GitAction.Push("/tmp/project"))

        assertTrue(result.isFailure)
    }
}
