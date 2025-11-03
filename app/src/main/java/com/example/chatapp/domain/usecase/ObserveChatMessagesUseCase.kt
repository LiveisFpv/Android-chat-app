package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class ObserveChatMessagesUseCase(private val repository: ChatRepository) {
    operator fun invoke(chatId: String) = repository.observeMessages(chatId)
}
