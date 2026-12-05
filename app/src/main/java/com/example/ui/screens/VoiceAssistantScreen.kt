package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.AssistantLanguage
import com.example.model.AssistantStatus
import com.example.ui.components.HoloCard
import com.example.ui.components.JarvisCoreVisualizer
import com.example.ui.components.StatusPill
import com.example.ui.components.TypingIndicatorDots
import com.example.ui.components.VoiceWaveformBars
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisError
import com.example.ui.theme.JarvisErrorContainer
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSuccess
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisWarning
import com.example.ui.theme.LuminousCyan

@Composable
fun VoiceAssistantScreen(
    status: AssistantStatus,
    rmsLevel: Float,
    partialTranscript: String,
    lastRecognizedText: String,
    streamingReply: String,
    lastAssistantReply: String,
    activeLanguage: AssistantLanguage,
    isMuted: Boolean,
    micPermissionDenied: Boolean,
    voiceError: String?,
    ttsLanguageNote: String?,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onMicPress: () -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleMute: () -> Unit,
    onSendTypedPrompt: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var showTypeInstead by remember { mutableStateOf(false) }
    var typedInput by remember { mutableStateOf("") }
    var copiedFeedback by remember { mutableStateOf(false) }

    val displayedReply = streamingReply.ifBlank { lastAssistantReply }
    val displayedSpeech = if (status == AssistantStatus.LISTENING) {
        partialTranscript
    } else {
        lastRecognizedText.ifBlank { partialTranscript }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("voice_assistant_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "VOICE INTERFACE",
                style = MaterialTheme.typography.headlineLarge,
                color = JarvisTextPrimary
            )
            Text(
                text = "Push-to-talk only • Microphone stays off until you press it",
                style = MaterialTheme.typography.bodySmall,
                color = JarvisTextSecondary,
                textAlign = TextAlign.Center
            )

            // Multilingual Quick Selector (English, Telugu, Hindi)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AssistantLanguage.entries.forEach { lang ->
                    val selected = lang == activeLanguage
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectLanguage(lang) },
                        label = {
                            Text(
                                text = lang.nativeLabel,
                                style = MaterialTheme.typography.labelLarge
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = JarvisObsidian,
                            containerColor = JarvisNavyElevated,
                            labelColor = JarvisTextPrimary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selected,
                            borderColor = JarvisSurfaceBorder,
                            selectedBorderColor = LuminousCyan
                        ),
                        modifier = Modifier.testTag("voice_lang_${lang.code}")
                    )
                }
            }

            StatusPill(status = status)

            // Large animated circular visualizer + interactive mic button
            JarvisCoreVisualizer(
                status = status,
                rmsLevel = rmsLevel,
                size = 240.dp,
                onMicClick = onMicPress
            )

            // Live Waveform
            VoiceWaveformBars(
                active = status == AssistantStatus.LISTENING || status == AssistantStatus.SPEAKING,
                rmsLevel = if (status == AssistantStatus.LISTENING) rmsLevel else 0.55f,
                accentColor = when (status) {
                    AssistantStatus.LISTENING -> JarvisSuccess
                    AssistantStatus.SPEAKING -> LuminousCyan
                    AssistantStatus.THINKING -> JarvisWarning
                    AssistantStatus.READY -> ElectricBlue
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Permission denial or voice service fallback banner
            if (micPermissionDenied) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(JarvisErrorContainer)
                        .border(1.dp, JarvisError.copy(alpha = 0.6f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.MicOff,
                        contentDescription = "Microphone denied",
                        tint = JarvisError
                    )
                    Text(
                        text = "Microphone permission was denied. Tap Type Instead below or grant mic permission in Android Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary
                    )
                }
            }

            if (!voiceError.isNullOrBlank()) {
                HoloCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = voiceError,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisWarning
                    )
                }
            }

            if (!ttsLanguageNote.isNullOrBlank()) {
                HoloCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = ttsLanguageNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextSecondary
                    )
                }
            }

            // Recognized Speech Transcript Card
            HoloCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "RECOGNIZED SPEECH",
                    style = MaterialTheme.typography.labelSmall,
                    color = LuminousCyan
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = displayedSpeech.ifBlank {
                        "Press the microphone and ask anything, request a translation, open an app, or set a reminder."
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (displayedSpeech.isBlank()) JarvisTextMuted else JarvisTextPrimary,
                    modifier = Modifier.testTag("voice_recognized_text")
                )
            }

            // JARVIS Spoken Answer Card
            HoloCard(highlightBorder = displayedReply.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "JARVIS RESPONSE • AI-GENERATED",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricBlue
                    )
                    if (displayedReply.isNotBlank()) {
                        IconButton(
                            onClick = {
                                clipboard.setText(AnnotatedString(displayedReply))
                                copiedFeedback = true
                            },
                            modifier = Modifier.testTag("voice_copy_reply_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ContentCopy,
                                contentDescription = "Copy response",
                                tint = LuminousCyan,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                if (status == AssistantStatus.THINKING && streamingReply.isBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TypingIndicatorDots()
                } else {
                    Text(
                        text = displayedReply.ifBlank { "Awaiting your voice or text command." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (displayedReply.isBlank()) JarvisTextMuted else JarvisTextPrimary,
                        modifier = Modifier.testTag("voice_reply_text")
                    )
                    if (copiedFeedback) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Copied to clipboard",
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisSuccess
                        )
                    }
                }
            }

            // Action Control Bar: Listen / Stop Speaking / Mute / Type Instead
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onMicPress,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("voice_primary_mic_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (status == AssistantStatus.LISTENING) JarvisWarning else ElectricBlue,
                        contentColor = JarvisObsidian
                    )
                ) {
                    Icon(
                        imageVector = if (status == AssistantStatus.LISTENING) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = "Microphone control",
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (status == AssistantStatus.LISTENING) "Stop" else "Speak",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = onStopSpeaking,
                    enabled = status == AssistantStatus.SPEAKING,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_stop_speaking_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (status == AssistantStatus.SPEAKING) JarvisWarning else JarvisSurfaceBorder
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.StopCircle,
                        contentDescription = "Stop speaking",
                        tint = if (status == AssistantStatus.SPEAKING) JarvisWarning else JarvisTextMuted
                    )
                }

                OutlinedButton(
                    onClick = onToggleMute,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_mute_toggle_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, JarvisSurfaceBorder)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                        contentDescription = if (isMuted) "Unmute" else "Mute",
                        tint = if (isMuted) JarvisWarning else LuminousCyan
                    )
                }

                OutlinedButton(
                    onClick = { showTypeInstead = !showTypeInstead },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("voice_type_instead_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.dp,
                        if (showTypeInstead) LuminousCyan else JarvisSurfaceBorder
                    )
                ) {
                    Icon(
                        imageVector = Icons.Filled.Keyboard,
                        contentDescription = "Type instead",
                        tint = LuminousCyan
                    )
                }
            }

            // Type Instead Inline Input
            AnimatedVisibility(visible = showTypeInstead || micPermissionDenied) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = typedInput,
                        onValueChange = { typedInput = it },
                        placeholder = {
                            Text(
                                text = "Type your prompt in ${activeLanguage.englishName}…",
                                color = JarvisTextMuted
                            )
                        },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("voice_type_input"),
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuminousCyan,
                            unfocusedBorderColor = JarvisSurfaceBorder,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisDeepNavy,
                            unfocusedContainerColor = JarvisDeepNavy
                        )
                    )
                    Button(
                        onClick = {
                            val prompt = typedInput.trim()
                            if (prompt.isNotEmpty()) {
                                copiedFeedback = false
                                onSendTypedPrompt(prompt)
                                typedInput = ""
                            }
                        },
                        modifier = Modifier
                            .height(52.dp)
                            .testTag("voice_type_send_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ElectricBlue,
                            contentColor = JarvisObsidian
                        )
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send prompt"
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
