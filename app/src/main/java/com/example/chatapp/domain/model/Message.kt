package com.example.chatapp.domain.model

import android.net.Uri

data class Message(
    val id: String,
    val text: String,
    val senderId: String,
    val timestamp: Long,
    val attachments: List<Uri> = emptyList()
)
