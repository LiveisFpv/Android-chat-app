package com.example.chatapp.ui.chat

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.usecase.LoadMessagesUseCase
import com.example.chatapp.domain.usecase.SendMessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import java.util.UUID

data class ChatUiState(
    val isLoading: Boolean = false,
    val messages: List<Message> = emptyList(),
    val attachments: List<Uri> = emptyList(),
    val error: String? = null
)

class ChatViewModel (
    private val loadMessages : LoadMessagesUseCase,
    private val sendMessage : SendMessageUseCase)
    : ViewModel(){
    private val supportedFileTypes = arrayOf("image/*", "application/pdf", "text/*")

    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state.asStateFlow()

    // Picker
    private val _events = Channel<ChatUiEvent>(Channel.BUFFERED)
    val events: Flow<ChatUiEvent> = _events.receiveAsFlow()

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

    fun onAttachClicked(){
        viewModelScope.launch {
            _events.send(ChatUiEvent.OpenFilePicker(supportedFileTypes, allowMultiple = true))
        }
    }

    fun onFilesPicked(uris: List<Uri>){
        if (uris.isEmpty())return
        _state.update { it.copy(attachments = it.attachments + uris) }
    }

    fun onSendClicked(text: String) {
        if (text.isBlank() && _state.value.attachments.isEmpty()) return
        viewModelScope.launch {
            when (sendMessage(text)) {
                is Result.Success -> {
                    val finalText = if (_state.value.attachments.isNotEmpty()) {
                        "$text\n(attachments: ${_state.value.attachments.size})"
                    } else text

                    val newMsg =
                        Message(
                            id = UUID.randomUUID().toString(),
                            text = finalText,
                            senderId = "2",
                            timestamp = System.currentTimeMillis(),
                            attachments = _state.value.attachments
                        )
                    val resMsg = Message(
                        id = UUID.randomUUID().toString(),
                        text = "Message sent: $finalText",
                        senderId = "1",
                        timestamp = System.currentTimeMillis(),
                        attachments = _state.value.attachments
                    )
                    _state.update {
                        it.copy(
                            messages = it.messages + newMsg + resMsg, attachments = emptyList()
                        )
                    }
                }
                is Result.Error -> _state.update { it.copy(error = "Failed to send message") }
                else -> {}
            }
        }
    }
    fun removeAttachment(uri: Uri) {
        _state.update { it.copy(attachments = it.attachments.filterNot { u -> u == uri }) }
    }
    }
