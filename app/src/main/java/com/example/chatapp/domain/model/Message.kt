package com.example.chatapp.domain.model

import android.net.Uri

enum class MessageAuthor {
    USER,
    ASSISTANT,
    SYSTEM
}

data class Message(
    val id: String,
    val chatId: String,
    val author: MessageAuthor,
    val text: String,
    val timestamp: Long,
    val attachments: List<Uri> = emptyList()
)
