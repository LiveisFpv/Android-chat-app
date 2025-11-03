package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class CreateChatUseCase(private val repository: ChatRepository) {
    suspend operator fun invoke(initialTitle: String? = null) = repository.createNewChat(initialTitle)
}
