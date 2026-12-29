package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sandipDataStore by preferencesDataStore(name = "sandip_ai_settings")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val MODEL_ID = stringPreferencesKey("selected_model_id")
        val LANGUAGE = stringPreferencesKey("language")
        val DARK_MODE = booleanPreferencesKey("dark_mode")
        val AUTO_SAVE_CHATS = booleanPreferencesKey("auto_save_chats")
        val SHOW_NOTIFICATIONS = booleanPreferencesKey("show_notifications")
        val ELEVENLABS_API_KEY = stringPreferencesKey("elevenlabs_api_key")
    }

    val settingsFlow: Flow<SettingsData> = context.applicationContext.sandipDataStore.data.map { prefs ->
        val storedModel = prefs[Keys.MODEL_ID] ?: AiModels.DEFAULT_ID
        val resolvedModel = AiModels.resolve(storedModel).id
        SettingsData(
            selectedModelId = resolvedModel,
            language = prefs[Keys.LANGUAGE] ?: "English",
            darkMode = prefs[Keys.DARK_MODE] ?: true,
            autoSaveChats = prefs[Keys.AUTO_SAVE_CHATS] ?: true,
            showNotifications = prefs[Keys.SHOW_NOTIFICATIONS] ?: true,
            elevenLabsApiKey = prefs[Keys.ELEVENLABS_API_KEY] ?: ""
        )
    }

    suspend fun setModelId(modelId: String) {
        context.applicationContext.sandipDataStore.edit { it[Keys.MODEL_ID] = modelId }
    }

    suspend fun setLanguage(language: String) {
        context.applicationContext.sandipDataStore.edit { it[Keys.LANGUAGE] = language }
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.applicationContext.sandipDataStore.edit { it[Keys.DARK_MODE] = enabled }
    }

    suspend fun setAutoSaveChats(enabled: Boolean) {
        context.applicationContext.sandipDataStore.edit { it[Keys.AUTO_SAVE_CHATS] = enabled }
    }

    suspend fun setShowNotifications(enabled: Boolean) {
        context.applicationContext.sandipDataStore.edit { it[Keys.SHOW_NOTIFICATIONS] = enabled }
    }

    suspend fun setElevenLabsApiKey(apiKey: String) {
        context.applicationContext.sandipDataStore.edit {
            val cleaned = apiKey.trim()
            if (cleaned.isEmpty()) it.remove(Keys.ELEVENLABS_API_KEY)
            else it[Keys.ELEVENLABS_API_KEY] = cleaned
        }
    }

    suspend fun resetDefaults() {
        context.applicationContext.sandipDataStore.edit { it.clear() }
    }
}
