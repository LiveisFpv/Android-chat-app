package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.UserRepository

class SignOutUseCase(private val repository: UserRepository) {
    suspend operator fun invoke() = repository.signOut()
}
