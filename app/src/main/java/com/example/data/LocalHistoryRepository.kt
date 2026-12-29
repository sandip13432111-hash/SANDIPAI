package com.example.data

import android.content.Context
import android.util.Log
import com.google.firebase.Timestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.Date
import java.util.UUID

private const val TAG = "LocalHistoryRepository"
private const val HISTORY_FILE_NAME = "sandip_ai_history.json"

private data class LocalHistorySnapshot(
    val conversations: List<Conversation> = emptyList(),
    val messagesByConversation: Map<String, List<ChatMessage>> = emptyMap(),
    val imagePrompts: List<ImagePromptRecord> = emptyList()
)

class LocalHistoryRepository(context: Context) {

    private val storageFile = File(context.applicationContext.filesDir, HISTORY_FILE_NAME)
    private val mutex = Mutex()
    private val state = MutableStateFlow(loadFromDisk())

    fun observeConversations(): Flow<List<Conversation>> =
        state.asStateFlow().map { snapshot ->
            snapshot.conversations.sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeMessages(conversationId: String): Flow<List<ChatMessage>> =
        state.asStateFlow().map { snapshot ->
            snapshot.messagesByConversation[conversationId].orEmpty()
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }

    fun observeImagePrompts(): Flow<List<ImagePromptRecord>> =
        state.asStateFlow().map { snapshot ->
            snapshot.imagePrompts.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }

    suspend fun createConversation(
        title: String,
        mode: AssistantMode,
        firstMessage: String
    ): Result<String> = mutex.withLock {
        runCatching {
            val id = UUID.randomUUID().toString()
            val now = Timestamp(Date())
            val conversation = Conversation(
                id = id,
                userId = "local",
                title = title.trim().ifBlank { mode.displayName }.take(120),
                mode = mode.name,
                lastMessage = firstMessage.trim().take(500),
                messageCount = 0L,
                createdAt = now,
                updatedAt = now
            )
            val current = state.value
            val updated = current.copy(
                conversations = listOf(conversation) + current.conversations
            )
            persist(updated)
            id
        }
    }

    suspend fun addMessage(
        conversationId: String,
        role: String,
        text: String,
        attachmentName: String? = null,
        newCount: Long
    ): Result<String> = mutex.withLock {
        runCatching {
            val id = UUID.randomUUID().toString()
            val now = Timestamp(Date())
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeText = text.trim().ifBlank { " " }.take(32000)
            val message = ChatMessage(
                id = id,
                userId = "local",
                role = safeRole,
                text = safeText,
                attachmentName = attachmentName?.trim()?.takeIf { it.isNotEmpty() }?.take(200),
                createdAt = now
            )
            val current = state.value
            val existingMsgs = current.messagesByConversation[conversationId].orEmpty()
            val updatedMap = current.messagesByConversation.toMutableMap().apply {
                put(conversationId, existingMsgs + message)
            }
            val updatedConvs = current.conversations.map { conv ->
                if (conv.id == conversationId) {
                    conv.copy(
                        lastMessage = safeText.take(500),
                        messageCount = newCount.coerceAtLeast((existingMsgs.size + 1).toLong()),
                        updatedAt = now
                    )
                } else conv
            }
            persist(current.copy(conversations = updatedConvs, messagesByConversation = updatedMap))
            id
        }
    }

    suspend fun deleteConversation(conversationId: String): Result<Unit> = mutex.withLock {
        runCatching {
            val current = state.value
            val updatedConvs = current.conversations.filterNot { it.id == conversationId }
            val updatedMap = current.messagesByConversation.toMutableMap().apply {
                remove(conversationId)
            }
            persist(current.copy(conversations = updatedConvs, messagesByConversation = updatedMap))
        }
    }

    suspend fun saveImagePrompt(prompt: String, stylePreset: String): Result<String> = mutex.withLock {
        runCatching {
            val id = UUID.randomUUID().toString()
            val record = ImagePromptRecord(
                id = id,
                userId = "local",
                prompt = prompt.trim().take(1000),
                stylePreset = stylePreset.trim().ifBlank { "Cyber Neon" }.take(60),
                createdAt = Timestamp(Date())
            )
            val current = state.value
            persist(current.copy(imagePrompts = listOf(record) + current.imagePrompts))
            id
        }
    }

    suspend fun clearAllData(): Result<Unit> = mutex.withLock {
        runCatching {
            val empty = LocalHistorySnapshot()
            state.value = empty
            withContext(Dispatchers.IO) {
                if (storageFile.exists()) storageFile.delete()
            }
        }
    }

    private suspend fun persist(snapshot: LocalHistorySnapshot) {
        state.value = snapshot
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject()

                val convArray = JSONArray()
                snapshot.conversations.forEach { conv ->
                    convArray.put(
                        JSONObject().apply {
                            put("id", conv.id)
                            put("title", conv.title)
                            put("mode", conv.mode)
                            put("lastMessage", conv.lastMessage)
                            put("messageCount", conv.messageCount)
                            put("createdAtMs", conv.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                            put("updatedAtMs", conv.updatedAt?.toDate()?.time ?: System.currentTimeMillis())
                        }
                    )
                }
                root.put("conversations", convArray)

                val msgsObj = JSONObject()
                snapshot.messagesByConversation.forEach { (convId, msgs) ->
                    val arr = JSONArray()
                    msgs.forEach { msg ->
                        arr.put(
                            JSONObject().apply {
                                put("id", msg.id)
                                put("role", msg.role)
                                put("text", msg.text)
                                if (!msg.attachmentName.isNullOrBlank()) {
                                    put("attachmentName", msg.attachmentName)
                                }
                                put("createdAtMs", msg.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                            }
                        )
                    }
                    msgsObj.put(convId, arr)
                }
                root.put("messages", msgsObj)

                val promptsArray = JSONArray()
                snapshot.imagePrompts.forEach { p ->
                    promptsArray.put(
                        JSONObject().apply {
                            put("id", p.id)
                            put("prompt", p.prompt)
                            put("stylePreset", p.stylePreset)
                            put("createdAtMs", p.createdAt?.toDate()?.time ?: System.currentTimeMillis())
                        }
                    )
                }
                root.put("imagePrompts", promptsArray)

                storageFile.writeText(root.toString())
            } catch (e: Exception) {
                Log.e(TAG, "Failed to persist local history", e)
            }
        }
    }

    private fun loadFromDisk(): LocalHistorySnapshot {
        if (!storageFile.exists()) return LocalHistorySnapshot()
        return try {
            val root = JSONObject(storageFile.readText())
            val conversations = mutableListOf<Conversation>()
            val convArray = root.optJSONArray("conversations") ?: JSONArray()
            for (i in 0 until convArray.length()) {
                val obj = convArray.getJSONObject(i)
                conversations.add(
                    Conversation(
                        id = obj.optString("id"),
                        userId = "local",
                        title = obj.optString("title"),
                        mode = obj.optString("mode", AssistantMode.CHAT.name),
                        lastMessage = obj.optString("lastMessage"),
                        messageCount = obj.optLong("messageCount", 0L),
                        createdAt = Timestamp(Date(obj.optLong("createdAtMs", System.currentTimeMillis()))),
                        updatedAt = Timestamp(Date(obj.optLong("updatedAtMs", System.currentTimeMillis())))
                    )
                )
            }

            val messagesMap = mutableMapOf<String, List<ChatMessage>>()
            val msgsObj = root.optJSONObject("messages") ?: JSONObject()
            val keys = msgsObj.keys()
            while (keys.hasNext()) {
                val convId = keys.next()
                val arr = msgsObj.optJSONArray(convId) ?: JSONArray()
                val list = mutableListOf<ChatMessage>()
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val attachment = obj.optString("attachmentName", "").ifBlank { null }
                    list.add(
                        ChatMessage(
                            id = obj.optString("id"),
                            userId = "local",
                            role = obj.optString("role", "user"),
                            text = obj.optString("text"),
                            attachmentName = attachment,
                            createdAt = Timestamp(Date(obj.optLong("createdAtMs", System.currentTimeMillis())))
                        )
                    )
                }
                messagesMap[convId] = list
            }

            val prompts = mutableListOf<ImagePromptRecord>()
            val promptsArray = root.optJSONArray("imagePrompts") ?: JSONArray()
            for (i in 0 until promptsArray.length()) {
                val obj = promptsArray.getJSONObject(i)
                prompts.add(
                    ImagePromptRecord(
                        id = obj.optString("id"),
                        userId = "local",
                        prompt = obj.optString("prompt"),
                        stylePreset = obj.optString("stylePreset", "Cyber Neon"),
                        createdAt = Timestamp(Date(obj.optLong("createdAtMs", System.currentTimeMillis())))
                    )
                )
            }

            LocalHistorySnapshot(conversations, messagesMap, prompts)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load local history", e)
            LocalHistorySnapshot()
        }
    }
}
