package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AssistantLanguage
import com.example.model.Conversation
import com.example.model.UiState
import com.example.ui.components.HoloCard
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.JarvisDeepNavy
import com.example.ui.theme.JarvisError
import com.example.ui.theme.JarvisNavyElevated
import com.example.ui.theme.JarvisNavyPanel
import com.example.ui.theme.JarvisObsidian
import com.example.ui.theme.JarvisSurfaceBorder
import com.example.ui.theme.JarvisTextMuted
import com.example.ui.theme.JarvisTextPrimary
import com.example.ui.theme.JarvisTextSecondary
import com.example.ui.theme.LuminousCyan
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    conversationsState: UiState<List<Conversation>>,
    onSelectConversation: (String) -> Unit,
    onDeleteConversation: (String) -> Unit,
    onClearAll: () -> Unit,
    onNewChat: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var filterLanguage by remember { mutableStateOf<AssistantLanguage?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("MMM d • HH:mm", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("history_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "CONVERSATION ARCHIVE",
                        style = MaterialTheme.typography.headlineLarge,
                        color = JarvisTextPrimary
                    )
                    Text(
                        text = "Synced securely to Cloud Firestore",
                        style = MaterialTheme.typography.bodySmall,
                        color = LuminousCyan
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onNewChat,
                        modifier = Modifier.testTag("history_new_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddComment,
                            contentDescription = "New conversation",
                            tint = LuminousCyan
                        )
                    }
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("history_clear_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteForever,
                            contentDescription = "Clear all history",
                            tint = JarvisError
                        )
                    }
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search sessions…", color = JarvisTextMuted) },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = "Search",
                        tint = LuminousCyan
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input"),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = LuminousCyan,
                    unfocusedBorderColor = JarvisSurfaceBorder,
                    focusedTextColor = JarvisTextPrimary,
                    unfocusedTextColor = JarvisTextPrimary,
                    focusedContainerColor = JarvisDeepNavy,
                    unfocusedContainerColor = JarvisDeepNavy
                )
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = filterLanguage == null,
                    onClick = { filterLanguage = null },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ElectricBlue,
                        selectedLabelColor = JarvisObsidian,
                        containerColor = JarvisNavyElevated,
                        labelColor = JarvisTextPrimary
                    )
                )
                AssistantLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = filterLanguage == lang,
                        onClick = { filterLanguage = if (filterLanguage == lang) null else lang },
                        label = { Text(lang.nativeLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ElectricBlue,
                            selectedLabelColor = JarvisObsidian,
                            containerColor = JarvisNavyElevated,
                            labelColor = JarvisTextPrimary
                        )
                    )
                }
            }

            when (conversationsState) {
                is UiState.Loading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = LuminousCyan)
                    }
                }

                is UiState.Error -> {
                    HoloCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = conversationsState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisError
                        )
                    }
                }

                is UiState.Success -> {
                    val filtered = conversationsState.data.filter { conv ->
                        val matchesLang = filterLanguage == null ||
                            conv.languageCode.equals(filterLanguage!!.code, ignoreCase = true)
                        val matchesQuery = searchQuery.isBlank() ||
                            conv.title.contains(searchQuery, ignoreCase = true) ||
                            conv.preview.contains(searchQuery, ignoreCase = true)
                        matchesLang && matchesQuery
                    }

                    if (filtered.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            HoloCard(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Forum,
                                        contentDescription = "No conversations",
                                        tint = LuminousCyan,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "No conversations found",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = JarvisTextPrimary
                                    )
                                    Text(
                                        text = "Start a voice or text session and JARVIS will save it here automatically.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisTextSecondary
                                    )
                                    Button(
                                        onClick = onNewChat,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricBlue,
                                            contentColor = JarvisObsidian
                                        )
                                    ) {
                                        Text("Start New Chat")
                                    }
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { conv ->
                                val updatedDate = conv.updatedAt?.toDate() ?: conv.createdAt?.toDate() ?: Date()
                                HoloCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("history_item_${conv.id}"),
                                    onClick = { onSelectConversation(conv.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    text = conv.title,
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = JarvisTextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )
                                                Text(
                                                    text = AssistantLanguage.fromCode(conv.languageCode).code.uppercase(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = LuminousCyan,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(JarvisDeepNavy)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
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
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "${dateFormatter.format(updatedDate)} • ${conv.messageCount} messages",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = JarvisTextMuted
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                        IconButton(
                                            onClick = { onDeleteConversation(conv.id) },
                                            modifier = Modifier.testTag("delete_conv_${conv.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "Delete conversation",
                                                tint = JarvisError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            containerColor = JarvisNavyPanel,
            titleContentColor = JarvisTextPrimary,
            textContentColor = JarvisTextSecondary,
            title = { Text("Clear All Conversation History?") },
            text = { Text("This permanently deletes all synced conversations from your account.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearDialog = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = JarvisError,
                        contentColor = JarvisObsidian
                    ),
                    modifier = Modifier.testTag("confirm_clear_history_button")
                ) {
                    Text("Delete All")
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
