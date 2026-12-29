package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AssistantMode(val displayName: String, val subtitle: String) {
    CHAT("AI Chat", "Ask anything"),
    CODING("Coding", "Write code"),
    PDF("PDF Reader", "Read files"),
    VOICE("Voice Chat", "Talk & chat"),
    TOOLS("More Tools", "Explore more");

    companion object {
        fun fromRaw(raw: String): AssistantMode =
            entries.firstOrNull { it.name == raw } ?: CHAT
    }
}

enum class AppScreen {
    HOME,
    CHAT,
    HISTORY,
    IMAGE_GEN,
    VOICE_CHAT,
    PDF_READER,
    CODING,
    VOICE_GEN,
    TOOLS,
    SETTINGS,
    ADMIN
}

object AdminAccess {
    const val ADMIN_EMAIL = "sandip13432111@gmail.com"

    fun isAdmin(email: String?): Boolean =
        email?.trim()?.equals(ADMIN_EMAIL, ignoreCase = true) == true
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val lastSeenAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppConfig(
    val announcement: String = "",
    val announcementEnabled: Boolean = false,
    val voiceStudioEnabled: Boolean = true,
    val imageGenEnabled: Boolean = true,
    val maintenanceMode: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val mode: String = AssistantMode.CHAT.name,
    val lastMessage: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val text: String = "",
    val attachmentName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ImagePromptRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val prompt: String = "",
    val stylePreset: String = "Cyber Neon",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class AiModelOption(
    val id: String,
    val displayName: String,
    val tagline: String,
    val backendModel: String,
    val useMinimalThinking: Boolean = false
)

object AiModels {
    const val DEFAULT_ID = "google_ai"

    val options: List<AiModelOption> = listOf(
        AiModelOption(
            id = DEFAULT_ID,
            displayName = "Google AI",
            tagline = "Built-in Google engine (no key needed)",
            backendModel = "gemini-4-hydrogen",
            useMinimalThinking = false
        )
    )

    fun resolve(id: String): AiModelOption =
        options.firstOrNull { it.id == id } ?: options.first()
}

data class SettingsData(
    val selectedModelId: String = AiModels.DEFAULT_ID,
    val language: String = "English",
    val darkMode: Boolean = true,
    val autoSaveChats: Boolean = true,
    val showNotifications: Boolean = true,
    val elevenLabsApiKey: String = ""
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val bitmap: android.graphics.Bitmap, val prompt: String) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}
