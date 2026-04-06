package com.remodex.service.git

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.core.model.GitBranchesResult
import com.remodex.core.model.GitStatusResult
import com.remodex.domain.model.GitAction
import com.remodex.domain.model.GitActionResult
import com.remodex.domain.usecase.ExecuteGitActionUseCase
import com.remodex.domain.usecase.GetGitStatusUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GitActionsViewModel @Inject constructor(
    private val getGitStatusUseCase: GetGitStatusUseCase,
    private val executeGitActionUseCase: ExecuteGitActionUseCase
) : ViewModel() {

    private val _status = MutableStateFlow<GitStatusResult?>(null)
    val status: StateFlow<GitStatusResult?> = _status.asStateFlow()

    private val _branches = MutableStateFlow<GitBranchesResult?>(null)
    val branches: StateFlow<GitBranchesResult?> = _branches.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun loadStatus(currentWorkingDirectory: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            try {
                _status.value = getGitStatusUseCase(currentWorkingDirectory)
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _isLoading.value = false
            }
        }
    }

    fun loadBranches(currentWorkingDirectory: String) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.Branches(currentWorkingDirectory))
            result.fold(
                onSuccess = { actionResult ->
                    if (actionResult is GitActionResult.Branches) {
                        _branches.value = actionResult.value
                    }
                },
                onFailure = { e ->
                    _error.value = e.message
                }
            )
            _isLoading.value = false
        }
    }

    fun commit(currentWorkingDirectory: String, message: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.Commit(message, currentWorkingDirectory))
            result.fold(
                onSuccess = {
                    loadStatus(currentWorkingDirectory)
                    onSuccess()
                },
                onFailure = { e ->
                    _error.value = e.message
                    _isLoading.value = false
                }
            )
        }
    }

    fun push(currentWorkingDirectory: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.Push(currentWorkingDirectory))
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { e ->
                    _error.value = e.message
                }
            )
            _isLoading.value = false
        }
    }

    fun pull(currentWorkingDirectory: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.Pull(currentWorkingDirectory))
            result.fold(
                onSuccess = { onSuccess() },
                onFailure = { e ->
                    _error.value = e.message
                }
            )
            _isLoading.value = false
        }
    }

    fun checkout(currentWorkingDirectory: String, branch: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.Checkout(branch, currentWorkingDirectory))
            result.fold(
                onSuccess = {
                    loadStatus(currentWorkingDirectory)
                    onSuccess()
                },
                onFailure = { e ->
                    _error.value = e.message
                    _isLoading.value = false
                }
            )
        }
    }

    fun createBranch(currentWorkingDirectory: String, name: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isLoading.value = true
            _error.value = null
            val result = executeGitActionUseCase(GitAction.CreateBranch(name, currentWorkingDirectory))
            result.fold(
                onSuccess = {
                    loadBranches(currentWorkingDirectory)
                    loadStatus(currentWorkingDirectory)
                    onSuccess()
                },
                onFailure = { e ->
                    _error.value = e.message
                    _isLoading.value = false
                }
            )
        }
    }
}
