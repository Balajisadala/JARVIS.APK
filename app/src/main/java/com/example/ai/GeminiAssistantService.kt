package com.example.ai

import android.util.Log
import com.example.model.AssistantLanguage
import com.example.model.ChatMessage
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseStoppedException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.io.IOException
import java.net.UnknownHostException

private const val TAG = "GeminiAssistant"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val MAX_OUTPUT_TOKENS = 2048
private const val MAX_HISTORY_TURNS = 16
private const val MAX_HISTORY_CHARS_PER_TURN = 3500

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)
private val AUTH_OR_TOKEN_ERROR_PHRASES = listOf(
    "tokens invalid",
    "token is invalid",
    "app check",
    "appcheck",
    "unauthenticated",
    "attestation",
    "permission denied",
    "api key not valid",
    "invalid api key",
    "401",
    "403",
)

interface AssistantBrain {
    suspend fun streamReply(
        history: List<ChatMessage>,
        userPrompt: String,
        preferredLanguage: AssistantLanguage,
        voiceMode: Boolean,
        onChunk: (accumulatedText: String) -> Unit
    ): String
}

class GeminiAssistantService : AssistantBrain {

    private val sharedSystemInstruction: Content = content {
        text(
            """
            You are JARVIS AI, an advanced, calm, precise, futuristic personal AI assistant for Android.
            Core capabilities:
            - Answer general knowledge and educational questions clearly.
            - Translate accurately across English, Telugu (తెలుగు), and Hindi (हिन्दी).
            - Assist with writing, editing, summarizing text, and brainstorming creative ideas.
            - Help organize tasks, schedules, and voice-activated workflows.

            Language rules:
            - Always reply in the same language the user writes or speaks in (English, Telugu, or Hindi).
            - If the user explicitly asks to translate or switch languages, honor that request immediately.
            - Use natural, well-formatted script (proper Telugu Unicode for Telugu, Devanagari for Hindi).

            Honesty & live information rules:
            - You do NOT have live real-time internet browsing, live stock tickers, breaking news, or live weather sensors.
            - Whenever a user asks for real-time or live information (current weather, live scores, today's breaking news, live prices), clearly state that your response is AI-generated without live internet verification and never fabricate live facts.

            Formatting:
            - Be clear, structured, helpful, and concise.
            - Avoid markdown tables or excessive special symbols when the user is in voice mode so text-to-speech reads smoothly.
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                maxOutputTokens = MAX_OUTPUT_TOKENS
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sharedSystemInstruction
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (never MINIMAL).
        createModel(modelName = PRIMARY_MODEL_NAME, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL_NAME, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if (AUTH_OR_TOKEN_ERROR_PHRASES.any { it in message } ||
                NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)
            ) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    override suspend fun streamReply(
        history: List<ChatMessage>,
        userPrompt: String,
        preferredLanguage: AssistantLanguage,
        voiceMode: Boolean,
        onChunk: (accumulatedText: String) -> Unit
    ): String {
        val chatHistory = buildHistoryContents(history)
        val detectedLanguage = AssistantLanguage.detectFromText(userPrompt, preferredLanguage)
        val modeHint = buildString {
            append("[Preferred response language: ${detectedLanguage.englishName} (${detectedLanguage.nativeLabel}). ")
            if (voiceMode) {
                append("Keep reply concise, conversational, and clean for spoken Text-to-Speech output.]\n")
            } else {
                append("Provide a clear, helpful response.]\n")
            }
            append(userPrompt)
        }

        val fullText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(modeHint).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }

        if (fullText.isBlank()) {
            throw IllegalStateException("Gemini returned an empty response. Please try again.")
        }
        return fullText
    }

    internal fun buildHistoryContents(messages: List<ChatMessage>): List<Content> {
        // Keep the most recent bounded turns with alternating roles so context stays within limits.
        val filtered = messages
            .filter { it.role == ChatMessage.ROLE_USER || it.role == ChatMessage.ROLE_MODEL }
            .takeLast(MAX_HISTORY_TURNS)
        val result = mutableListOf<Content>()
        var lastRole: String? = null
        for (msg in filtered) {
            val safeText = msg.text.trim().take(MAX_HISTORY_CHARS_PER_TURN)
            if (safeText.isBlank()) continue
            if (result.isEmpty() && msg.role != ChatMessage.ROLE_USER) continue
            if (msg.role == lastRole) continue
            result.add(content(role = msg.role) { text(safeText) })
            lastRole = msg.role
        }
        // Ensure history ends with a model turn before sending the next user turn.
        if (result.isNotEmpty() && lastRole == ChatMessage.ROLE_USER) {
            result.removeAt(result.lastIndex)
        }
        return result
    }

    companion object {
        const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
        const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"

        /**
         * Translates Firebase AI Logic / App Check / network exceptions into clear,
         * actionable user-facing messages without exposing sensitive credentials.
         */
        fun classifyErrorMessage(error: Throwable): String {
            val allMessages = generateSequence(error) { it.cause }
                .mapNotNull { it.message }
                .joinToString(" | ")
            val lower = allMessages.lowercase()

            return when {
                error is TimeoutCancellationException || error is RequestTimeoutException ->
                    "JARVIS neural link timed out. Please check your internet connection and try again."

                error is InvalidAPIKeyException ->
                    "Firebase AI authentication failed: invalid project API configuration. Please verify google-services.json matches your Firebase project."

                error is QuotaExceededException ||
                    "429" in lower || "quota" in lower || "resource_exhausted" in lower || "rate limit" in lower ->
                    "Gemini API quota limit reached. Please wait a moment and try again."

                error is ResponseStoppedException ->
                    "Response stopped early due to token or safety limits. Try rephrasing or shortening your prompt."

                AUTH_OR_TOKEN_ERROR_PHRASES.any { it in lower } ->
                    "Authentication failed (Firebase App Check token invalid). Ensure Google Play Services is enabled and your device date/time is accurate, or register your debug token in Firebase App Check if running on a local emulator."

                error is UnknownHostException || error is IOException || "unable to resolve host" in lower ->
                    "Network connection failed while reaching Gemini AI. Please check your internet connection."

                else ->
                    error.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Unable to reach Gemini AI. Please verify your connection and try again."
            }
        }
    }
}
