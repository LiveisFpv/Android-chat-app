package com.example.chatapp.ui.chat

interface ChatUiEvent {
    data class OpenFilePicker(
        val mimeTypes: Array<String> = arrayOf("*/*"),
        val allowMultiple: Boolean = true
    ): ChatUiEvent
}