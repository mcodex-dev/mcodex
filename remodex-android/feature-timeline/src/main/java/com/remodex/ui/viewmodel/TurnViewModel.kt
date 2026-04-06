package com.remodex.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.remodex.core.model.MessageItem
import com.remodex.core.model.ThreadSummary
import com.remodex.domain.model.SendMessageRequest
import com.remodex.domain.model.StopTurnRequest
import com.remodex.domain.repository.MessageRepository
import com.remodex.domain.repository.ThreadRepository
import com.remodex.domain.usecase.SendMessageUseCase
import com.remodex.domain.usecase.StopTurnUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TurnViewModel @Inject constructor(
    private val threadRepository: ThreadRepository,
    private val messageRepository: MessageRepository,
    private val sendMessageUseCase: SendMessageUseCase,
    private val stopTurnUseCase: StopTurnUseCase,
) : ViewModel() {

    private val _thread = MutableStateFlow<ThreadSummary?>(null)
    val thread: StateFlow<ThreadSummary?> = _thread

    private val _messages = MutableStateFlow<List<MessageItem>>(emptyList())
    val messages: StateFlow<List<MessageItem>> = _messages

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading

    private val _composerText = MutableStateFlow("")
    val composerText: StateFlow<String> = _composerText

    private var currentThreadId: String? = null
    private var messagesJob: Job? = null

    fun loadThread(threadId: String) {
        if (currentThreadId == threadId) return
        currentThreadId = threadId

        viewModelScope.launch {
            val localThread = threadRepository.getThread(threadId)
            if (localThread != null) {
                _thread.value = localThread
            } else {
                threadRepository.syncThreads()
                _thread.value = threadRepository.getThread(threadId)
            }
        }

        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            messageRepository.observeMessages(threadId).collect { messages ->
                _messages.value = messages
            }
        }
    }

    fun updateComposerText(text: String) {
        _composerText.value = text
    }

    fun sendMessage() {
        val threadId = currentThreadId ?: return
        val text = _composerText.value
        if (text.isBlank()) return

        viewModelScope.launch {
            _isLoading.value = true
            
            messageRepository.addOutgoingMessage(threadId, text)
            _composerText.value = ""
            
            val result = sendMessageUseCase(SendMessageRequest(threadId, text))
            
            result.fold(
                onSuccess = { },
                onFailure = { _isLoading.value = false }
            )
        }
    }

    fun stopGeneration() {
        val threadId = currentThreadId ?: return
        viewModelScope.launch {
            _isLoading.value = false
            stopTurnUseCase(StopTurnRequest(threadId = threadId))
        }
    }
}
