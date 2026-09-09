package com.prioritycall.ui.settings

import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel

@Composable
fun SettingsScreen(vm: SettingsViewModel = viewModel()) {
    val state   by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scroll  = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text  = "Settings",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ── Permissions status ────────────────────────────────────────────────
        SectionHeader("System Status")
        PermissionRow(
            label   = "Default Phone Role (ROLE_DIALER)",
            granted = state.isDialerRoleHeld,
            onFix   = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", context.packageName, null)))
            }
        )
        PermissionRow(
            label   = "Answer Phone Calls Permission",
            granted = state.hasAnswerCallsPermission,
            onFix   = {
                context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                    .setData(Uri.fromParts("package", context.packageName, null)))
            }
        )

        Spacer(modifier = Modifier.height(20.dp))

        // ── Answer delay ──────────────────────────────────────────────────────
        SectionHeader("Answer Delay (Default)")
        SettingsCard {
            Column {
                Text(
                    "Default delay: ${state.config.defaultDelay}s",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Applied when a trusted contact has no individual delay set.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Slider(
                    value         = state.config.defaultDelay.toFloat(),
                    onValueChange = { vm.setDefaultDelay(it.toInt()) },
                    valueRange    = 0f..15f,
                    steps         = 14
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Schedule ──────────────────────────────────────────────────────────
        SectionHeader("Schedule Window")
        SettingsCard {
            Column {
                Row(
                    modifier              = Modifier.fillMaxWidth(),
                    verticalAlignment     = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Schedule, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text("Enable schedule", style = MaterialTheme.typography.bodyMedium)
                    }
                    Switch(
                        checked         = state.config.scheduleEnabled,
                        onCheckedChange = { vm.setScheduleEnabled(it) }
                    )
                }

                if (state.config.scheduleEnabled) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "Auto-answer only within this time window. Overnight windows (e.g. 23:00–08:00) are supported.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        TimePickerField(
                            label   = "Start",
                            value   = state.config.scheduleStart ?: "22:00",
                            modifier = Modifier.weight(1f),
                            onPick  = { vm.setScheduleStart(it) }
                        )
                        TimePickerField(
                            label   = "End",
                            value   = state.config.scheduleEnd ?: "08:00",
                            modifier = Modifier.weight(1f),
                            onPick  = { vm.setScheduleEnd(it) }
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Active Days", style = MaterialTheme.typography.bodyMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    
                    val selectedDays = state.config.daysOfWeek?.split(",")?.map { it.trim().uppercase() } ?: emptyList()
                    val days = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
                    
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(days.size) { index ->
                            val day = days[index]
                            val isSelected = selectedDays.isEmpty() || selectedDays.contains(day)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    val newDays = if (selectedDays.isEmpty()) days.toMutableList() else selectedDays.toMutableList()
                                    if (isSelected && newDays.size > 1) {
                                        newDays.remove(day)
                                    } else if (!isSelected) {
                                        newDays.add(day)
                                    }
                                    vm.setDaysOfWeek(newDays.joinToString(","))
                                },
                                label = { Text(day.take(3)) }
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Temporary session ─────────────────────────────────────────────────
        SectionHeader("Temporary Session (Test 10)")
        SettingsCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Timer, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Session duration", style = MaterialTheme.typography.bodyMedium)
                }
                Text(
                    "Auto-answer will automatically deactivate after this period.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(12.dp))
                SessionDuration.entries.forEach { option ->
                    val selected = when {
                        option == SessionDuration.PERMANENT && state.config.sessionExpiry == null -> true
                        option == SessionDuration.PERMANENT -> false
                        else -> false // active session shown as "custom" — not reselecting
                    }
                    Row(
                        modifier          = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected,
                            onClick  = { vm.setSessionDuration(option) }
                        )
                        Text(option.label, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Default caller behavior ───────────────────────────────────────────
        SectionHeader("Default Caller Behavior")
        SettingsCard {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    RadioButton(
                        selected = state.config.unknownCallerBehavior == "RING",
                        onClick = { vm.setUnknownCallerBehavior("RING") }
                    )
                    Text("Manually Handled (Always Ring)", style = MaterialTheme.typography.bodyMedium)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    RadioButton(
                        selected = state.config.unknownCallerBehavior == "REJECT",
                        onClick = { vm.setUnknownCallerBehavior("REJECT") }
                    )
                    Text("Reject (Auto-Hangup)", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        
        Spacer(modifier = Modifier.height(20.dp))

        // ── Notification Preferences ───────────────────────────────────────────
        SectionHeader("Notification Preferences")
        SettingsCard {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Text("Notify on Auto-Answer", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                Switch(
                    checked = state.config.notifyOnAutoAnswer,
                    onCheckedChange = { vm.setNotifyOnAutoAnswer(it) }
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // ── Privacy ───────────────────────────────────────────────────────────
        SectionHeader("Privacy & Security")
        SettingsCard {
            Column {
                Text("Local Processing Only", style = MaterialTheme.typography.bodyMedium)
                Text("All decisions and phone number matching happen entirely on-device.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(8.dp))
                Text("Data Retention", style = MaterialTheme.typography.bodyMedium)
                Text("History is kept on device until you uninstall.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(16.dp))
                OutlinedButton(
                    onClick = { vm.clearHistory() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear Call History")
                }
            }
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun SectionHeader(title: String) {
    Text(
        text     = title,
        style    = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color    = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 8.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun PermissionRow(label: String, granted: Boolean, onFix: () -> Unit) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = if (granted) Icons.Filled.CheckCircle else Icons.Filled.Error,
            contentDescription = null,
            tint     = if (granted) Color(0xFF388E3C) else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text     = label,
            style    = MaterialTheme.typography.bodySmall,
            modifier = Modifier.weight(1f)
        )
        if (!granted) {
            TextButton(onClick = onFix, contentPadding = PaddingValues(4.dp)) {
                Text("Fix", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
private fun TimePickerField(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit
) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            val parts = value.split(":").mapNotNull { it.toIntOrNull() }
            val hour  = parts.getOrElse(0) { 0 }
            val min   = parts.getOrElse(1) { 0 }
            TimePickerDialog(context, { _, h, m ->
                onPick("%02d:%02d".format(h, m))
            }, hour, min, true).show()
        },
        modifier = modifier
    ) {
        Text("$label: $value", style = MaterialTheme.typography.bodySmall)
    }
}
