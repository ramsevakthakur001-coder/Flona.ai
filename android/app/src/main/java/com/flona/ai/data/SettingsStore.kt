package com.flona.ai.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.flonaDataStore: DataStore<Preferences> by preferencesDataStore(name = "flona_settings")

data class AppSettings(
    val model: String = "gemini-2.5-flash",
    val language: String = "hinglish",   // hinglish | hi | en
    val speechRate: Float = 1.0f,
    val voiceName: String = "",
    val wakeWord: Boolean = false,
    val speakReplies: Boolean = true,
    val theme: String = "neon"           // neon | light
)

class SettingsStore(private val context: Context) {
    companion object {
        val MODEL = stringPreferencesKey("model")
        val LANGUAGE = stringPreferencesKey("language")
        val SPEECH_RATE = floatPreferencesKey("speech_rate")
        val VOICE_NAME = stringPreferencesKey("voice_name")
        val WAKE_WORD = booleanPreferencesKey("wake_word")
        val SPEAK_REPLIES = booleanPreferencesKey("speak_replies")
        val THEME = stringPreferencesKey("theme")
    }

    val settings: Flow<AppSettings> = context.flonaDataStore.data.map { p ->
        AppSettings(
            model = p[MODEL] ?: "gemini-2.5-flash",
            language = p[LANGUAGE] ?: "hinglish",
            speechRate = p[SPEECH_RATE] ?: 1.0f,
            voiceName = p[VOICE_NAME] ?: "",
            wakeWord = p[WAKE_WORD] ?: false,
            speakReplies = p[SPEAK_REPLIES] ?: true,
            theme = p[THEME] ?: "neon"
        )
    }

    suspend fun <T> put(key: Preferences.Key<T>, value: T) {
        context.flonaDataStore.edit { it[key] = value }
    }

    suspend fun clearAll() {
        context.flonaDataStore.edit { it.clear() }
    }
}
