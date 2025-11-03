package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class RenameChatUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(chatId: String, newTitle: String) = repository.renameChat(chatId, newTitle)
}
