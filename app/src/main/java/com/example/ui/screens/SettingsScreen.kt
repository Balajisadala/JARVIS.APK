package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.model.AssistantLanguage
import com.example.model.AssistantSettings
import com.example.model.VoiceOption
import com.example.ui.components.HoloCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisError
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisNavyPanel
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.LuminousCyan
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: AssistantSettings,
    availableVoices: List<VoiceOption>,
    userEmail: String?,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onSelectVoice: (String) -> Unit,
    onTestVoice: () -> Unit,
    onSpeechSpeedChange: (Float) -> Unit,
    onSpeechVolumeChange: (Float) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onMuteChange: () -> Unit,
    onHighContrastChange: (Boolean) -> Unit,
    onCloudSyncChange: (Boolean) -> Unit,
    onClearChatHistory: () -> Unit,
    onSignOut: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column {
                Text(
                    text = "SYSTEM SETTINGS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = JarvisTextPrimary
                )
                Text(
                    text = "Language, Voice Synthesis, Theme & Privacy Controls",
                    style = MaterialTheme.typography.bodySmall,
                    color = LuminousCyan
                )
            }

            // 1. Language Selection
            HoloCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Filled.Language, "LANGUAGE (EN / TE / HI)")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "JARVIS responds automatically in the language you speak or type, and uses your selection below for speech recognition and voice defaults.",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextSecondary
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistantLanguage.entries.forEach { lang ->
                        val selected = settings.language == lang
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectLanguage(lang) },
                            label = { Text(lang.nativeLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = JarvisObsidian,
                                containerColor = JarvisNavyElevated,
                                labelColor = JarvisTextPrimary
                            ),
                            modifier = Modifier.testTag("settings_lang_${lang.code}")
                        )
                    }
                }
            }

            // 2. Voice Selection, Speed & Volume Controls
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeader(Icons.Filled.RecordVoiceOver, "VOICE & AUDIO SYNTHESIS")
                    OutlinedButton(
                        onClick = onTestVoice,
                        border = BorderStroke(1.dp, LuminousCyan.copy(alpha = 0.7f)),
                        modifier = Modifier.testTag("settings_test_voice_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Test voice",
                            tint = LuminousCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Test", color = JarvisTextPrimary)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Speech Speed Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speech Speed", style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
                    Text(
                        text = "${((settings.speechSpeed * 10).roundToInt() / 10f)}x",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousCyan
                    )
                }
                Slider(
                    value = settings.speechSpeed,
                    onValueChange = onSpeechSpeedChange,
                    valueRange = 0.5f..2.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = LuminousCyan,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = JarvisSurfaceBorder
                    ),
                    modifier = Modifier.testTag("settings_speed_slider")
                )

                // Speech Volume Slider
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Speech Volume", style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
                    Text(
                        text = "${(settings.speechVolume * 100).roundToInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = LuminousCyan
                    )
                }
                Slider(
                    value = settings.speechVolume,
                    onValueChange = onSpeechVolumeChange,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = LuminousCyan,
                        activeTrackColor = ElectricBlue,
                        inactiveTrackColor = JarvisSurfaceBorder
                    ),
                    modifier = Modifier.testTag("settings_volume_slider")
                )

                SettingToggleRow(
                    title = "Auto-Speak AI Replies",
                    subtitle = "Automatically read assistant answers aloud",
                    checked = settings.autoSpeakReplies,
                    onCheckedChange = onAutoSpeakChange,
                    tag = "settings_autospeak_switch"
                )

                SettingToggleRow(
                    title = "Mute Voice Output",
                    subtitle = "Silence Text-to-Speech until unmuted",
                    checked = settings.muted,
                    onCheckedChange = { onMuteChange() },
                    tag = "settings_mute_switch"
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "VOICE SELECTION (${settings.language.englishName.uppercase()})",
                    style = MaterialTheme.typography.labelSmall,
                    color = LuminousCyan
                )
                Spacer(modifier = Modifier.height(6.dp))

                val matchingVoices = remember(availableVoices, settings.language) {
                    val langMatches = availableVoices.filter {
                        it.languageTag.startsWith(settings.language.code, ignoreCase = true)
                    }
                    langMatches.ifEmpty { availableVoices }.take(6)
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = settings.selectedVoiceName.isBlank(),
                        onClick = { onSelectVoice("") },
                        label = { Text("System Default") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = JarvisObsidian,
                            containerColor = JarvisNavyElevated,
                            labelColor = JarvisTextPrimary
                        )
                    )
                    matchingVoices.forEach { voice ->
                        FilterChip(
                            selected = settings.selectedVoiceName == voice.name,
                            onClick = { onSelectVoice(voice.name) },
                            label = { Text(voice.displayLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ElectricBlue,
                                selectedLabelColor = JarvisObsidian,
                                containerColor = JarvisNavyElevated,
                                labelColor = JarvisTextPrimary
                            )
                        )
                    }
                }
            }

            // 3. Dark Futuristic Theme Controls
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Filled.Palette, "FUTURISTIC THEME")
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Deep Obsidian Holographic Contrast",
                    subtitle = "Pure obsidian black backdrop with electric blue & cyan glow",
                    checked = settings.highContrastGlow,
                    onCheckedChange = onHighContrastChange,
                    tag = "settings_theme_switch"
                )
            }

            // 4. Account, Cloud Sync & History Control
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Filled.CloudSync, "ACCOUNT & CHAT HISTORY")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Signed in as: ${userEmail ?: "Google Account"}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = JarvisTextPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingToggleRow(
                    title = "Cloud Firestore Synchronization",
                    subtitle = "Keep conversations & reminders synced to your private user space",
                    checked = settings.cloudSyncEnabled,
                    onCheckedChange = onCloudSyncChange,
                    tag = "settings_sync_switch"
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_clear_history_button"),
                        border = BorderStroke(1.dp, JarvisError.copy(alpha = 0.7f)),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = "Clear history",
                            tint = JarvisError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Clear History", color = JarvisError)
                    }

                    Button(
                        onClick = onSignOut,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_sign_out_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = JarvisNavyElevated,
                            contentColor = JarvisTextPrimary
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = "Sign out",
                            tint = LuminousCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Sign Out")
                    }
                }
            }

            // 5. Privacy & Security Information
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Filled.PrivacyTip, "PRIVACY & SECURITY")
                Spacer(modifier = Modifier.height(8.dp))
                val privacyPoints = listOf(
                    "Zero hardcoded API keys: Gemini AI requests route through Firebase AI Logic with Firebase App Check attestation.",
                    "Explicit press-to-listen voice capture: Microphone activates only when you tap Speak; zero background listening.",
                    "Confirmation before device actions: Launching Calculator, Settings, or installed apps always requires your approval.",
                    "User-isolated cloud data: Conversations and reminders are restricted strictly to your authenticated Google UID."
                )
                privacyPoints.forEach { point ->
                    Text(
                        text = "• $point",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextSecondary,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }

            // 6. App Information
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                SectionHeader(Icons.Filled.Info, "APP INFORMATION")
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "JARVIS AI • Version ${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleMedium,
                    color = JarvisTextPrimary
                )
                Text(
                    text = "Engine: Gemini via Firebase AI Logic • App Check: ${com.example.firebase.AppCheckStatus.activeProviderLabel} • Languages: English, Telugu (తెలుగు), Hindi (हिन्दी).",
                    style = MaterialTheme.typography.bodySmall,
                    color = JarvisTextMuted
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = JarvisNavyPanel,
            titleContentColor = JarvisTextPrimary,
            textContentColor = JarvisTextSecondary,
            title = { Text("Clear Chat History?") },
            text = { Text("All saved conversations and messages will be permanently removed from your account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearChatHistory()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisError,
                        contentColor = JarvisObsidian
                    )
                ) {
                    Text("Clear All", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showClearDialog = false },
                    border = BorderStroke(1.dp, JarvisSurfaceBorder)
                ) {
                    Text("Cancel", color = JarvisTextPrimary)
                }
            }
        )
    }
}

@Composable
private fun SectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = LuminousCyan,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = LuminousCyan,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    tag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.bodyMedium, color = JarvisTextPrimary)
            Text(text = subtitle, style = MaterialTheme.typography.bodySmall, color = JarvisTextSecondary)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = JarvisObsidian,
                checkedTrackColor = LuminousCyan,
                uncheckedThumbColor = JarvisTextSecondary,
                uncheckedTrackColor = JarvisNavyElevated
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
