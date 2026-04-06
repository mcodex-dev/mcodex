package com.remodex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.usecase.CreateThreadUseCase
import com.remodex.domain.usecase.ObserveThreadsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ContentViewModel @Inject constructor(
    observeThreadsUseCase: ObserveThreadsUseCase,
    private val createThreadUseCase: CreateThreadUseCase
) : ViewModel() {

    private val _selectedThreadId = MutableStateFlow<String?>(null)
    val selectedThreadId: StateFlow<String?> = _selectedThreadId

    val threads: StateFlow<List<ThreadSummary>> = observeThreadsUseCase()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun selectThread(threadId: String) {
        _selectedThreadId.value = threadId
    }

    fun createNewThread() {
        viewModelScope.launch {
            val thread = createThreadUseCase()
            _selectedThreadId.value = thread.id
        }
    }
}
