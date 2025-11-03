package com.example.chatapp.data.repo

import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.ChatSession
import com.example.chatapp.domain.model.Message
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

interface ChatRepository {
    val activeChat: StateFlow<ChatSession?>
    fun observeChats(): Flow<List<ChatSession>>
    fun observeMessages(chatId: String): Flow<List<Message>>
    suspend fun createNewChat(initialTitle: String? = null): Result<ChatSession>
    suspend fun selectChat(chatId: String): Result<Unit>
    suspend fun sendMessage(chatId: String, text: String): Result<Unit>
    suspend fun renameChat(chatId: String, newTitle: String): Result<Unit>
    suspend fun deleteChat(chatId: String): Result<Unit>
}
