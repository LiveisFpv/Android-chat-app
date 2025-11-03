package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class ObserveChatSessionsUseCase(private val repository: ChatRepository) {
    operator fun invoke() = repository.observeChats()
}
