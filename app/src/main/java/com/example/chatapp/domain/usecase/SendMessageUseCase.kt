package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.ChatRepository

class SendMessageUseCase(private val repo: ChatRepository) {
    suspend operator fun invoke(text: String) = repo.sendMessage(text)
}