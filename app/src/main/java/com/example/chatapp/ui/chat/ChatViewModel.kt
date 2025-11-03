package com.example.chatapp.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.ChatSession
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.model.UserAccount
import com.example.chatapp.domain.usecase.CreateChatUseCase
import com.example.chatapp.domain.usecase.DeleteChatUseCase
import com.example.chatapp.domain.usecase.ObserveActiveChatUseCase
import com.example.chatapp.domain.usecase.ObserveChatMessagesUseCase
import com.example.chatapp.domain.usecase.ObserveChatSessionsUseCase
import com.example.chatapp.domain.usecase.ObserveUserUseCase
import com.example.chatapp.domain.usecase.RenameChatUseCase
import com.example.chatapp.domain.usecase.SelectChatUseCase
import com.example.chatapp.domain.usecase.SendMessageUseCase
import com.example.chatapp.domain.usecase.SignOutUseCase
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

data class ChatScreenState(
    val user: UserAccount? = null,
    val chats: List<ChatSession> = emptyList(),
    val activeChat: ChatSession? = null,
    val messages: List<Message> = emptyList(),
    val isSending: Boolean = false,
    val isInitialLoading: Boolean = true,
    val error: String? = null
)

class ChatViewModel(
    private val observeChats: ObserveChatSessionsUseCase,
    private val observeActiveChat: ObserveActiveChatUseCase,
    private val observeChatMessages: ObserveChatMessagesUseCase,
    private val createChat: CreateChatUseCase,
    private val selectChat: SelectChatUseCase,
    private val sendMessage: SendMessageUseCase,
    private val renameChat: RenameChatUseCase,
    private val deleteChat: DeleteChatUseCase,
    private val observeUser: ObserveUserUseCase,
    private val signOut: SignOutUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(ChatScreenState())
    val state: StateFlow<ChatScreenState> = _state.asStateFlow()

    private val _events = Channel<ChatUiEvent>(Channel.BUFFERED)
    val events: Flow<ChatUiEvent> = _events.receiveAsFlow()

    private var messagesJob: Job? = null
    private var loginPromptShown = false

    init {
        observeUserInternal()
        observeChatsInternal()
        observeActiveChatInternal()
    }

    fun onCreateChatRequested() {
        viewModelScope.launch {
            when (val result = createChat()) {
                is Result.Success -> {
                    selectChat(result.value.id)
                }
                is Result.Error -> {
                    _events.send(ChatUiEvent.ShowError(result.throwable.message ?: "Не удалось создать чат"))
                }
                else -> Unit
            }
        }
    }

    fun onChatSelected(chatId: String) {
        viewModelScope.launch {
            when (val result = selectChat(chatId)) {
                is Result.Error -> _events.send(ChatUiEvent.ShowError(result.throwable.message ?: "Чат не найден"))
                else -> Unit
            }
        }
    }

    fun onSendMessage(text: String) {
        val trimmed = text.trim()
        val chat = _state.value.activeChat ?: return
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _state.update { it.copy(isSending = true, error = null) }
            when (val result = sendMessage(chat.id, trimmed)) {
                is Result.Success -> {
                    _state.update { it.copy(isSending = false) }
                    _events.send(ChatUiEvent.ScrollToBottom)
                }
                is Result.Error -> {
                    _state.update { it.copy(isSending = false, error = result.throwable.message) }
                    _events.send(ChatUiEvent.ShowError(result.throwable.message ?: "Не удалось отправить сообщение"))
                }
                else -> Unit
            }
        }
    }

    fun onRenameChat(chatId: String, newTitle: String) {
        viewModelScope.launch {
            when (val result = renameChat(chatId, newTitle)) {
                is Result.Error -> _events.send(ChatUiEvent.ShowError(result.throwable.message ?: "Не удалось переименовать чат"))
                else -> Unit
            }
        }
    }

    fun onDeleteChat(chatId: String) {
        viewModelScope.launch {
            when (val result = deleteChat(chatId)) {
                is Result.Error -> _events.send(ChatUiEvent.ShowError(result.throwable.message ?: "Не удалось удалить чат"))
                else -> Unit
            }
        }
    }

    fun onSignOut() {
        viewModelScope.launch {
            signOut()
        }
    }

    private fun observeUserInternal() {
        viewModelScope.launch {
            observeUser().collectLatest { account ->
                _state.update { it.copy(user = account) }
                if (account == null) {
                    if (!loginPromptShown) {
                        loginPromptShown = true
                        _events.send(ChatUiEvent.NavigateToLogin(reason = "Войдите, чтобы продолжить"))
                    }
                } else {
                    loginPromptShown = false
                }
            }
        }
    }

    private fun observeChatsInternal() {
        viewModelScope.launch {
            observeChats().collectLatest { sessions ->
                _state.update { it.copy(chats = sessions, isInitialLoading = false) }
                if (sessions.isEmpty()) {
                    onCreateChatRequested()
                }
            }
        }
    }

    private fun observeActiveChatInternal() {
        viewModelScope.launch {
            observeActiveChat().collectLatest { session ->
                _state.update { it.copy(activeChat = session, messages = emptyList()) }
                session?.let { attachMessagesObserver(it.id) } ?: run {
                    messagesJob?.cancel()
                    _state.update { it.copy(messages = emptyList()) }
                }
            }
        }
    }

    private fun attachMessagesObserver(chatId: String) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            observeChatMessages(chatId).collectLatest { messages ->
                _state.update { it.copy(messages = messages) }
            }
        }
    }
}
