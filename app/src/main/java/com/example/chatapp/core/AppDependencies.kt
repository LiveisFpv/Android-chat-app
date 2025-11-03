package com.example.chatapp.core

import android.content.Context
import com.example.chatapp.BuildConfig
import com.example.chatapp.data.repo.ChatRepository
import com.example.chatapp.data.repo.UserRepository
import com.example.chatapp.data.repo_impl.ChatRepositoryImpl
import com.example.chatapp.data.repo_impl.UserRepositoryImpl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

object AppDependencies {
    @Volatile
    private var chatRepository: ChatRepository? = null

    @Volatile
    private var userRepository: UserRepository? = null

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(180, TimeUnit.SECONDS)
            .writeTimeout(180, TimeUnit.SECONDS)
            .callTimeout(0, TimeUnit.SECONDS) // disable overall timeout
            .build()
    }

    fun provideChatRepository(context: Context): ChatRepository {
        return chatRepository ?: synchronized(this) {
            chatRepository ?: ChatRepositoryImpl(
                context = context.applicationContext,
                client = httpClient,
                ollamaBaseUrl = BuildConfig.OLLAMA_BASE_URL
            ).also { chatRepository = it }
        }
    }

    fun provideUserRepository(context: Context): UserRepository {
        return userRepository ?: synchronized(this) {
            userRepository ?: UserRepositoryImpl(context).also { userRepository = it }
        }
    }
}
