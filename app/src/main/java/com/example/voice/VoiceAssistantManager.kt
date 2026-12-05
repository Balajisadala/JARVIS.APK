package com.example.voice

import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import com.example.model.AssistantLanguage
import com.example.model.VoiceOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

private const val TAG = "VoiceAssistant"

class VoiceAssistantManager(
    private val context: Context
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    private val _isListening = MutableStateFlow(false)
    val isListening: StateFlow<Boolean> = _isListening.asStateFlow()

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _rmsLevel = MutableStateFlow(0f)
    val rmsLevel: StateFlow<Float> = _rmsLevel.asStateFlow()

    private val _partialTranscript = MutableStateFlow("")
    val partialTranscript: StateFlow<String> = _partialTranscript.asStateFlow()

    private val _voiceError = MutableStateFlow<String?>(null)
    val voiceError: StateFlow<String?> = _voiceError.asStateFlow()

    private val _availableVoices = MutableStateFlow<List<VoiceOption>>(emptyList())
    val availableVoices: StateFlow<List<VoiceOption>> = _availableVoices.asStateFlow()

    private val _ttsLanguageNote = MutableStateFlow<String?>(null)
    val ttsLanguageNote: StateFlow<String?> = _ttsLanguageNote.asStateFlow()

    init {
        initializeTts()
    }

    private fun initializeTts() {
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    ttsReady = true
                    setupUtteranceListener()
                    refreshAvailableVoices()
                } else {
                    ttsReady = false
                    Log.w(TAG, "TextToSpeech initialization failed with status=$status")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to create TextToSpeech engine", e)
            ttsReady = false
        }
    }

    private fun setupUtteranceListener() {
        tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
            }

            override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
            }

            override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                Log.w(TAG, "TTS utterance error code=$errorCode")
            }
        })
    }

    fun refreshAvailableVoices() {
        if (!ttsReady) return
        try {
            val supportedPrefixes = setOf("en", "te", "hi")
            val voices = tts?.voices.orEmpty()
                .filter { voice ->
                    !voice.isNetworkConnectionRequired &&
                        supportedPrefixes.contains(voice.locale.language.lowercase())
                }
                .sortedWith(compareBy({ it.locale.language }, { it.name }))
                .take(24)
                .map { voice ->
                    val langLabel = when (voice.locale.language.lowercase()) {
                        "te" -> "Telugu"
                        "hi" -> "Hindi"
                        else -> "English"
                    }
                    val country = voice.locale.country.takeIf { it.isNotBlank() }?.let { " ($it)" }.orEmpty()
                    val shortId = voice.name.substringAfterLast("-").take(12)
                    VoiceOption(
                        name = voice.name,
                        displayLabel = "$langLabel$country • $shortId",
                        languageTag = voice.locale.toLanguageTag()
                    )
                }
            _availableVoices.value = voices
        } catch (e: Exception) {
            Log.w(TAG, "Unable to query TTS voices", e)
        }
    }

    fun isSpeechRecognitionAvailable(): Boolean =
        try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }

    /**
     * Explicitly starts speech recognition ONLY in response to user pressing the microphone button.
     */
    fun startListening(
        language: AssistantLanguage,
        onFinalResult: (String) -> Unit
    ) {
        mainHandler.post {
            _voiceError.value = null
            _partialTranscript.value = ""
            stopSpeaking()

            if (!isSpeechRecognitionAvailable()) {
                _voiceError.value = "Speech recognition service is unavailable on this device. You can type your request instead."
                return@post
            }

            try {
                destroyRecognizer()
                val recognizer = SpeechRecognizer.createSpeechRecognizer(context.applicationContext)
                speechRecognizer = recognizer

                recognizer.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {
                        _isListening.value = true
                        _voiceError.value = null
                    }

                    override fun onBeginningOfSpeech() {
                        _isListening.value = true
                    }

                    override fun onRmsChanged(rmsdB: Float) {
                        val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                        _rmsLevel.value = normalized
                    }

                    override fun onBufferReceived(buffer: ByteArray?) = Unit

                    override fun onEndOfSpeech() {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                    }

                    override fun onError(error: Int) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        _voiceError.value = mapSpeechError(error, language)
                    }

                    override fun onResults(results: Bundle?) {
                        _isListening.value = false
                        _rmsLevel.value = 0f
                        val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val transcript = matches?.firstOrNull()?.trim().orEmpty()
                        if (transcript.isNotEmpty()) {
                            _partialTranscript.value = transcript
                            onFinalResult(transcript)
                        } else {
                            _voiceError.value = "No speech detected. Tap the microphone to try again."
                        }
                    }

                    override fun onPartialResults(partialResults: Bundle?) {
                        val partial = partialResults
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            ?.firstOrNull()
                            ?.trim()
                            .orEmpty()
                        if (partial.isNotEmpty()) {
                            _partialTranscript.value = partial
                        }
                    }

                    override fun onEvent(eventType: Int, params: Bundle?) = Unit
                })

                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(
                        RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                        RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                    )
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.bcp47Tag)
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, language.bcp47Tag)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                }
                recognizer.startListening(intent)
                _isListening.value = true
            } catch (e: Exception) {
                Log.e(TAG, "SpeechRecognizer start failed", e)
                _isListening.value = false
                _voiceError.value = "Unable to start microphone input: ${e.localizedMessage ?: "Unknown error"}"
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
                speechRecognizer?.cancel()
            } catch (e: Exception) {
                Log.w(TAG, "Error stopping recognizer", e)
            } finally {
                _isListening.value = false
                _rmsLevel.value = 0f
            }
        }
    }

    fun speak(
        text: String,
        language: AssistantLanguage,
        selectedVoiceName: String,
        speechSpeed: Float,
        volume: Float,
        muted: Boolean
    ) {
        if (muted || text.isBlank() || !ttsReady) return
        val engine = tts ?: return

        try {
            val cleanText = cleanForSpeech(text)
            if (cleanText.isBlank()) return

            val targetLocale = language.locale
            val langResult = engine.setLanguage(targetLocale)
            if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                _ttsLanguageNote.value =
                    "${language.englishName} voice pack is not installed on this device; falling back to default speech voice."
                engine.setLanguage(AssistantLanguage.ENGLISH.locale)
            } else {
                _ttsLanguageNote.value = null
                if (selectedVoiceName.isNotBlank()) {
                    val matched = engine.voices?.firstOrNull {
                        it.name == selectedVoiceName &&
                            it.locale.language.equals(targetLocale.language, ignoreCase = true)
                    }
                    if (matched != null) {
                        engine.voice = matched
                    }
                }
            }

            engine.setSpeechRate(speechSpeed.coerceIn(0.5f, 2.0f))

            val params = Bundle().apply {
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.0f, 1.0f))
            }
            val utteranceId = UUID.randomUUID().toString()
            _isSpeaking.value = true
            engine.speak(cleanText, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
        } catch (e: Exception) {
            Log.e(TAG, "TTS speak failed", e)
            _isSpeaking.value = false
        }
    }

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stop TTS", e)
        } finally {
            _isSpeaking.value = false
        }
    }

    fun setMediaStreamVolumeRatio(ratio: Float) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            if (maxVol > 0) {
                val target = (ratio.coerceIn(0f, 1f) * maxVol).toInt()
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Unable to adjust media volume", e)
        }
    }

    fun clearError() {
        _voiceError.value = null
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (_: Exception) {
        } finally {
            speechRecognizer = null
        }
    }

    fun release() {
        mainHandler.post {
            destroyRecognizer()
        }
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Exception) {
        } finally {
            tts = null
            ttsReady = false
            _isSpeaking.value = false
            _isListening.value = false
        }
    }

    private fun cleanForSpeech(raw: String): String =
        raw.replace(Regex("[*#`~_]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(3500)

    private fun mapSpeechError(error: Int, language: AssistantLanguage): String = when (error) {
        SpeechRecognizer.ERROR_AUDIO -> "Audio recording error. Please check your microphone."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required to listen."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Speech recognition requires a network or downloaded offline voice pack for ${language.englishName}."
        SpeechRecognizer.ERROR_NO_MATCH -> "I couldn't catch that. Tap the mic and try speaking clearly."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech heard. Tap the microphone when ready."
        SpeechRecognizer.ERROR_LANGUAGE_NOT_SUPPORTED, SpeechRecognizer.ERROR_LANGUAGE_UNAVAILABLE ->
            "${language.englishName} speech recognition is not installed on this device. Switch language or type your message."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Speech recognizer is busy. Please try again in a moment."
        else -> "Voice input stopped (code $error). You can retry or type instead."
    }
}
