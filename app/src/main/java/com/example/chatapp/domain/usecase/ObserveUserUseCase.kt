package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.UserRepository

class ObserveUserUseCase(private val repository: UserRepository) {
    operator fun invoke() = repository.currentUser
}
