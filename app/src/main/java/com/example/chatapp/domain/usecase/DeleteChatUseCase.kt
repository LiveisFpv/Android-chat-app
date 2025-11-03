package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class DeleteChatUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(chatId: String) = repository.deleteChat(chatId)
}
