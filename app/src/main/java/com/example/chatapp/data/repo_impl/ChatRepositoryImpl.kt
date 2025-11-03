package com.example.chatapp.data.repo_impl

import android.content.Context
import com.example.chatapp.core.util.Result
import com.example.chatapp.data.local.ChatStorage
import com.example.chatapp.data.repo.ChatRepository
import com.example.chatapp.domain.model.ChatSession
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.model.MessageAuthor
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

private const val DEFAULT_SESSION_TITLE = "Новый чат"

class ChatRepositoryImpl(
    context: Context,
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val ollamaBaseUrl: String = "http://10.0.2.2:11434",
    private val modelName: String = "gemma3:1b"
) : ChatRepository {

    private val storage = ChatStorage(context)

    private val chatsFlow = MutableStateFlow<List<ChatSession>>(emptyList())
    private val messagesByChat = mutableMapOf<String, MutableStateFlow<List<Message>>>()
    private val _activeChat = MutableStateFlow<ChatSession?>(null)

    override val activeChat: StateFlow<ChatSession?> = _activeChat.asStateFlow()

    init {
        loadFromStorage()
    }

    private fun loadFromStorage() {
        val saved = runCatching { storage.load() }.getOrNull() ?: return
        chatsFlow.value = saved.chats
        saved.chats.forEach { chat ->
            messagesByChat[chat.id] = MutableStateFlow(saved.messages[chat.id].orEmpty())
        }
        val active = saved.activeChatId?.let { id -> saved.chats.firstOrNull { it.id == id } }
            ?: saved.chats.firstOrNull()
        _activeChat.value = active
    }

    override fun observeChats(): Flow<List<ChatSession>> = chatsFlow

    override fun observeMessages(chatId: String): Flow<List<Message>> =
        messagesByChat.getOrPut(chatId) { MutableStateFlow(emptyList()) }.asStateFlow()

    override suspend fun createNewChat(initialTitle: String?): Result<ChatSession> = withContext(ioDispatcher) {
        val timestamp = System.currentTimeMillis()
        val session = ChatSession(
            id = UUID.randomUUID().toString(),
            title = initialTitle?.takeIf { it.isNotBlank() } ?: DEFAULT_SESSION_TITLE,
            createdAt = timestamp,
            updatedAt = timestamp,
            messageCount = 0
        )

        messagesByChat[session.id] = MutableStateFlow(emptyList())
        chatsFlow.update { listOf(session) + it }
        _activeChat.value = session
        persistState()

        Result.Success(session)
    }

    override suspend fun selectChat(chatId: String): Result<Unit> = withContext(ioDispatcher) {
        val session = chatsFlow.value.firstOrNull { it.id == chatId }
        return@withContext if (session != null) {
            _activeChat.value = session
            persistState()
            Result.Success(Unit)
        } else {
            Result.Error(IllegalArgumentException("Chat $chatId not found"))
        }
    }

    override suspend fun sendMessage(chatId: String, text: String): Result<Unit> = withContext(ioDispatcher) {
        if (text.isBlank()) return@withContext Result.Error(IllegalArgumentException("Сообщение пустое"))

        val messagesFlow = messagesByChat[chatId] ?: return@withContext Result.Error(IllegalStateException("Chat not found"))

        val timestamp = System.currentTimeMillis()
        val userMessage = Message(
            id = UUID.randomUUID().toString(),
            chatId = chatId,
            author = MessageAuthor.USER,
            text = text,
            timestamp = timestamp
        )

        messagesFlow.update { it + userMessage }
        touchChat(chatId) { session ->
            session.copy(
                updatedAt = timestamp,
                messageCount = session.messageCount + 1,
                title = if (session.messageCount == 0 && text.isNotBlank()) text.take(42) else session.title
            )
        }

        when (val response = requestOllama(messagesFlow.value)) {
            is Result.Success -> {
                val assistantMsg = Message(
                    id = UUID.randomUUID().toString(),
                    chatId = chatId,
                    author = MessageAuthor.ASSISTANT,
                    text = response.value,
                    timestamp = System.currentTimeMillis()
                )
                messagesFlow.update { it + assistantMsg }
                touchChat(chatId) { session ->
                    session.copy(
                        updatedAt = assistantMsg.timestamp,
                        messageCount = session.messageCount + 1
                    )
                }
                persistState()
                Result.Success(Unit)
            }
            is Result.Error -> {
                messagesFlow.update { current -> current.filterNot { it.id == userMessage.id } }
                touchChat(chatId) { session ->
                    session.copy(messageCount = (session.messageCount - 1).coerceAtLeast(0))
                }
                response
            }
            else -> Result.Error(IllegalStateException("Unexpected response"))
        }
    }

    override suspend fun renameChat(chatId: String, newTitle: String): Result<Unit> = withContext(ioDispatcher) {
        if (newTitle.isBlank()) return@withContext Result.Error(IllegalArgumentException("Название пустое"))
        val updated = touchChat(chatId) { it.copy(title = newTitle) }
        return@withContext if (updated) {
            persistState()
            Result.Success(Unit)
        } else {
            Result.Error(IllegalArgumentException("Chat not found"))
        }
    }

    override suspend fun deleteChat(chatId: String): Result<Unit> = withContext(ioDispatcher) {
        val existed = chatsFlow.value.any { it.id == chatId }
        if (!existed) return@withContext Result.Error(IllegalArgumentException("Chat not found"))

        chatsFlow.update { sessions -> sessions.filterNot { it.id == chatId } }
        messagesByChat.remove(chatId)

        if (_activeChat.value?.id == chatId) {
            _activeChat.value = chatsFlow.value.firstOrNull()
        }
        persistState()

        Result.Success(Unit)
    }

    private fun requestOllama(history: List<Message>): Result<String> {
        val payload = JSONObject().apply {
            put("model", modelName)
            put("stream", false)
            put(
                "messages",
                JSONArray().apply {
                    history.forEach { message ->
                        put(
                            JSONObject().apply {
                                put("role", message.author.toOllamaRole())
                                put("content", message.text)
                            }
                        )
                    }
                }
            )
        }

        val request = Request.Builder()
            .url("${ollamaBaseUrl.trimEnd('/')}/api/chat")
            .post(payload.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .build()

        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@use Result.Error(IOException("Ollama error ${response.code}: ${response.message}"))
                }
                val body = response.body?.string().orEmpty()
                if (body.isBlank()) {
                    return@use Result.Error(IOException("Empty response from Ollama"))
                }
                val json = JSONObject(body)
                val message = json.optJSONObject("message")
                val content = message?.optString("content").orEmpty()
                if (content.isBlank()) {
                    return@use Result.Error(IOException("Ответ модели пустой"))
                }
                Result.Success(content.trim())
            }
        } catch (io: IOException) {
            Result.Error(io)
        }
    }

    private fun touchChat(chatId: String, transform: (ChatSession) -> ChatSession): Boolean {
        var updatedChat: ChatSession? = null
        chatsFlow.update { current ->
            current.map { session ->
                if (session.id == chatId) {
                    transform(session).also { updatedChat = it }
                } else {
                    session
                }
            }.sortedByDescending { it.updatedAt }
        }
        updatedChat?.let {
            if (_activeChat.value?.id == chatId) {
                _activeChat.value = it
            }
        }
        return updatedChat != null
    }

    private fun persistState() {
        val chatsSnapshot = chatsFlow.value
        val messagesSnapshot = messagesByChat.mapValues { it.value.value }
        runCatching {
            storage.save(
                chats = chatsSnapshot,
                messages = messagesSnapshot,
                activeChatId = _activeChat.value?.id
            )
        }
    }

    private fun MessageAuthor.toOllamaRole(): String = when (this) {
        MessageAuthor.USER -> "user"
        MessageAuthor.ASSISTANT -> "assistant"
        MessageAuthor.SYSTEM -> "system"
    }
}
