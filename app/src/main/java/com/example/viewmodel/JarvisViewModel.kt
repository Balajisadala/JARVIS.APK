package com.example.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AssistantBrain
import com.example.data.JarvisDataRepository
import com.example.data.SettingsRepository
import com.example.device.DeviceActionHandler
import com.example.model.AssistantLanguage
import com.example.model.AssistantSettings
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.Conversation
import com.example.model.DeviceTarget
import com.example.model.PendingDeviceAction
import com.example.model.ReminderItem
import com.example.model.UiState
import com.example.model.VoiceOption
import com.example.reminder.ReminderScheduler
import com.example.voice.VoiceAssistantManager
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "JarvisViewModel"
private const val STOP_TIMEOUT_MS = 5000L

@OptIn(ExperimentalCoroutinesApi::class)
class JarvisViewModel(
    private val currentUserId: String,
    private val repository: JarvisDataRepository,
    private val settingsRepository: SettingsRepository,
    private val aiBrain: AssistantBrain,
    private val voiceManager: VoiceAssistantManager,
    private val reminderScheduler: ReminderScheduler,
    private val appContext: Context
) : ViewModel() {

    val settings: StateFlow<AssistantSettings> = settingsRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = AssistantSettings()
        )

    val isOnline: StateFlow<Boolean> = DeviceActionHandler.observeNetworkConnectivity(appContext)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = DeviceActionHandler.isNetworkAvailable(appContext)
        )

    val conversationsState: StateFlow<UiState<List<Conversation>>> =
        repository.observeConversations(currentUserId)
            .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing conversations", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load conversation history."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val remindersState: StateFlow<UiState<List<ReminderItem>>> =
        repository.observeReminders(currentUserId)
            .map<List<ReminderItem>, UiState<List<ReminderItem>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing reminders", rootError)
                emit(UiState.Error(rootError.message ?: "Failed to load reminders."))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, convId)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load messages."))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Success(emptyList())
        )

    private val _isThinking = MutableStateFlow(false)
    val isThinking: StateFlow<Boolean> = _isThinking.asStateFlow()

    private val _streamingReply = MutableStateFlow("")
    val streamingReply: StateFlow<String> = _streamingReply.asStateFlow()

    private val _lastRecognizedText = MutableStateFlow("")
    val lastRecognizedText: StateFlow<String> = _lastRecognizedText.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow("")
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _bannerMessage = MutableStateFlow<String?>(null)
    val bannerMessage: StateFlow<String?> = _bannerMessage.asStateFlow()

    private val _errorBanner = MutableStateFlow<String?>(null)
    val errorBanner: StateFlow<String?> = _errorBanner.asStateFlow()

    private val _pendingAction = MutableStateFlow<PendingDeviceAction?>(null)
    val pendingAction: StateFlow<PendingDeviceAction?> = _pendingAction.asStateFlow()

    val isListening: StateFlow<Boolean> = voiceManager.isListening
    val isSpeaking: StateFlow<Boolean> = voiceManager.isSpeaking
    val rmsLevel: StateFlow<Float> = voiceManager.rmsLevel
    val partialTranscript: StateFlow<String> = voiceManager.partialTranscript
    val voiceError: StateFlow<String?> = voiceManager.voiceError
    val availableVoices: StateFlow<List<VoiceOption>> = voiceManager.availableVoices
    val ttsLanguageNote: StateFlow<String?> = voiceManager.ttsLanguageNote

    val assistantStatus: StateFlow<AssistantStatus> = combine(
        voiceManager.isListening,
        _isThinking,
        voiceManager.isSpeaking
    ) { listening, thinking, speaking ->
        when {
            listening -> AssistantStatus.LISTENING
            thinking -> AssistantStatus.THINKING
            speaking -> AssistantStatus.SPEAKING
            else -> AssistantStatus.READY
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = AssistantStatus.READY
    )

    private var activeGenerationJob: Job? = null

    fun selectConversation(conversationId: String) {
        _activeConversationId.value = conversationId
        _streamingReply.value = ""
        _errorBanner.value = null
    }

    fun startNewConversation() {
        activeGenerationJob?.cancel()
        _isThinking.value = false
        _activeConversationId.value = null
        _streamingReply.value = ""
        _errorBanner.value = null
    }

    fun startVoiceListening(speakReplyAloud: Boolean = true) {
        _errorBanner.value = null
        voiceManager.startListening(settings.value.language) { recognized ->
            _lastRecognizedText.value = recognized
            sendMessage(
                rawText = recognized,
                voiceMode = true,
                speakReply = speakReplyAloud
            )
        }
    }

    fun stopVoiceListening() {
        voiceManager.stopListening()
    }

    fun stopSpeaking() {
        voiceManager.stopSpeaking()
    }

    fun toggleMute() {
        viewModelScope.launch {
            val nextMuted = !settings.value.muted
            if (nextMuted) voiceManager.stopSpeaking()
            settingsRepository.setMuted(nextMuted)
        }
    }

    fun requestDeviceShortcut(target: DeviceTarget) {
        _pendingAction.value = PendingDeviceAction.LaunchIntentAction(
            label = "Open ${target.displayName}",
            description = "Confirm launching ${target.displayName} via Android Intent.",
            actionType = target
        )
    }

    fun dismissPendingAction() {
        _pendingAction.value = null
    }

    fun confirmPendingAction() {
        val action = _pendingAction.value ?: return
        _pendingAction.value = null
        when (action) {
            is PendingDeviceAction.LaunchIntentAction -> {
                val result = DeviceActionHandler.executeTarget(appContext, action.actionType)
                result.onSuccess { msg ->
                    _bannerMessage.value = msg
                    _lastAssistantReply.value = msg
                }.onFailure { err ->
                    _errorBanner.value = err.message ?: "Unable to launch app."
                }
            }

            is PendingDeviceAction.CreateReminderAction -> {
                val triggerAt = System.currentTimeMillis() + action.delayMinutes * 60_000L
                createReminder(
                    title = action.reminderTitle,
                    notes = "Created via JARVIS assistant command",
                    triggerAtMillis = triggerAt
                )
            }
        }
    }

    fun sendMessage(
        rawText: String,
        voiceMode: Boolean = false,
        speakReply: Boolean = voiceMode || settings.value.autoSpeakReplies
    ) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        _errorBanner.value = null
        _bannerMessage.value = null
        voiceManager.clearError()

        // Detect device assistance commands first and prompt explicit confirmation.
        val detectedAction = DeviceActionHandler.detectCommand(trimmed)
        if (detectedAction != null) {
            _pendingAction.value = detectedAction
            _lastRecognizedText.value = trimmed
            _lastAssistantReply.value = detectedAction.description
            if (speakReply) {
                val currentSettings = settings.value
                voiceManager.speak(
                    text = detectedAction.description,
                    language = currentSettings.language,
                    selectedVoiceName = currentSettings.selectedVoiceName,
                    speechSpeed = currentSettings.speechSpeed,
                    volume = currentSettings.speechVolume,
                    muted = currentSettings.muted
                )
            }
            return
        }

        if (!isOnline.value) {
            _errorBanner.value = "You are offline. Connect to the internet to query Gemini AI."
            return
        }

        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _isThinking.value = true
            _streamingReply.value = ""
            _lastRecognizedText.value = trimmed

            val currentSettings = settings.value
            val detectedLang = AssistantLanguage.detectFromText(trimmed, currentSettings.language)
            val existingMessages = (messagesState.value as? UiState.Success)?.data.orEmpty()

            try {
                // Ensure a conversation document exists in Firestore.
                val convId = _activeConversationId.value ?: run {
                    val title = trimmed.take(48).let { if (trimmed.length > 48) "$it…" else it }
                    val created = repository.createConversation(
                        userId = currentUserId,
                        title = title,
                        preview = trimmed.take(180),
                        language = detectedLang
                    )
                    val newId = created.getOrElse { err ->
                        _errorBanner.value = err.localizedMessage ?: "Failed to create conversation."
                        return@launch
                    }
                    _activeConversationId.value = newId
                    newId
                }

                val userMsgCount = existingMessages.size.toLong() + 1L
                val updatedTitle = if (existingMessages.isEmpty()) {
                    trimmed.take(48).let { if (trimmed.length > 48) "$it…" else it }
                } else null

                repository.appendMessage(
                    userId = currentUserId,
                    conversationId = convId,
                    role = ChatMessage.ROLE_USER,
                    text = trimmed,
                    language = detectedLang,
                    sourceKind = ChatMessage.SOURCE_USER,
                    updatedTitle = updatedTitle,
                    newMessageCount = userMsgCount
                ).onFailure { err ->
                    Log.w(TAG, "Failed to persist user message", err)
                }

                val replyText = aiBrain.streamReply(
                    history = existingMessages,
                    userPrompt = trimmed,
                    preferredLanguage = detectedLang,
                    voiceMode = voiceMode,
                    onChunk = { accumulated ->
                        _streamingReply.value = accumulated
                    }
                )

                _streamingReply.value = ""
                _lastAssistantReply.value = replyText

                val replyLang = AssistantLanguage.detectFromText(replyText, detectedLang)
                repository.appendMessage(
                    userId = currentUserId,
                    conversationId = convId,
                    role = ChatMessage.ROLE_MODEL,
                    text = replyText,
                    language = replyLang,
                    sourceKind = ChatMessage.SOURCE_AI,
                    updatedTitle = null,
                    newMessageCount = userMsgCount + 1L
                ).onFailure { err ->
                    Log.w(TAG, "Failed to persist AI reply", err)
                }

                if (speakReply) {
                    voiceManager.speak(
                        text = replyText,
                        language = replyLang,
                        selectedVoiceName = currentSettings.selectedVoiceName,
                        speechSpeed = currentSettings.speechSpeed,
                        volume = currentSettings.speechVolume,
                        muted = currentSettings.muted
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Gemini response timed out", e)
                _errorBanner.value = com.example.ai.GeminiAssistantService.classifyErrorMessage(e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gemini inference failed", e)
                _errorBanner.value = com.example.ai.GeminiAssistantService.classifyErrorMessage(e)
            } finally {
                _isThinking.value = false
                _streamingReply.value = ""
            }
        }
    }

    fun speakMessage(message: ChatMessage) {
        val currentSettings = settings.value
        val lang = AssistantLanguage.fromCode(message.languageCode)
        voiceManager.speak(
            text = message.text,
            language = lang,
            selectedVoiceName = currentSettings.selectedVoiceName,
            speechSpeed = currentSettings.speechSpeed,
            volume = currentSettings.speechVolume,
            muted = false
        )
    }

    fun deleteConversation(conversationId: String) {
        viewModelScope.launch {
            if (_activeConversationId.value == conversationId) {
                startNewConversation()
            }
            repository.deleteConversation(currentUserId, conversationId)
                .onSuccess { _bannerMessage.value = "Conversation deleted." }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to delete conversation." }
        }
    }

    fun clearActiveConversation() {
        val id = _activeConversationId.value
        if (id != null) {
            deleteConversation(id)
        } else {
            startNewConversation()
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            startNewConversation()
            repository.clearAllConversations(currentUserId)
                .onSuccess { _bannerMessage.value = "All conversation history cleared." }
                .onFailure { _errorBanner.value = it.localizedMessage ?: "Failed to clear history." }
        }
    }

    fun createReminder(title: String, notes: String, triggerAtMillis: Long) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            _errorBanner.value = "Reminder title cannot be empty."
            return
        }
        viewModelScope.launch {
            repository.createReminder(currentUserId, cleanTitle, notes.trim(), triggerAtMillis)
                .onSuccess { newId ->
                    reminderScheduler.schedule(newId, cleanTitle, notes.trim(), triggerAtMillis)
                    _bannerMessage.value = "Reminder scheduled: $cleanTitle"
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to save reminder."
                }
        }
    }

    fun toggleReminder(reminder: ReminderItem) {
        viewModelScope.launch {
            val nextState = !reminder.completed
            repository.toggleReminderCompleted(currentUserId, reminder.id, nextState)
                .onSuccess {
                    if (nextState) {
                        reminderScheduler.cancel(reminder.id)
                    } else {
                        reminderScheduler.schedule(
                            reminder.id,
                            reminder.title,
                            reminder.notes,
                            reminder.triggerAtMillis
                        )
                    }
                }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to update reminder."
                }
        }
    }

    fun deleteReminder(reminderId: String) {
        viewModelScope.launch {
            reminderScheduler.cancel(reminderId)
            repository.deleteReminder(currentUserId, reminderId)
                .onSuccess { _bannerMessage.value = "Reminder deleted." }
                .onFailure { err ->
                    _errorBanner.value = err.localizedMessage ?: "Failed to delete reminder."
                }
        }
    }

    // Settings updates
    fun setLanguage(language: AssistantLanguage) {
        viewModelScope.launch {
            settingsRepository.setLanguage(language)
            voiceManager.refreshAvailableVoices()
        }
    }

    fun setVoiceName(voiceName: String) {
        viewModelScope.launch {
            settingsRepository.setSelectedVoiceName(voiceName)
        }
    }

    fun setSpeechSpeed(speed: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechSpeed(speed)
        }
    }

    fun setSpeechVolume(volume: Float) {
        viewModelScope.launch {
            settingsRepository.setSpeechVolume(volume)
            voiceManager.setMediaStreamVolumeRatio(volume)
        }
    }

    fun setAutoSpeakReplies(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setAutoSpeakReplies(enabled)
        }
    }

    fun setCloudSyncEnabled(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setCloudSyncEnabled(enabled)
        }
    }

    fun setHighContrastGlow(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setHighContrastGlow(enabled)
        }
    }

    fun dismissBanner() {
        _bannerMessage.value = null
    }

    fun dismissError() {
        _errorBanner.value = null
        voiceManager.clearError()
    }

    override fun onCleared() {
        super.onCleared()
        activeGenerationJob?.cancel()
        voiceManager.release()
    }
}
