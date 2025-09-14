package com.example.chatapp.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.usecase.LoadMessagesUseCase
import com.example.chatapp.domain.usecase.SendMessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatUiState(
    val isLoading: Boolean = false,
    val messages: List<Message> = emptyList(),
    val error: String? = null
)

class ChatViewModel (
    private val loadMessages : LoadMessagesUseCase,
    private val sendMessage : SendMessageUseCase)
    : ViewModel(){
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state
    fun init() {
        viewModelScope.launch{
            loadMessages().collect { res ->
                when (res) {
                    is Result.Loading -> _state.update { it.copy(isLoading = true, error = null) }
                    is Result.Success -> _state.update { it.copy(isLoading = false, messages = res.value, error = null) }
                    is Result.Error   -> _state.update { it.copy(isLoading = false, error = res.throwable.message) }
                }
            }
        }
    }
    fun onSendClicked(text: String) {
        if (text.isBlank()) return
        viewModelScope.launch {
            when (sendMessage(text)) {
                is Result.Success -> {
                    _state.update {
                        it.copy(
                            messages = it.messages + Message(
                                id = System.nanoTime().toString(),
                                text = text,
                                senderId = "2",
                                timestamp = System.currentTimeMillis()
                            )
                        )
                    }
                }
                is Result.Error -> _state.update { it.copy(error = "Failed to send message") }
                else -> {}
            }
        }
    }
    }
