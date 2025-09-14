package com.example.chatapp.data.repo

import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ChatRepository {
    fun loadMessages(): Flow<com.example.chatapp.core.util.Result<List<Message>>>
    suspend fun sendMessage(text: String) : Result<Unit>
}