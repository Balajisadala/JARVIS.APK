package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.ReminderItem
import com.example.model.UiState
import com.example.ui.components.HoloCard
import com.example.ui.theme.ElectricBlue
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
import com.example.ui.theme.JarvisWarning
import com.example.ui.theme.LuminousCyan
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemindersScreen(
    remindersState: UiState<List<ReminderItem>>,
    notificationsGranted: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onCreateReminder: (title: String, notes: String, triggerAtMillis: Long) -> Unit,
    onToggleReminder: (ReminderItem) -> Unit,
    onDeleteReminder: (String) -> Unit
) {
    var nowMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var showCreateDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            nowMillis = System.currentTimeMillis()
            delay(1000L)
        }
    }

    val clockText = remember(nowMillis) {
        SimpleDateFormat("EEE, MMM d • HH:mm:ss", Locale.getDefault()).format(Date(nowMillis))
    }
    val itemDateFmt = remember { SimpleDateFormat("EEE, MMM d • HH:mm", Locale.getDefault()) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("reminders_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text(
                    text = "TIME & REMINDERS",
                    style = MaterialTheme.typography.headlineLarge,
                    color = JarvisTextPrimary
                )
                Text(
                    text = clockText.uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = LuminousCyan,
                    modifier = Modifier.testTag("reminders_live_clock")
                )
            }

            if (!notificationsGranted) {
                HoloCard(highlightBorder = true, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.NotificationsActive,
                                contentDescription = "Notification permission",
                                tint = JarvisWarning
                            )
                            Text(
                                text = "Enable Android notifications to receive scheduled reminder alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = JarvisTextPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequestNotificationPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricBlue,
                                contentColor = JarvisObsidian
                            ),
                            modifier = Modifier.testTag("request_notifications_button")
                        ) {
                            Text("Enable")
                        }
                    }
                }
            }

            when (remindersState) {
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
                            text = remindersState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = JarvisError
                        )
                    }
                }

                is UiState.Success -> {
                    val upcoming = remindersState.data.filter { !it.completed }
                    val completed = remindersState.data.filter { it.completed }

                    if (remindersState.data.isEmpty()) {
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
                                        imageVector = Icons.Filled.Alarm,
                                        contentDescription = "No reminders",
                                        tint = LuminousCyan,
                                        modifier = Modifier.size(40.dp)
                                    )
                                    Text(
                                        text = "No scheduled reminders",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = JarvisTextPrimary
                                    )
                                    Text(
                                        text = "Tap + to schedule a reminder, or tell JARVIS \"Remind me to call mom in 20 minutes\".",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = JarvisTextSecondary
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(bottom = 84.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (upcoming.isNotEmpty()) {
                                item {
                                    Text(
                                        text = "UPCOMING (${upcoming.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = LuminousCyan
                                    )
                                }
                                items(upcoming, key = { it.id }) { reminder ->
                                    ReminderRowCard(
                                        reminder = reminder,
                                        formattedTime = itemDateFmt.format(Date(reminder.triggerAtMillis)),
                                        onToggle = { onToggleReminder(reminder) },
                                        onDelete = { onDeleteReminder(reminder.id) }
                                    )
                                }
                            }

                            if (completed.isNotEmpty()) {
                                item {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "COMPLETED (${completed.size})",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = JarvisTextMuted
                                    )
                                }
                                items(completed, key = { it.id }) { reminder ->
                                    ReminderRowCard(
                                        reminder = reminder,
                                        formattedTime = itemDateFmt.format(Date(reminder.triggerAtMillis)),
                                        onToggle = { onToggleReminder(reminder) },
                                        onDelete = { onDeleteReminder(reminder.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = ElectricBlue,
            contentColor = JarvisObsidian,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_reminder_fab")
        ) {
            Icon(imageVector = Icons.Filled.Add, contentDescription = "Create Reminder")
        }
    }

    if (showCreateDialog) {
        var title by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }
        var selectedMinutes by remember { mutableIntStateOf(15) }

        val presets = listOf(
            5 to "+5m",
            15 to "+15m",
            30 to "+30m",
            60 to "+1h",
            180 to "+3h",
            1440 to "+24h"
        )

        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = JarvisNavyPanel,
            titleContentColor = JarvisTextPrimary,
            textContentColor = JarvisTextSecondary,
            title = {
                Text(
                    text = "New Reminder",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it.take(140) },
                        label = { Text("Reminder title") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_title_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuminousCyan,
                            unfocusedBorderColor = JarvisSurfaceBorder,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisDeepNavy,
                            unfocusedContainerColor = JarvisDeepNavy
                        )
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it.take(400) },
                        label = { Text("Notes (optional)") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("reminder_notes_input"),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuminousCyan,
                            unfocusedBorderColor = JarvisSurfaceBorder,
                            focusedTextColor = JarvisTextPrimary,
                            unfocusedTextColor = JarvisTextPrimary,
                            focusedContainerColor = JarvisDeepNavy,
                            unfocusedContainerColor = JarvisDeepNavy
                        )
                    )
                    Text(
                        text = "SCHEDULE IN",
                        style = MaterialTheme.typography.labelSmall,
                        color = LuminousCyan
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        presets.forEach { (mins, label) ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                label = { Text(label) },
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
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (title.isNotBlank()) {
                            val triggerAt = System.currentTimeMillis() + selectedMinutes * 60_000L
                            onCreateReminder(title.trim(), notes.trim(), triggerAt)
                            showCreateDialog = false
                        }
                    },
                    enabled = title.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricBlue,
                        contentColor = JarvisObsidian
                    ),
                    modifier = Modifier.testTag("save_reminder_button")
                ) {
                    Text("Schedule", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showCreateDialog = false },
                    border = BorderStroke(1.dp, JarvisSurfaceBorder)
                ) {
                    Text("Cancel", color = JarvisTextPrimary)
                }
            }
        )
    }
}

@Composable
private fun ReminderRowCard(
    reminder: ReminderItem,
    formattedTime: String,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    HoloCard(
        highlightBorder = !reminder.completed,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_card_${reminder.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onToggle,
                modifier = Modifier.testTag("toggle_reminder_${reminder.id}")
            ) {
                Icon(
                    imageVector = if (reminder.completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (reminder.completed) "Mark incomplete" else "Mark completed",
                    tint = if (reminder.completed) JarvisSuccess else LuminousCyan
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (reminder.completed) JarvisTextMuted else JarvisTextPrimary,
                    textDecoration = if (reminder.completed) TextDecoration.LineThrough else TextDecoration.None
                )
                if (reminder.notes.isNotBlank()) {
                    Text(
                        text = reminder.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = JarvisTextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formattedTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reminder.completed) JarvisTextMuted else ElectricBlue
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_reminder_${reminder.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "Delete reminder",
                    tint = JarvisError
                )
            }
        }
    }
}
