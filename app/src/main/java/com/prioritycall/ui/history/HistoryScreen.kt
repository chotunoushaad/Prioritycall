package com.prioritycall.ui.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PhoneMissed
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prioritycall.data.db.entity.CallEventEntity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun HistoryScreen(vm: HistoryViewModel = viewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text  = "Priority Inbox",
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text  = "${state.totalCount} call ${if (state.totalCount == 1) "event" else "events"}",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
        )
        Spacer(modifier = Modifier.height(12.dp))
        
        androidx.compose.foundation.lazy.LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(listOf("All", "Trusted", "Unknown", "Auto Answered", "Missed", "Declined", "Priority")) { filter ->
                FilterChip(
                    selected = state.currentFilter == filter,
                    onClick = { vm.setFilter(filter) },
                    label = { Text(filter) }
                )
            }
        }
        Spacer(modifier = Modifier.height(8.dp))

        if (state.groups.isEmpty()) {
            EmptyInbox()
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                state.groups.forEach { (label, events) ->
                    item(key = "header_$label") {
                        PriorityGroupHeader(label = label)
                    }
                    items(events, key = { it.id }) { event ->
                        CallEventRow(event = event)
                    }
                    item(key = "spacer_$label") { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────

@Composable
private fun PriorityGroupHeader(label: String) {
    Row(
        modifier          = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(groupColor(label), RoundedCornerShape(4.dp))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text  = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
            color = groupColor(label)
        )
    }
}

@Composable
private fun CallEventRow(event: CallEventEntity) {
    val answered = event.result == "AUTO_ANSWERED"

    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier          = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (answered) Icons.Filled.CheckCircle else Icons.Filled.PhoneMissed,
                contentDescription = null,
                tint     = if (answered) Color(0xFF388E3C) else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = event.contactName ?: "Unknown",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text  = resultLabel(event.result),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                if (event.duration != null) {
                    Text(
                        text  = "Duration: ${formatDuration(event.duration)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                    )
                }
            }
            Text(
                text  = formatTime(event.incomingTimestamp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
            )
        }
    }
}

@Composable
private fun EmptyInbox() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Phone,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint     = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text  = "No call history yet",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text  = "Events appear here after trusted contacts call",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun groupColor(label: String): Color = when (label) {
    "Critical" -> Color(0xFFD32F2F)
    "High"     -> Color(0xFFE65100)
    "Normal"   -> Color(0xFF1565C0)
    "Low"      -> Color(0xFF388E3C)
    else       -> Color(0xFF757575)
}

private fun resultLabel(result: String): String = when (result) {
    "AUTO_ANSWERED"                     -> "Auto-answered"
    "NOT_ANSWERED_ACTIVE_CALL"          -> "Active call — not answered"
    "NOT_ANSWERED_LOCK_BUSY"            -> "Answer in progress — skipped"
    "NOT_ANSWERED_OUTSIDE_SCHEDULE"     -> "Outside schedule window"
    "NOT_ANSWERED_CONTACT_DISABLED"     -> "Contact auto-answer disabled"
    "NOT_ANSWERED_HUNG_UP_DURING_DELAY" -> "Caller hung up before answer"
    "NOT_ANSWERED_PERMISSION_REVOKED"   -> "Permission revoked"
    "MANUALLY_HANDLED"                  -> "Handled normally"
    else                                -> result
}

private val timeFmt = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
private fun formatTime(ts: Long): String = timeFmt.format(Date(ts))

private fun formatDuration(millis: Long): String {
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis)
    val seconds = TimeUnit.MILLISECONDS.toSeconds(millis) % 60
    return if (minutes > 0) "${minutes}m ${seconds}s" else "${seconds}s"
}
