package com.example

import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.model.AssistantLanguage
import com.example.model.AssistantStatus
import com.example.model.UiState
import com.example.reminder.REMINDER_CHANNEL_ID
import com.example.reminder.ReminderScheduler
import com.example.ui.screens.DashboardScreen
import com.example.ui.theme.JarvisAiTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `verifies Jarvis AI resources and Firestore database ID config`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Jarvis AI", context.getString(R.string.app_name))
        val dbId = context.getString(R.string.firestore_database_id)
        assertTrue(dbId.isNotBlank())
    }

    @Test
    fun `reminder scheduler creates Android notification channel`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ReminderScheduler(context).ensureNotificationChannel()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            assertNotNull(nm.getNotificationChannel(REMINDER_CHANNEL_ID))
        }
    }

    @Test
    fun `dashboard renders core holographic mic button and greeting`() {
        composeTestRule.setContent {
            JarvisAiTheme {
                DashboardScreen(
                    status = AssistantStatus.READY,
                    rmsLevel = 0f,
                    partialTranscript = "",
                    lastReply = "",
                    activeLanguage = AssistantLanguage.ENGLISH,
                    isMuted = false,
                    isOnline = true,
                    conversationsState = UiState.Success(emptyList()),
                    remindersState = UiState.Success(emptyList()),
                    onMicPress = {},
                    onStopSpeaking = {},
                    onToggleMute = {},
                    onOpenChat = {},
                    onOpenVoice = {},
                    onOpenHistory = {},
                    onOpenSettings = {},
                    onOpenReminders = {},
                    onQuickPromptClick = {},
                    onConversationClick = {},
                    onDeviceShortcutClick = {}
                )
            }
        }
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("dashboard_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("jarvis_core_mic_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_chat_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("dashboard_settings_button").assertIsDisplayed()
    }
}
