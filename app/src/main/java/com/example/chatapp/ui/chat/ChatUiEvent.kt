package com.example.chatapp.ui.chat

sealed interface ChatUiEvent {
    data class ShowError(val message: String) : ChatUiEvent
    data class NavigateToLogin(val reason: String? = null) : ChatUiEvent
    data object ScrollToBottom : ChatUiEvent
}
