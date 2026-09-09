@file:OptIn(ExperimentalMaterial3Api::class)
package com.prioritycall.ui.trusted

import android.Manifest
import android.content.Intent
import android.provider.ContactsContract
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.filled.Edit
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.prioritycall.data.db.entity.TrustedContactEntity
import com.prioritycall.domain.Priority

// ─── Drag state ───────────────────────────────────────────────────────────────

/**
 * Ephemeral in-composition drag state — tracks which item is being dragged and
 * the accumulated vertical offset.  Resets to null when the finger is lifted.
 */
private class DragState {
    var draggedIndex  by mutableStateOf<Int?>(null)
    var dragOffsetY   by mutableStateOf(0f)
    var targetIndex   by mutableStateOf<Int?>(null)
}

// ─── Screen ───────────────────────────────────────────────────────────────────

@Composable
fun TrustedScreen(vm: TrustedViewModel = viewModel()) {
    val contacts by vm.contacts.collectAsStateWithLifecycle()
    val context  = LocalContext.current

    // Pending add state — shown in the "configure contact" dialog
    var editingContact by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.prioritycall.data.db.entity.TrustedContactEntity?>(null) }
    var pendingAdd by remember {
        mutableStateOf<Triple<String, String, String>?>(null) // name, number, lookupKey
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* on denial, just do nothing */ }

    val pickLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        result.data?.data?.let { uri ->
            vm.resolvePickedContact(uri, context.contentResolver) { name, number, lookupKey ->
                pendingAdd = Triple(name, number, lookupKey)
            }
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    permLauncher.launch(Manifest.permission.READ_CONTACTS)
                    pickLauncher.launch(
                        Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    )
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add trusted contact", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text  = "Trusted Contacts",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text  = "${contacts.size} contact${if (contacts.size != 1) "s" else ""}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.55f)
            )
            if (contacts.size > 1) {
                Text(
                    text  = "Long-press and drag to reorder",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))

            if (contacts.isEmpty()) {
                EmptyState()
            } else {
                ReorderableContactList(
                    contacts = contacts,
                    onDelete = { vm.removeContact(it) },
                    onToggle = { vm.toggleEnabled(it) },
                    onPriorityChange = { contact, p -> vm.setPriority(contact, p) },
                    onReordered = { reordered -> vm.persistOrder(reordered) },
                    onEdit = { editingContact = it }
                )
            }
        }
    }

    editingContact?.let { contact ->
        EditContactDialog(
            contact = contact,
            onDismiss = { editingContact = null },
            onSave = { 
                vm.updateContact(it)
                editingContact = null 
            }
        )
    }
    
    pendingAdd?.let { (name, number, lookupKey) ->
        AddContactDialog(
            name      = name,
            number    = number,
            onDismiss = { pendingAdd = null },
            onConfirm = { priority, delay ->
                vm.addContact(name, number, lookupKey, priority, delay)
                pendingAdd = null
            }
        )
    }
}

// ─── Reorderable list ─────────────────────────────────────────────────────────

/**
 * A LazyColumn with long-press-drag-to-reorder support built from Compose
 * Foundation gestures — no third-party library required.
 *
 * HOW IT WORKS:
 *  1. Long-press on a drag handle sets [DragState.draggedIndex].
 *  2. Drag offset accumulates in [DragState.dragOffsetY].
 *  3. Item height is estimated as a fixed constant (ITEM_HEIGHT_PX); this is
 *     acceptable for uniform-height cards and avoids needing layout coordinates.
 *  4. [DragState.targetIndex] = clamp(draggedIndex + offset/height, 0, size-1).
 *  5. On finger-up (onDragEnd), the list is reordered in memory and
 *     [onReordered] is called to persist the new priority order to Room.
 */
@Composable
private fun ReorderableContactList(
    contacts: List<TrustedContactEntity>,
    onDelete: (TrustedContactEntity) -> Unit,
    onToggle: (TrustedContactEntity) -> Unit,
    onPriorityChange: (TrustedContactEntity, Priority) -> Unit,
    onReordered: (List<TrustedContactEntity>) -> Unit,
    onEdit: (TrustedContactEntity) -> Unit
) {
    // ITEM_HEIGHT_PX: estimated height of one ContactCard row in pixels.
    // 80 dp is a reasonable estimate for the card + spacer. Reorder threshold
    // = 0.5 * item height, so crossing the midpoint of the next card triggers a swap.
    val itemHeightDp = 80.dp

    val dragState = remember { DragState() }
    // Working copy — mutated during drag, committed on finger-up
    val workingList = remember(contacts) { contacts.toMutableStateList() }
    // Keep in sync with DB-driven recompositions (when not dragging)
    LaunchedEffect(contacts) {
        if (dragState.draggedIndex == null) {
            workingList.clear()
            workingList.addAll(contacts)
        }
    }

    val listState = rememberLazyListState()

    // Convert dp to px so we can do arithmetic
    Box(modifier = Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val itemHeightPx = with(density) { itemHeightDp.toPx() }

        LazyColumn(
            state = listState,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            itemsIndexed(workingList, key = { _, c -> c.id }) { index, contact ->
                val isDragged = dragState.draggedIndex == index

                ContactCard(
                    contact          = contact,
                    isDragged        = isDragged,
                    dragOffset       = if (isDragged) dragState.dragOffsetY else 0f,
                    onDelete         = { onDelete(contact) },
                    onToggle         = { onToggle(contact) },
                    onPriorityChange = { p -> onPriorityChange(contact, p) },
                    onEdit           = { onEdit(contact) },
                    dragHandleModifier = Modifier.pointerInput(index) {
                        detectDragGesturesAfterLongPress(
                            onDragStart = {
                                dragState.draggedIndex = index
                                dragState.dragOffsetY  = 0f
                                dragState.targetIndex  = index
                            },
                            onDrag = { _, dragAmount ->
                                dragState.dragOffsetY += dragAmount.y
                                val rawTarget = index + (dragState.dragOffsetY / itemHeightPx).toInt()
                                val newTarget = rawTarget.coerceIn(0, workingList.lastIndex)
                                if (newTarget != dragState.targetIndex) {
                                    // Live-swap in the working list for visual feedback
                                    val from = dragState.targetIndex ?: index
                                    if (from in workingList.indices && newTarget in workingList.indices) {
                                        workingList.add(newTarget, workingList.removeAt(from))
                                        // Reset offset relative to new position
                                        dragState.dragOffsetY -= (newTarget - from) * itemHeightPx
                                        dragState.draggedIndex = newTarget
                                        dragState.targetIndex  = newTarget
                                    }
                                }
                            },
                            onDragEnd = {
                                dragState.draggedIndex = null
                                dragState.dragOffsetY  = 0f
                                dragState.targetIndex  = null
                                onReordered(workingList.toList())
                            },
                            onDragCancel = {
                                // Restore original order on cancel
                                workingList.clear()
                                workingList.addAll(contacts)
                                dragState.draggedIndex = null
                                dragState.dragOffsetY  = 0f
                                dragState.targetIndex  = null
                            }
                        )
                    }
                )
            }
        }
    }
}


// ─── Contact Card ─────────────────────────────────────────────────────────────

@Composable
private fun ContactCard(
    contact: TrustedContactEntity,
    isDragged: Boolean,
    dragOffset: Float,
    onDelete: () -> Unit,
    onToggle: () -> Unit,
    onPriorityChange: (Priority) -> Unit,
    dragHandleModifier: Modifier,
    onEdit: () -> Unit
) {
    var showPriorityMenu by remember { mutableStateOf(false) }

    Card(
        modifier  = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                translationY = if (isDragged) dragOffset else 0f
                shadowElevation = if (isDragged) 16f else 0f
            }
            .then(if (isDragged) Modifier.shadow(8.dp, RoundedCornerShape(14.dp)) else Modifier),
        shape     = RoundedCornerShape(14.dp),
        colors    = CardDefaults.cardColors(
            containerColor = if (contact.autoAnswerEnabled)
                MaterialTheme.colorScheme.surface
            else
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier          = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // ── Drag handle ─────────────────────────────────────────────────
            Icon(
                Icons.Filled.DragHandle,
                contentDescription = "Drag to reorder",
                tint     = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                modifier = Modifier
                    .size(24.dp)
                    .then(dragHandleModifier)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // ── Avatar + priority badge ──────────────────────────────────────
            Box(contentAlignment = Alignment.BottomEnd) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
                val priority = Priority.fromScore(contact.priority)
                Surface(
                    shape = CircleShape,
                    color = priorityColor(priority),
                    modifier = Modifier.size(14.dp)
                ) {}
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text  = contact.displayName,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text  = contact.phoneNumber,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                )
                // Priority chip — tappable to change
                Box {
                    AssistChip(
                        onClick = { showPriorityMenu = true },
                        label   = { Text(Priority.fromScore(contact.priority).label, style = MaterialTheme.typography.labelSmall) },
                        colors  = AssistChipDefaults.assistChipColors(
                            containerColor = priorityColor(Priority.fromScore(contact.priority)).copy(alpha = 0.15f),
                            labelColor     = priorityColor(Priority.fromScore(contact.priority))
                        )
                    )
                    DropdownMenu(
                        expanded         = showPriorityMenu,
                        onDismissRequest = { showPriorityMenu = false }
                    ) {
                        Priority.selectableLevels.forEach { p ->
                            DropdownMenuItem(
                                text    = { Text(p.label) },
                                onClick = {
                                    onPriorityChange(p)
                                    showPriorityMenu = false
                                }
                            )
                        }
                    }
                }
            }

            IconButton(onClick = onEdit) {
                Icon(
                    androidx.compose.material.icons.Icons.Filled.Edit,
                    contentDescription = "Edit",
                    tint = androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                )
            }
            Switch(
                checked         = contact.autoAnswerEnabled,
                onCheckedChange = { onToggle() },
                modifier        = Modifier.padding(end = 4.dp)
            )

            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Filled.Delete,
                    contentDescription = "Remove",
                    tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                )
            }
        }
    }
}

// ─── Add contact dialog ───────────────────────────────────────────────────────

@Composable
private fun AddContactDialog(
    name: String,
    number: String,
    onDismiss: () -> Unit,
    onConfirm: (Priority, Int) -> Unit
) {
    var selectedPriority by remember { mutableStateOf(Priority.P2) }
    var delaySeconds     by remember { mutableStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title   = { Text("Add Trusted Contact") },
        text    = {
            Column {
                Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                Text(number, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(16.dp))

                Text("Priority", style = MaterialTheme.typography.labelMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Priority.selectableLevels.forEach { p ->
                        FilterChip(
                            selected = selectedPriority == p,
                            onClick  = { selectedPriority = p },
                            label    = { Text(p.label, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text("Answer delay: ${delaySeconds}s", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value         = delaySeconds.toFloat(),
                    onValueChange = { delaySeconds = it.toInt() },
                    valueRange    = 0f..10f,
                    steps         = 9
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(selectedPriority, delaySeconds) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}



@androidx.compose.runtime.Composable
private fun EditContactDialog(
    contact: TrustedContactEntity,
    onDismiss: () -> Unit,
    onSave: (TrustedContactEntity) -> Unit
) {
    var scheduleEnabled by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(contact.scheduleEnabled) }
    var scheduleStart by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(contact.scheduleStart ?: "22:00") }
    var scheduleEnd by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(contact.scheduleEnd ?: "08:00") }
    var daysOfWeek by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(contact.daysOfWeek ?: "") }
    var answerDelay by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(contact.answerDelay) }
    val allDays = listOf("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY")
    val selectedDays = daysOfWeek.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet()

    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title   = { androidx.compose.material3.Text("Edit ${contact.displayName}") },
        text    = {
            androidx.compose.foundation.layout.Column(modifier = androidx.compose.ui.Modifier.verticalScroll(androidx.compose.foundation.rememberScrollState())) {
                androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    androidx.compose.material3.Text("Schedule enabled", style = androidx.compose.material3.MaterialTheme.typography.bodyMedium, modifier = androidx.compose.ui.Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = scheduleEnabled, onCheckedChange = { scheduleEnabled = it })
                }
                if (scheduleEnabled) {
                    androidx.compose.material3.OutlinedTextField(value = scheduleStart, onValueChange = { scheduleStart = it }, label = { androidx.compose.material3.Text("Start HH:mm") })
                    androidx.compose.material3.OutlinedTextField(value = scheduleEnd, onValueChange = { scheduleEnd = it }, label = { androidx.compose.material3.Text("End HH:mm") })
                    androidx.compose.material3.Text("Days:", style = androidx.compose.material3.MaterialTheme.typography.bodySmall, modifier = androidx.compose.ui.Modifier.padding(top=8.dp))
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(4.dp)) {
                        items(allDays.size) { index ->
                            val day = allDays[index]
                            androidx.compose.material3.FilterChip(
                                selected = selectedDays.contains(day),
                                onClick = {
                                    val newSet = if (selectedDays.contains(day)) selectedDays - day else selectedDays + day
                                    daysOfWeek = newSet.joinToString(",")
                                },
                                label = { androidx.compose.material3.Text(day.take(3)) }
                            )
                        }
                    }
                }
                androidx.compose.foundation.layout.Spacer(androidx.compose.ui.Modifier.height(16.dp))
                androidx.compose.material3.Text("Answer delay: ${answerDelay}s", style = androidx.compose.material3.MaterialTheme.typography.labelMedium)
                androidx.compose.material3.Slider(
                    value         = answerDelay.toFloat(),
                    onValueChange = { answerDelay = it.toInt() },
                    valueRange    = 0f..10f,
                    steps         = 9
                )
            }
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = {
                onSave(contact.copy(
                    scheduleEnabled = scheduleEnabled,
                    scheduleStart = scheduleStart,
                    scheduleEnd = scheduleEnd,
                    daysOfWeek = daysOfWeek,
                    answerDelay = answerDelay
                ))
            }) { androidx.compose.material3.Text("Save") }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) { androidx.compose.material3.Text("Cancel") }
        }
    )
}

// ─── Empty state ──────────────────────────────────────────────────────────────

@Composable
private fun EmptyState() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                Icons.Filled.Person,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint     = MaterialTheme.colorScheme.outline
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text      = "No trusted contacts yet",
                style     = MaterialTheme.typography.bodyLarge,
                color     = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
            Text(
                text      = "Tap + to add a contact",
                style     = MaterialTheme.typography.bodySmall,
                color     = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f)
            )
        }
    }
}

// ─── Helpers ──────────────────────────────────────────────────────────────────

private fun priorityColor(priority: Priority): Color =
    when (priority) {
        Priority.P1      -> Color(0xFFD32F2F)
        Priority.P2      -> Color(0xFFE65100)
        Priority.P3      -> Color(0xFF1565C0)
        Priority.P4      -> Color(0xFF388E3C)
        Priority.UNKNOWN -> Color(0xFF757575)
    }
