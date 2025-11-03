package com.example.chatapp.data.repo

import com.example.chatapp.core.util.Result
import com.example.chatapp.domain.model.UserAccount
import kotlinx.coroutines.flow.Flow

interface UserRepository {
    val currentUser: Flow<UserAccount?>
    suspend fun signIn(email: String, password: String): Result<UserAccount>
    suspend fun signOut()
}

