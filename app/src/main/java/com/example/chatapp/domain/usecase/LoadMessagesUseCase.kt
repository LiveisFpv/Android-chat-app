package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class LoadMessagesUseCase (private val repo: ChatRepository) {
    operator fun invoke() = repo.loadMessages()
}