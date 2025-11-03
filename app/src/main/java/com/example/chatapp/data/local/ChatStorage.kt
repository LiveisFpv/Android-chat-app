package com.example.chatapp.data.local

import android.content.Context
import android.net.Uri
import com.example.chatapp.domain.model.ChatSession
import com.example.chatapp.domain.model.Message
import com.example.chatapp.domain.model.MessageAuthor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PersistedChatState(
    val chats: List<ChatSession>,
    val messages: Map<String, List<Message>>,
    val activeChatId: String?
)

class ChatStorage(context: Context) {

    private val file = File(context.filesDir, "chat_state.json")

    fun load(): PersistedChatState? {
        if (!file.exists()) return null
        val raw = runCatching { file.readText() }.getOrNull().orEmpty()
        if (raw.isBlank()) return null

        val json = JSONObject(raw)
        val chats = parseChats(json.optJSONArray("chats") ?: JSONArray())
        val messages = parseMessages(json.optJSONObject("messages") ?: JSONObject())
        val activeChatId = json.optString("activeChatId", "").takeIf { it.isNotBlank() }
        return PersistedChatState(chats = chats, messages = messages, activeChatId = activeChatId)
    }

    fun save(
        chats: List<ChatSession>,
        messages: Map<String, List<Message>>,
        activeChatId: String?
    ) {
        val json = JSONObject().apply {
            put("activeChatId", activeChatId)
            put("chats", JSONArray().apply {
                chats.forEach { chat ->
                    put(
                        JSONObject().apply {
                            put("id", chat.id)
                            put("title", chat.title)
                            put("createdAt", chat.createdAt)
                            put("updatedAt", chat.updatedAt)
                            put("messageCount", chat.messageCount)
                        }
                    )
                }
            })
            put("messages", JSONObject().apply {
                messages.forEach { (chatId, list) ->
                    put(chatId, JSONArray().apply {
                        list.forEach { message ->
                            put(
                                JSONObject().apply {
                                    put("id", message.id)
                                    put("chatId", message.chatId)
                                    put("author", message.author.name)
                                    put("text", message.text)
                                    put("timestamp", message.timestamp)
                                    put("attachments", JSONArray().apply {
                                        message.attachments.forEach { uri ->
                                            put(uri.toString())
                                        }
                                    })
                                }
                            )
                        }
                    })
                }
            })
        }

        if (!file.exists()) {
            file.parentFile?.mkdirs()
            file.createNewFile()
        }
        file.writeText(json.toString())
    }

    private fun parseChats(array: JSONArray): List<ChatSession> {
        val chats = mutableListOf<ChatSession>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            chats += ChatSession(
                id = obj.optString("id"),
                title = obj.optString("title"),
                createdAt = obj.optLong("createdAt"),
                updatedAt = obj.optLong("updatedAt"),
                messageCount = obj.optInt("messageCount")
            )
        }
        return chats
    }

    private fun parseMessages(obj: JSONObject): Map<String, List<Message>> {
        val result = mutableMapOf<String, List<Message>>()
        val iterator = obj.keys()
        while (iterator.hasNext()) {
            val chatId = iterator.next()
            val array = obj.optJSONArray(chatId) ?: continue
            val list = mutableListOf<Message>()
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val attachments = mutableListOf<Uri>()
                val attachmentsJson = item.optJSONArray("attachments") ?: JSONArray()
                for (j in 0 until attachmentsJson.length()) {
                    val uriString = attachmentsJson.optString(j)
                    if (uriString.isNotBlank()) {
                        attachments += Uri.parse(uriString)
                    }
                }
                val authorName = item.optString("author", MessageAuthor.ASSISTANT.name)
                val author = runCatching { MessageAuthor.valueOf(authorName) }.getOrDefault(MessageAuthor.ASSISTANT)
                list += Message(
                    id = item.optString("id"),
                    chatId = item.optString("chatId"),
                    author = author,
                    text = item.optString("text"),
                    timestamp = item.optLong("timestamp"),
                    attachments = attachments
                )
            }
            result[chatId] = list
        }
        return result
    }
}
