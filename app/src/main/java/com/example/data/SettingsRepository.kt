package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AssistantLanguage
import com.example.model.AssistantSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "jarvis_ai_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language_code")
        val VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val SPEECH_VOLUME = floatPreferencesKey("speech_volume")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak_replies")
        val MUTED = booleanPreferencesKey("tts_muted")
        val CLOUD_SYNC = booleanPreferencesKey("cloud_sync_enabled")
        val HIGH_CONTRAST_GLOW = booleanPreferencesKey("high_contrast_glow")
    }

    val settingsFlow: Flow<AssistantSettings> = context.jarvisDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            AssistantSettings(
                language = AssistantLanguage.fromCode(prefs[Keys.LANGUAGE]),
                selectedVoiceName = prefs[Keys.VOICE_NAME].orEmpty(),
                speechSpeed = (prefs[Keys.SPEECH_SPEED] ?: 1.0f).coerceIn(0.5f, 2.0f),
                speechVolume = (prefs[Keys.SPEECH_VOLUME] ?: 0.9f).coerceIn(0.0f, 1.0f),
                autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
                muted = prefs[Keys.MUTED] ?: false,
                cloudSyncEnabled = prefs[Keys.CLOUD_SYNC] ?: true,
                highContrastGlow = prefs[Keys.HIGH_CONTRAST_GLOW] ?: true
            )
        }

    suspend fun setLanguage(language: AssistantLanguage) {
        context.jarvisDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSelectedVoiceName(voiceName: String) {
        context.jarvisDataStore.edit { it[Keys.VOICE_NAME] = voiceName }
    }

    suspend fun setSpeechSpeed(speed: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_SPEED] = speed.coerceIn(0.5f, 2.0f) }
    }

    suspend fun setSpeechVolume(volume: Float) {
        context.jarvisDataStore.edit { it[Keys.SPEECH_VOLUME] = volume.coerceIn(0.0f, 1.0f) }
    }

    suspend fun setAutoSpeakReplies(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.AUTO_SPEAK] = enabled }
    }

    suspend fun setMuted(muted: Boolean) {
        context.jarvisDataStore.edit { it[Keys.MUTED] = muted }
    }

    suspend fun setCloudSyncEnabled(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.CLOUD_SYNC] = enabled }
    }

    suspend fun setHighContrastGlow(enabled: Boolean) {
        context.jarvisDataStore.edit { it[Keys.HIGH_CONTRAST_GLOW] = enabled }
    }
}
