package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Summarize
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AssistantLanguage
import com.example.model.AssistantStatus
import com.example.model.Conversation
import com.example.model.DeviceTarget
import com.example.model.ReminderItem
import com.example.model.UiState
import com.example.ui.components.HoloCard
import com.example.ui.components.JarvisCoreVisualizer
import com.example.ui.components.StatusPill
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSuccess
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarning
import com.example.ui.theme.LuminousCyan
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private data class QuickPromptItem(
    val title: String,
    val subtitle: String,
    val prompt: String,
    val icon: ImageVector
)

private data class DeviceShortcutItem(
    val label: String,
    val target: DeviceTarget,
    val icon: ImageVector
)

@Composable
fun DashboardScreen(
    status: AssistantStatus,
    rmsLevel: Float,
    partialTranscript: String,
    lastReply: String,
    activeLanguage: AssistantLanguage,
    isMuted: Boolean,
    isOnline: Boolean,
    conversationsState: UiState<List<Conversation>>,
    remindersState: UiState<List<ReminderItem>>,
    onMicPress: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleMute: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenVoice: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenReminders: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    onConversationClick: (String) -> Unit,
    onDeviceShortcutClick: (DeviceTarget) -> Unit
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val greeting = remember(nowMillis) {
        val hour = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Good morning. How can I assist you?"
            hour < 17 -> "Good afternoon. How can I assist you?"
            else -> "Good evening. How can I assist you?"
        }
    }
    val timeText = remember(nowMillis) {
        SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date(nowMillis))
    }
    val dateText = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d, yyyy", Locale.getDefault()).format(Date(nowMillis))
    }

    val quickPrompts = remember {
        listOf(
            QuickPromptItem(
                "Explain Topic",
                "Clear step-by-step lesson",
                "Explain how artificial intelligence neural networks work in simple terms.",
                Icons.Outlined.School
            ),
            QuickPromptItem(
                "Translate EN/TE/HI",
                "English, Telugu, Hindi",
                "Translate 'Good morning, have a wonderful day!' into Telugu and Hindi.",
                Icons.Filled.Translate
            ),
            QuickPromptItem(
                "Draft Email",
                "Smart writing help",
                "Help me write a concise, professional follow-up email after a project meeting.",
                Icons.Outlined.EditNote
            ),
            QuickPromptItem(
                "Summarize",
                "Key bullet points",
                "Give me 5 actionable productivity tips summarized into short bullet points.",
                Icons.Outlined.Summarize
            ),
            QuickPromptItem(
                "Creative Ideas",
                "Brainstorm fast",
                "Generate 5 creative weekend project ideas using technology and design.",
                Icons.Outlined.Lightbulb
            )
        )
    }

    val deviceShortcuts = remember {
        listOf(
            DeviceShortcutItem("Calculator", DeviceTarget.CALCULATOR, Icons.Filled.Calculate),
            DeviceShortcutItem("Settings", DeviceTarget.SETTINGS, Icons.Filled.Settings),
            DeviceShortcutItem("Wi-Fi", DeviceTarget.WIFI_SETTINGS, Icons.Filled.Wifi),
            DeviceShortcutItem("Calendar", DeviceTarget.CALENDAR, Icons.Filled.CalendarMonth),
            DeviceShortcutItem("Camera", DeviceTarget.CAMERA, Icons.Filled.CameraAlt)
        )
    }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val upcomingReminders = (remindersState as? UiState.Success)?.data
        .orEmpty()
        .filter { !it.completed }
        .take(3)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("dashboard_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Top Brand Header with Logo, Language Badge, History & Settings buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_jarvis_emblem),
                            contentDescription = "JARVIS AI Logo",
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, LuminousCyan.copy(alpha = 0.8f), CircleShape)
                        )
                        Column {
                            Text(
                                text = "JARVIS AI",
                                style = MaterialTheme.typography.headlineLarge,
                                color = JarvisTextPrimary
                            )
                            Text(
                                text = "${activeLanguage.nativeLabel} • ${if (isOnline) "ONLINE" else "OFFLINE"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isOnline) LuminousCyan else JarvisWarning
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        IconButton(
                            onClick = onOpenHistory,
                            modifier = Modifier.testTag("dashboard_history_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.History,
                                contentDescription = "Conversation History",
                                tint = JarvisTextPrimary
                            )
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("dashboard_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Settings,
                                contentDescription = "Settings",
                                tint = LuminousCyan
                            )
                        }
                    }
                }
            }

            // 2. Offline indicator banner when offline
            if (!isOnline) {
                item {
                    HoloCard(highlightBorder = false, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CloudOff,
                                contentDescription = "Offline mode",
                                tint = JarvisWarning
                            )
                            Text(
                                text = "Offline Mode • Home dashboard, clock, shortcuts, and cached data remain available. Connect to internet for Gemini AI.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextPrimary
                            )
                        }
                    }
                }
            }

            // 3. Greeting & Live Date/Time HUD Card
            item {
                HoloCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = dateText.uppercase(),
                            style = MaterialTheme.typography.labelMedium,
                            color = LuminousCyan
                        )
                        Text(
                            text = timeText,
                            style = MaterialTheme.typography.titleSmall,
                            color = JarvisTextPrimary,
                            modifier = Modifier.testTag("dashboard_live_clock")
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = JarvisTextPrimary,
                        modifier = Modifier.testTag("dashboard_greeting")
                    )
                }
            }

            // 4. Centerpiece Holographic AI Visualizer + Animated Mic Button + Status Pill
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    StatusPill(status = status)

                    JarvisCoreVisualizer(
                        status = status,
                        rmsLevel = rmsLevel,
                        size = 224.dp,
                        onMicClick = onMicPress
                    )

                    if (status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING) {
                        VoiceWaveformBars(
                            active = true,
                            rmsLevel = if (status == AssistantStatus.LISTENING) rmsLevel else 0.55f,
                            accentColor = if (status == AssistantStatus.LISTENING) JarvisSuccess else LuminousCyan
                        )
                    }

                    val hintText = when {
                        status == AssistantStatus.LISTENING && partialTranscript.isNotBlank() ->
                            "\"$partialTranscript\""
                        status == AssistantStatus.LISTENING ->
                            "Listening in ${activeLanguage.englishName}… speak now"
                        status == AssistantStatus.THINKING ->
                            "Processing with Gemini AI…"
                        status == AssistantStatus.SPEAKING ->
                            "Speaking response aloud…"
                        lastReply.isNotBlank() ->
                            lastReply
                        else ->
                            "Tap the holographic core to speak, or open Chat to type."
                    }
                    Text(
                        text = hintText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (status == AssistantStatus.LISTENING) LuminousCyan else JarvisTextSecondary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    // Primary action buttons: Chat, Voice Studio, Stop/Mute
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onOpenChat,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_chat_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = JarvisObsidian
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Chat,
                                contentDescription = "Open AI Chat",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("AI Chat", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = onOpenVoice,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("dashboard_voice_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, LuminousCyan.copy(alpha = 0.7f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Voice Studio",
                                tint = LuminousCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Voice Studio", color = JarvisTextPrimary)
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (status == AssistantStatus.SPEAKING) {
                            OutlinedButton(
                                onClick = onStopSpeaking,
                                shape = RoundedCornerShape(50),
                                border = androidx.compose.foundation.BorderStroke(1.dp, JarvisWarning),
                                modifier = Modifier.testTag("dashboard_stop_speaking_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.StopCircle,
                                    contentDescription = "Stop speaking",
                                    tint = JarvisWarning,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Stop Speaking", color = JarvisWarning)
                            }
                        }

                        OutlinedButton(
                            onClick = onToggleMute,
                            shape = RoundedCornerShape(50),
                            border = androidx.compose.foundation.BorderStroke(1.dp, JarvisSurfaceBorder),
                            modifier = Modifier.testTag("dashboard_mute_button")
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = if (isMuted) "Unmute voice" else "Mute voice",
                                tint = if (isMuted) JarvisWarning else LuminousCyan,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isMuted) "Voice Muted" else "Voice Active",
                                color = JarvisTextPrimary
                            )
                        }
                    }
                }
            }

            // 5. Phone Assistance Shortcuts (Confirmation Gated)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PHONE ASSISTANCE",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousCyan
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(deviceShortcuts) { shortcut ->
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onDeviceShortcutClick(shortcut.target) }
                                    .border(
                                        1.dp,
                                        ElectricBlue.copy(alpha = 0.45f),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .testTag("shortcut_${shortcut.target.name.lowercase()}"),
                                color = JarvisNavyElevated.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = shortcut.icon,
                                        contentDescription = shortcut.label,
                                        tint = LuminousCyan,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = shortcut.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = JarvisTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 6. Quick AI Commands
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "SMART AI CAPABILITIES",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousCyan
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(quickPrompts) { item ->
                            HoloCard(
                                modifier = Modifier
                                    .width(196.dp)
                                    .testTag("quick_prompt_${item.title.lowercase().replace(" ", "_")}"),
                                onClick = { onQuickPromptClick(item.prompt) }
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = item.title,
                                    tint = ElectricBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JarvisTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = JarvisTextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // 7. Upcoming Reminders Preview
            item {
                HoloCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onOpenReminders
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Alarm,
                                contentDescription = "Upcoming reminders",
                                tint = LuminousCyan
                            )
                            Text(
                                text = "UPCOMING REMINDERS",
                                style = MaterialTheme.typography.labelMedium,
                                color = LuminousCyan
                            )
                        }
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    if (upcomingReminders.isEmpty()) {
                        Text(
                            text = "No upcoming reminders. Tap to schedule one or say \"Remind me to…\".",
                            style = MaterialTheme.typography.bodySmall,
                            color = JarvisTextSecondary
                        )
                    } else {
                        val fmt = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }
                        upcomingReminders.forEach { reminder ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = reminder.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = fmt.format(Date(reminder.triggerAtMillis)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminousCyan
                                )
                            }
                        }
                    }
                }
            }

            // 8. Recent Conversation History Preview
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "RECENT CONVERSATIONS",
                            style = MaterialTheme.typography.labelMedium,
                            color = LuminousCyan
                        )
                        Text(
                            text = "View All",
                            style = MaterialTheme.typography.labelLarge,
                            color = ElectricBlue,
                            modifier = Modifier
                                .clickable(onClick = onOpenHistory)
                                .padding(vertical = 4.dp, horizontal = 4.dp)
                        )
                    }

                    if (conversations.isEmpty()) {
                        HoloCard(modifier = Modifier.fillMaxWidth(), onClick = onOpenChat) {
                            Text(
                                text = "No conversations yet. Tap the microphone or open AI Chat to start your first neural session.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextSecondary
                            )
                        }
                    } else {
                        conversations.take(3).forEach { conv ->
                            HoloCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dashboard_recent_conv_${conv.id}"),
                                onClick = { onConversationClick(conv.id) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = JarvisTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = AssistantLanguage.fromCode(conv.languageCode).code.uppercase(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = LuminousCyan,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(JarvisDeepNavy)
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (conv.preview.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = conv.preview,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}
