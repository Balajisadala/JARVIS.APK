package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Hub
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.ai.GeminiAssistantService
import com.example.data.JarvisFirestoreRepository
import com.example.data.SettingsRepository
import com.example.firebase.attemptAutoSignIn
import com.example.firebase.authStateFlow
import com.example.firebase.signOutUser
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.reminder.ReminderScheduler
import com.example.ui.components.DeviceActionConfirmationDialog
import com.example.ui.components.HolographicBackdrop
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisAiTheme
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisError
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisNavyPanel
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.LuminousCyan
import com.example.viewmodel.JarvisViewModel
import com.example.voice.VoiceAssistantManager
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

object JarvisRoutes {
    const val DASHBOARD = "dashboard"
    const val VOICE = "voice"
    const val CHAT = "chat"
    const val REMINDERS = "reminders"
    const val HISTORY = "history"
    const val SETTINGS = "settings"
}

private data class NavTabItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun JarvisRootApp(
    auth: FirebaseAuth = Firebase.auth
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var splashDone by remember { mutableStateOf(false) }
    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    LaunchedEffect(Unit) {
        if (auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    if (!splashDone) {
        JarvisAiTheme {
            SplashScreen(onSplashFinished = { splashDone = true })
        }
        return
    }

    val user = currentUser
    if (user == null) {
        // Unauthenticated session: strictly render AuthScreen without instantiating Firestore ViewModels.
        JarvisAiTheme {
            AuthScreen(onAuthSuccess = {})
        }
    } else {
        // Authenticated session keyed by UID so account switches dispose old listeners cleanly.
        key(user.uid) {
            JarvisAuthenticatedShell(
                user = user,
                onSignOut = {
                    signOutUser(credentialManager = credentialManager, scope = scope)
                }
            )
        }
    }
}

@Composable
private fun JarvisAuthenticatedShell(
    user: FirebaseUser,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val currentUserId = user.uid

    val viewModel: JarvisViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                JarvisViewModel(
                    currentUserId = currentUserId,
                    repository = JarvisFirestoreRepository(db),
                    settingsRepository = SettingsRepository(app),
                    aiBrain = GeminiAssistantService(),
                    voiceManager = VoiceAssistantManager(app),
                    reminderScheduler = ReminderScheduler(app),
                    appContext = app
                )
            }
        }
    )

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val status by viewModel.assistantStatus.collectAsStateWithLifecycle()
    val rmsLevel by viewModel.rmsLevel.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.partialTranscript.collectAsStateWithLifecycle()
    val lastRecognizedText by viewModel.lastRecognizedText.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val lastAssistantReply by viewModel.lastAssistantReply.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
    val remindersState by viewModel.remindersState.collectAsStateWithLifecycle()
    val pendingAction by viewModel.pendingAction.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.bannerMessage.collectAsStateWithLifecycle()
    val errorBanner by viewModel.errorBanner.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceError.collectAsStateWithLifecycle()
    val availableVoices by viewModel.availableVoices.collectAsStateWithLifecycle()
    val ttsLanguageNote by viewModel.ttsLanguageNote.collectAsStateWithLifecycle()

    var micPermissionDenied by remember { mutableStateOf(false) }
    var notificationsGranted by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) {
            viewModel.startVoiceListening(speakReplyAloud = true)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationsGranted = granted
    }

    fun handleMicPress() {
        when (status) {
            AssistantStatus.LISTENING -> viewModel.stopVoiceListening()
            AssistantStatus.SPEAKING -> viewModel.stopSpeaking()
            else -> {
                val hasMic = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) == PackageManager.PERMISSION_GRANTED
                if (hasMic) {
                    micPermissionDenied = false
                    viewModel.startVoiceListening(speakReplyAloud = true)
                } else {
                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            }
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val snackbarHostState = remember { SnackbarHostState() }
    val isChatScreen = currentDestination?.route == JarvisRoutes.CHAT
    LaunchedEffect(bannerMessage, errorBanner, isChatScreen) {
        if (!errorBanner.isNullOrBlank() && !isChatScreen) {
            snackbarHostState.showSnackbar(errorBanner!!)
            viewModel.dismissError()
        } else if (!bannerMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(bannerMessage!!)
            viewModel.dismissBanner()
        }
    }

    val primaryTabs = remember {
        listOf(
            NavTabItem(JarvisRoutes.DASHBOARD, "Core", Icons.Filled.Hub),
            NavTabItem(JarvisRoutes.VOICE, "Voice", Icons.Filled.GraphicEq),
            NavTabItem(JarvisRoutes.CHAT, "Chat", Icons.AutoMirrored.Filled.Chat),
            NavTabItem(JarvisRoutes.REMINDERS, "Tasks", Icons.Filled.Alarm),
            NavTabItem(JarvisRoutes.SETTINGS, "Config", Icons.Filled.Settings)
        )
    }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    JarvisAiTheme(highContrastGlow = settings.highContrastGlow) {
        HolographicBackdrop {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 680.dp

                Row(modifier = Modifier.fillMaxSize()) {
                    if (useNavRail) {
                        NavigationRail(
                            containerColor = JarvisDeepNavy.copy(alpha = 0.94f),
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            primaryTabs.forEach { tab ->
                                val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTab(tab.route) },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = JarvisObsidian,
                                        selectedTextColor = LuminousCyan,
                                        indicatorColor = ElectricBlue,
                                        unselectedIconColor = JarvisTextMuted,
                                        unselectedTextColor = JarvisTextMuted
                                    ),
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                            NavigationRailItem(
                                selected = currentDestination?.route == JarvisRoutes.HISTORY,
                                onClick = { navigateTab(JarvisRoutes.HISTORY) },
                                icon = { Icon(Icons.Filled.History, contentDescription = "History") },
                                label = { Text("Archive", style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = JarvisObsidian,
                                    selectedTextColor = LuminousCyan,
                                    indicatorColor = ElectricBlue,
                                    unselectedIconColor = JarvisTextMuted,
                                    unselectedTextColor = JarvisTextMuted
                                ),
                                modifier = Modifier.testTag("nav_rail_history")
                            )
                        }
                    }

                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = {
                            SnackbarHost(hostState = snackbarHostState) { data ->
                                Snackbar(
                                    snackbarData = data,
                                    containerColor = JarvisNavyPanel,
                                    contentColor = JarvisTextPrimary,
                                    actionColor = if (errorBanner != null) JarvisError else LuminousCyan
                                )
                            }
                        },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    containerColor = JarvisDeepNavy.copy(alpha = 0.96f),
                                    tonalElevation = 0.dp
                                ) {
                                    primaryTabs.forEach { tab ->
                                        val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateTab(tab.route) },
                                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                                            label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                            colors = NavigationBarItemDefaults.colors(
                                                selectedIconColor = JarvisObsidian,
                                                selectedTextColor = LuminousCyan,
                                                indicatorColor = ElectricBlue,
                                                unselectedIconColor = JarvisTextMuted,
                                                unselectedTextColor = JarvisTextMuted
                                            ),
                                            modifier = Modifier.testTag("nav_bar_${tab.route}")
                                        )
                                    }
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(innerPadding)
                        ) {
                            NavHost(
                                navController = navController,
                                startDestination = JarvisRoutes.DASHBOARD
                            ) {
                                composable(JarvisRoutes.DASHBOARD) {
                                    DashboardScreen(
                                        status = status,
                                        rmsLevel = rmsLevel,
                                        partialTranscript = partialTranscript,
                                        lastReply = lastAssistantReply,
                                        activeLanguage = settings.language,
                                        isMuted = settings.muted,
                                        isOnline = isOnline,
                                        conversationsState = conversationsState,
                                        remindersState = remindersState,
                                        onMicPress = { handleMicPress() },
                                        onStopSpeaking = { viewModel.stopSpeaking() },
                                        onToggleMute = { viewModel.toggleMute() },
                                        onOpenChat = { navigateTab(JarvisRoutes.CHAT) },
                                        onOpenVoice = { navigateTab(JarvisRoutes.VOICE) },
                                        onOpenHistory = { navController.navigate(JarvisRoutes.HISTORY) },
                                        onOpenSettings = { navigateTab(JarvisRoutes.SETTINGS) },
                                        onOpenReminders = { navigateTab(JarvisRoutes.REMINDERS) },
                                        onQuickPromptClick = { prompt ->
                                            viewModel.startNewConversation()
                                            navigateTab(JarvisRoutes.CHAT)
                                            viewModel.sendMessage(prompt, voiceMode = false)
                                        },
                                        onConversationClick = { convId ->
                                            viewModel.selectConversation(convId)
                                            navigateTab(JarvisRoutes.CHAT)
                                        },
                                        onDeviceShortcutClick = { target ->
                                            viewModel.requestDeviceShortcut(target)
                                        }
                                    )
                                }

                                composable(JarvisRoutes.VOICE) {
                                    VoiceAssistantScreen(
                                        status = status,
                                        rmsLevel = rmsLevel,
                                        partialTranscript = partialTranscript,
                                        lastRecognizedText = lastRecognizedText,
                                        streamingReply = streamingReply,
                                        lastAssistantReply = lastAssistantReply,
                                        activeLanguage = settings.language,
                                        isMuted = settings.muted,
                                        micPermissionDenied = micPermissionDenied,
                                        voiceError = voiceError,
                                        ttsLanguageNote = ttsLanguageNote,
                                        onSelectLanguage = { viewModel.setLanguage(it) },
                                        onMicPress = { handleMicPress() },
                                        onStopSpeaking = { viewModel.stopSpeaking() },
                                        onToggleMute = { viewModel.toggleMute() },
                                        onSendTypedPrompt = { prompt ->
                                            viewModel.sendMessage(prompt, voiceMode = true, speakReply = true)
                                        }
                                    )
                                }

                                composable(JarvisRoutes.CHAT) {
                                    ChatScreen(
                                        messagesState = messagesState,
                                        status = status,
                                        streamingReply = streamingReply,
                                        partialTranscript = partialTranscript,
                                        activeLanguage = settings.language,
                                        isOnline = isOnline,
                                        onSendMessage = { text ->
                                            viewModel.sendMessage(text, voiceMode = false)
                                        },
                                        onMicPress = { handleMicPress() },
                                        onSpeakMessage = { msg -> viewModel.speakMessage(msg) },
                                        onStopSpeaking = { viewModel.stopSpeaking() },
                                        onNewConversation = { viewModel.startNewConversation() },
                                        onClearConversation = { viewModel.clearActiveConversation() },
                                        onOpenHistory = { navController.navigate(JarvisRoutes.HISTORY) },
                                        errorMessage = errorBanner,
                                        onDismissError = { viewModel.dismissError() }
                                    )
                                }

                                composable(JarvisRoutes.HISTORY) {
                                    HistoryScreen(
                                        conversationsState = conversationsState,
                                        onSelectConversation = { convId ->
                                            viewModel.selectConversation(convId)
                                            navigateTab(JarvisRoutes.CHAT)
                                        },
                                        onDeleteConversation = { viewModel.deleteConversation(it) },
                                        onClearAll = { viewModel.clearAllHistory() },
                                        onNewChat = {
                                            viewModel.startNewConversation()
                                            navigateTab(JarvisRoutes.CHAT)
                                        }
                                    )
                                }

                                composable(JarvisRoutes.REMINDERS) {
                                    RemindersScreen(
                                        remindersState = remindersState,
                                        notificationsGranted = notificationsGranted,
                                        onRequestNotificationPermission = {
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                notificationPermissionLauncher.launch(
                                                    Manifest.permission.POST_NOTIFICATIONS
                                                )
                                            }
                                        },
                                        onCreateReminder = { title, notes, triggerAt ->
                                            viewModel.createReminder(title, notes, triggerAt)
                                        },
                                        onToggleReminder = { viewModel.toggleReminder(it) },
                                        onDeleteReminder = { viewModel.deleteReminder(it) }
                                    )
                                }

                                composable(JarvisRoutes.SETTINGS) {
                                    SettingsScreen(
                                        settings = settings,
                                        availableVoices = availableVoices,
                                        userEmail = user.email,
                                        onSelectLanguage = { viewModel.setLanguage(it) },
                                        onSelectVoice = { viewModel.setVoiceName(it) },
                                        onTestVoice = {
                                            val sampleText = when (settings.language) {
                                                com.example.model.AssistantLanguage.ENGLISH ->
                                                    "JARVIS AI voice synthesis online. How can I assist you?"
                                                com.example.model.AssistantLanguage.TELUGU ->
                                                    "నమస్కారం. నేను జార్విస్ ఏఐ. మీకు ఎలా సహాయం చేయగలను?"
                                                com.example.model.AssistantLanguage.HINDI ->
                                                    "नमस्ते। मैं जार्विस एआई हूँ। मैं आपकी कैसे मदद कर सकता हूँ?"
                                            }
                                            viewModel.speakMessage(
                                                ChatMessage(
                                                    role = ChatMessage.ROLE_MODEL,
                                                    text = sampleText,
                                                    languageCode = settings.language.code
                                                )
                                            )
                                        },
                                        onSpeechSpeedChange = { viewModel.setSpeechSpeed(it) },
                                        onSpeechVolumeChange = { viewModel.setSpeechVolume(it) },
                                        onAutoSpeakChange = { viewModel.setAutoSpeakReplies(it) },
                                        onMuteChange = { viewModel.toggleMute() },
                                        onHighContrastChange = { viewModel.setHighContrastGlow(it) },
                                        onCloudSyncChange = { viewModel.setCloudSyncEnabled(it) },
                                        onClearChatHistory = { viewModel.clearAllHistory() },
                                        onSignOut = {
                                            viewModel.stopSpeaking()
                                            viewModel.stopVoiceListening()
                                            onSignOut()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Explicit confirmation modal before launching any phone app, settings, or reminder action
            pendingAction?.let { action ->
                DeviceActionConfirmationDialog(
                    action = action,
                    onConfirm = { viewModel.confirmPendingAction() },
                    onDismiss = { viewModel.dismissPendingAction() }
                )
            }
        }
    }
}
