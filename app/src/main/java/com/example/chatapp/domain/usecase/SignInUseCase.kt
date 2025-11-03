package com.example.chatapp.domain.usecase

import com.example.chatapp.data.repo.UserRepository

class SignInUseCase(private val repository: UserRepository) {
    suspend operator fun invoke(email: String, password: String) = repository.signIn(email, password)
}

