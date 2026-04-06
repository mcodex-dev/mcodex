package com.remodex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.repository.ThreadRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ArchivedListViewModel @Inject constructor(
    private val threadRepository: ThreadRepository
) : ViewModel() {

    val archivedThreads = threadRepository.observeThreads()
        .map { threads -> threads.filter { it.isArchived } }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun unarchiveThread(threadId: String) {
        viewModelScope.launch {
            threadRepository.unarchiveThread(threadId)
        }
    }

    fun deleteThread(threadId: String) {
        viewModelScope.launch {
            threadRepository.deleteThread(threadId)
        }
    }
}
