package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class SendMessageUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(chatId: String, text: String) = repository.sendMessage(chatId, text)
}
