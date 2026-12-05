package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.StopCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AssistantLanguage
import com.example.model.AssistantStatus
import com.example.model.ChatMessage
import com.example.model.UiState
import com.example.ui.components.HoloCard
import com.example.ui.components.TypingIndicatorDots
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisAiBubble
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisError
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisNavyPanel
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSuccess
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.JarvisUserBubble
import com.example.ui.theme.JarvisWarning
import com.example.ui.theme.LuminousCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ChatScreen(
    messagesState: UiState<List<ChatMessage>>,
    status: AssistantStatus,
    streamingReply: String,
    partialTranscript: String,
    activeLanguage: AssistantLanguage,
    isOnline: Boolean,
    onSendMessage: (String) -> Unit,
    onMicPress: () -> Unit,
    onSpeakMessage: (ChatMessage) -> Unit,
    onStopSpeaking: () -> Unit,
    onNewConversation: () -> Unit,
    onClearConversation: () -> Unit,
    onOpenHistory: () -> Unit,
    errorMessage: String? = null,
    onDismissError: () -> Unit = {}
) {
    val clipboard = LocalClipboardManager.current
    var inputText by remember { mutableStateOf("") }
    var copiedMessageId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()

    LaunchedEffect(messages.size, streamingReply.length) {
        val total = messages.size + if (streamingReply.isNotBlank() || status == AssistantStatus.THINKING) 1 else 0
        if (total > 0) {
            listState.animateScrollToItem(total - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Top Chat Action Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JarvisDeepNavy.copy(alpha = 0.85f))
                    .border(
                        width = 0.5.dp,
                        color = JarvisSurfaceBorder
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "JARVIS CHAT",
                        style = MaterialTheme.typography.titleSmall,
                        color = JarvisTextPrimary
                    )
                    Text(
                        text = "${activeLanguage.nativeLabel} • Gemini AI Logic",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (status == AssistantStatus.SPEAKING) {
                        IconButton(
                            onClick = onStopSpeaking,
                            modifier = Modifier.testTag("chat_stop_speaking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.StopCircle,
                                contentDescription = "Stop speaking",
                                tint = JarvisWarning
                            )
                        }
                    }
                    IconButton(
                        onClick = onNewConversation,
                        modifier = Modifier.testTag("chat_new_conversation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddComment,
                            contentDescription = "New conversation",
                            tint = LuminousCyan
                        )
                    }
                    IconButton(
                        onClick = onClearConversation,
                        modifier = Modifier.testTag("chat_clear_conversation_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear conversation",
                            tint = JarvisTextSecondary
                        )
                    }
                    IconButton(
                        onClick = onOpenHistory,
                        modifier = Modifier.testTag("chat_history_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = "Chat history",
                            tint = JarvisTextPrimary
                        )
                    }
                }
            }

            // Transparency badge distinguishing AI-generated answers from live internet data
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JarvisNavyPanel.copy(alpha = 0.7f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Info,
                    contentDescription = "AI transparency notice",
                    tint = LuminousCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = if (isOnline) {
                        "AI-Generated Responses • Not verified against live real-time web feeds"
                    } else {
                        "Offline • Viewing cached messages. Reconnect to send new Gemini queries."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isOnline) JarvisTextSecondary else JarvisWarning
                )
            }

            if (!errorMessage.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(JarvisError.copy(alpha = 0.14f))
                        .border(1.dp, JarvisError.copy(alpha = 0.7f), RoundedCornerShape(14.dp))
                        .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp)
                        .testTag("chat_error_banner"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = "AI error",
                        tint = JarvisError,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismissError,
                        modifier = Modifier.testTag("chat_error_dismiss_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Dismiss error",
                            tint = JarvisTextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Message Feed
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (messages.isEmpty() && status != AssistantStatus.THINKING && streamingReply.isBlank()) {
                    item {
                        HoloCard(
                            highlightBorder = true,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = "JARVIS ready",
                                    tint = LuminousCyan
                                )
                                Text(
                                    text = "Start a Multilingual Session",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = JarvisTextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Ask questions, translate between English, Telugu (తెలుగు), and Hindi (हिन्दी), summarize text, brainstorm ideas, or say \"Open calculator\" or \"Remind me to…\".",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextSecondary
                            )
                        }
                    }
                }

                items(messages, key = { it.id.ifBlank { "${it.role}_${it.text.hashCode()}" } }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        copied = copiedMessageId == msg.id,
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            copiedMessageId = msg.id
                        },
                        onSpeak = { onSpeakMessage(msg) }
                    )
                }

                // Live streaming or thinking indicator
                if (status == AssistantStatus.THINKING || streamingReply.isNotBlank()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth(0.9f)
                                .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                                .background(JarvisAiBubble)
                                .border(
                                    1.dp,
                                    Brush.linearGradient(listOf(LuminousCyan, ElectricBlue)),
                                    RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
                                )
                                .padding(14.dp)
                                .testTag("chat_streaming_bubble")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "JARVIS AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = LuminousCyan,
                                    fontWeight = FontWeight.Bold
                                )
                                TypingIndicatorDots()
                            }
                            if (streamingReply.isNotBlank()) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = streamingReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = JarvisTextPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Live speech recognition indicator strip when mic active
            if (status == AssistantStatus.LISTENING) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(JarvisNavyElevated)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(JarvisSuccess)
                    )
                    Text(
                        text = partialTranscript.ifBlank { "Listening in ${activeLanguage.englishName}…" },
                        style = MaterialTheme.typography.bodySmall,
                        color = LuminousCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Bottom Input Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(JarvisDeepNavy.copy(alpha = 0.94f))
                    .border(0.5.dp, JarvisSurfaceBorder)
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    onClick = onMicPress,
                    shape = CircleShape,
                    color = if (status == AssistantStatus.LISTENING) JarvisWarning else JarvisNavyElevated,
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        if (status == AssistantStatus.LISTENING) JarvisWarning else LuminousCyan.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_mic_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (status == AssistantStatus.LISTENING) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = if (status == AssistantStatus.LISTENING) "Stop voice input" else "Voice input",
                            tint = if (status == AssistantStatus.LISTENING) JarvisObsidian else LuminousCyan
                        )
                    }
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Ask JARVIS in EN / తెలుగు / हिन्दी…",
                            color = JarvisTextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    maxLines = 4,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_message_input"),
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = LuminousCyan,
                        unfocusedBorderColor = JarvisSurfaceBorder,
                        focusedTextColor = JarvisTextPrimary,
                        unfocusedTextColor = JarvisTextPrimary,
                        focusedContainerColor = JarvisObsidian,
                        unfocusedContainerColor = JarvisObsidian
                    )
                )

                val canSend = inputText.isNotBlank() && status != AssistantStatus.THINKING
                Surface(
                    onClick = {
                        val payload = inputText.trim()
                        if (payload.isNotEmpty()) {
                            onSendMessage(payload)
                            inputText = ""
                        }
                    },
                    enabled = canSend,
                    shape = CircleShape,
                    color = if (canSend) ElectricBlue else JarvisNavyElevated,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("chat_send_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Send message",
                            tint = if (canSend) JarvisObsidian else JarvisTextMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessage,
    copied: Boolean,
    onCopy: () -> Unit,
    onSpeak: () -> Unit
) {
    val isUser = message.role == ChatMessage.ROLE_USER
    val timeLabel = remember(message.createdAt) {
        val date = message.createdAt?.toDate() ?: Date()
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(date)
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        val shape = if (isUser) {
            RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        } else {
            RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
        }
        val borderColor = if (isUser) ElectricBlue.copy(alpha = 0.65f) else LuminousCyan.copy(alpha = 0.45f)

        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth(if (isUser) 0.85f else 0.92f)
                .clip(shape)
                .background(if (isUser) JarvisUserBubble else JarvisAiBubble)
                .border(1.dp, borderColor, shape)
                .padding(14.dp)
                .testTag("chat_bubble_${message.role}")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isUser) "YOU" else "JARVIS AI • AI-GENERATED",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isUser) ElectricBlue else LuminousCyan,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = JarvisTextMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = JarvisTextPrimary
            )

            if (!isUser) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("copy_msg_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copy response",
                            tint = if (copied) JarvisSuccess else JarvisTextSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    IconButton(
                        onClick = onSpeak,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("speak_msg_${message.id}")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = "Read response aloud",
                            tint = LuminousCyan,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    if (copied) {
                        Text(
                            text = "Copied",
                            style = MaterialTheme.typography.labelSmall,
                            color = JarvisSuccess
                        )
                    }
                }
            }
        }
    }
}
