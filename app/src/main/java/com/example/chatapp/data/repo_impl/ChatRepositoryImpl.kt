package com.example.chatapp.data.repo_impl

import com.example.chatapp.data.repo.ChatRepository
import com.example.chatapp.domain.model.Message
import com.example.chatapp.core.util.Result
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import java.util.UUID

class ChatRepositoryImpl : ChatRepository {
    private val Memory = mutableListOf<Message>()

    override fun loadMessages(): Flow<Result<List<Message>>> = flow{
        emit(Result.Loading)
        delay(400)
        if(Memory.isEmpty()){
            Memory += Message(UUID.randomUUID().toString(),
                "Hello",
                "1",
                System.currentTimeMillis())
        }
        emit(Result.Success(Memory.toList()))
    }

    override suspend fun sendMessage(text: String): Result<Unit> = try{
        delay(200)
        Memory += Message(UUID.randomUUID().toString(),
            text,
            "2",
            System.currentTimeMillis())
        Result.Success(Unit)
    } catch (e: Throwable) {
        Result.Error(e)
    }
}