package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale

enum class AssistantLanguage(
    val code: String,
    val nativeLabel: String,
    val englishName: String,
    val bcp47Tag: String
) {
    ENGLISH("en", "English", "English", "en-US"),
    TELUGU("te", "తెలుగు", "Telugu", "te-IN"),
    HINDI("hi", "हिन्दी", "Hindi", "hi-IN");

    val locale: Locale
        get() = Locale.forLanguageTag(bcp47Tag)

    companion object {
        fun fromCode(code: String?): AssistantLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH

        /**
         * Detects Telugu or Hindi script in user text so Jarvis can respond and speak
         * in the user's active language automatically.
         */
        fun detectFromText(text: String, fallback: AssistantLanguage): AssistantLanguage {
            var teluguChars = 0
            var devanagariChars = 0
            for (ch in text) {
                val cp = ch.code
                if (cp in 0x0C00..0x0C7F) teluguChars++
                else if (cp in 0x0900..0x097F) devanagariChars++
            }
            return when {
                teluguChars >= 2 -> TELUGU
                devanagariChars >= 2 -> HINDI
                else -> fallback
            }
        }
    }
}

enum class AssistantStatus {
    READY,
    LISTENING,
    THINKING,
    SPEAKING
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "New Session",
    val preview: String = "",
    val languageCode: String = AssistantLanguage.ENGLISH.code,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val conversationId: String = "",
    val role: String = ROLE_USER,
    val text: String = "",
    val languageCode: String = AssistantLanguage.ENGLISH.code,
    val sourceKind: String = SOURCE_USER,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        const val ROLE_USER = "user"
        const val ROLE_MODEL = "model"
        const val ROLE_SYSTEM = "system"

        const val SOURCE_USER = "user_input"
        const val SOURCE_AI = "ai_generated"
        const val SOURCE_ACTION = "action_result"
    }
}

@Keep
@IgnoreExtraProperties
data class ReminderItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val triggerAtMillis: Long = 0L,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AssistantSettings(
    val language: AssistantLanguage = AssistantLanguage.ENGLISH,
    val selectedVoiceName: String = "",
    val speechSpeed: Float = 1.0f,
    val speechVolume: Float = 0.9f,
    val autoSpeakReplies: Boolean = true,
    val muted: Boolean = false,
    val cloudSyncEnabled: Boolean = true,
    val highContrastGlow: Boolean = true
)

sealed interface PendingDeviceAction {
    val label: String
    val description: String

    data class LaunchIntentAction(
        override val label: String,
        override val description: String,
        val actionType: DeviceTarget
    ) : PendingDeviceAction

    data class CreateReminderAction(
        override val label: String,
        override val description: String,
        val reminderTitle: String,
        val delayMinutes: Int
    ) : PendingDeviceAction
}

enum class DeviceTarget(val displayName: String) {
    CALCULATOR("Calculator"),
    SETTINGS("Device Settings"),
    WIFI_SETTINGS("Wi-Fi Settings"),
    BLUETOOTH_SETTINGS("Bluetooth Settings"),
    DISPLAY_SETTINGS("Display Settings"),
    SOUND_SETTINGS("Sound Settings"),
    CALENDAR("Calendar"),
    CAMERA("Camera"),
    BROWSER("Web Browser"),
    MAPS("Maps"),
    DIALER("Phone Dialer"),
    MESSAGES("Messages"),
    EMAIL("Email"),
    MUSIC("Music Player")
}

data class VoiceOption(
    val name: String,
    val displayLabel: String,
    val languageTag: String
)
