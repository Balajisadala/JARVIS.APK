package com.example

import com.example.ai.GeminiAssistantService
import com.example.device.DeviceActionHandler
import com.example.model.AssistantLanguage
import com.example.model.ChatMessage
import com.example.model.DeviceTarget
import com.example.model.PendingDeviceAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.UnknownHostException

class ExampleUnitTest {

    @Test
    fun `detects Telugu and Hindi scripts and falls back to preferred language`() {
        assertEquals(
            AssistantLanguage.TELUGU,
            AssistantLanguage.detectFromText("నమస్కారం జార్విస్, ఈరోజు ఎలా ఉంది?", AssistantLanguage.ENGLISH)
        )
        assertEquals(
            AssistantLanguage.HINDI,
            AssistantLanguage.detectFromText("नमस्ते जार्विस, मेरी मदद करो", AssistantLanguage.ENGLISH)
        )
        assertEquals(
            AssistantLanguage.ENGLISH,
            AssistantLanguage.detectFromText("Explain photosynthesis simply", AssistantLanguage.ENGLISH)
        )
        assertEquals(
            AssistantLanguage.TELUGU,
            AssistantLanguage.detectFromText("Hello", AssistantLanguage.TELUGU)
        )
    }

    @Test
    fun `parses phone assistance commands for calculator settings and reminders`() {
        val calcAction = DeviceActionHandler.detectCommand("Open calculator")
        assertTrue(calcAction is PendingDeviceAction.LaunchIntentAction)
        assertEquals(
            DeviceTarget.CALCULATOR,
            (calcAction as PendingDeviceAction.LaunchIntentAction).actionType
        )

        val wifiAction = DeviceActionHandler.detectCommand("open wifi settings")
        assertTrue(wifiAction is PendingDeviceAction.LaunchIntentAction)
        assertEquals(
            DeviceTarget.WIFI_SETTINGS,
            (wifiAction as PendingDeviceAction.LaunchIntentAction).actionType
        )

        val reminderAction = DeviceActionHandler.detectCommand("Remind me to call John in 30 minutes")
        assertTrue(reminderAction is PendingDeviceAction.CreateReminderAction)
        val rem = reminderAction as PendingDeviceAction.CreateReminderAction
        assertEquals("call John", rem.reminderTitle)
        assertEquals(30, rem.delayMinutes)

        val normalQuery = DeviceActionHandler.detectCommand("What is the distance to Mars?")
        assertNull(normalQuery)
    }

    @Test
    fun `safe language lookup defaults to English for unknown codes`() {
        assertEquals(AssistantLanguage.ENGLISH, AssistantLanguage.fromCode("unknown"))
        assertEquals(AssistantLanguage.TELUGU, AssistantLanguage.fromCode("te"))
        assertEquals(AssistantLanguage.HINDI, AssistantLanguage.fromCode("HI"))
        assertNotNull(AssistantLanguage.TELUGU.locale)
    }

    @Test
    fun `gemini error classifier explains Tokens Invalid, quota, and network errors clearly`() {
        val tokenError = GeminiAssistantService.classifyErrorMessage(
            RuntimeException("Tokens Invalid")
        )
        assertTrue(tokenError.contains("App Check", ignoreCase = true))

        val nestedAuthError = GeminiAssistantService.classifyErrorMessage(
            IllegalStateException("Request failed", RuntimeException("HTTP 403 App Check token is invalid"))
        )
        assertTrue(nestedAuthError.contains("Authentication failed", ignoreCase = true))

        val quotaError = GeminiAssistantService.classifyErrorMessage(
            RuntimeException("HTTP 429 RESOURCE_EXHAUSTED quota exceeded")
        )
        assertTrue(quotaError.contains("quota", ignoreCase = true))

        val networkError = GeminiAssistantService.classifyErrorMessage(
            UnknownHostException("firebasevertexai.googleapis.com")
        )
        assertTrue(networkError.contains("Network connection failed", ignoreCase = true))
    }

    @Test
    fun `gemini history builder enforces alternating roles and drops trailing user turn`() {
        val service = GeminiAssistantService()
        assertEquals("gemini-4-hydrogen", GeminiAssistantService.PRIMARY_MODEL_NAME)
        assertEquals("gemini-3.5-flash-lite", GeminiAssistantService.FALLBACK_MODEL_NAME)

        val rawMessages = listOf(
            ChatMessage(id = "0", role = ChatMessage.ROLE_MODEL, text = "Leading model message should be skipped"),
            ChatMessage(id = "1", role = ChatMessage.ROLE_USER, text = "Hello Jarvis"),
            ChatMessage(id = "2", role = ChatMessage.ROLE_USER, text = "Duplicate user turn"),
            ChatMessage(id = "3", role = ChatMessage.ROLE_MODEL, text = "Hello! How can I help?"),
            ChatMessage(id = "4", role = ChatMessage.ROLE_USER, text = "Current pending prompt")
        )

        val history = service.buildHistoryContents(rawMessages)
        assertEquals(2, history.size)
        assertEquals(ChatMessage.ROLE_USER, history[0].role)
        assertEquals(ChatMessage.ROLE_MODEL, history[1].role)
    }
}
