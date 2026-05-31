package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.JarvisViewModel
import com.example.ui.theme.*

@Composable
fun DatabaseScreen(viewModel: JarvisViewModel) {
    val notes by viewModel.notes.collectAsState()
    val tasks by viewModel.tasks.collectAsState()
    val reminders by viewModel.reminders.collectAsState()

    var activeSubTab by remember { mutableStateOf("TASKS") }

    // Dialog sheets state
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddReminderDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FuturisticHeader(
                title = "GRID DATABASE",
                subtitle = "LOCAL MEMORY BANK"
            )

            // Dynamic Action Button
            IconButton(
                onClick = {
                    when (activeSubTab) {
                        "NOTES" -> showAddNoteDialog = true
                        "TASKS" -> showAddTaskDialog = true
                        "REMINDERS" -> showAddReminderDialog = true
                    }
                },
                modifier = Modifier
                    .background(HologramCyan.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                    .border(1.dp, HologramCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                    .testTag("db_add_shortcut_fab")
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Lock Data Entry",
                    tint = HologramCyan
                )
            }
        }

        // Sub Segment selectors
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.03f), RoundedCornerShape(10.dp))
                .border(0.5.dp, HologramCyan.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("TASKS", "NOTES", "REMINDERS").forEach { tab ->
                val isSelected = activeSubTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) HologramCyan.copy(alpha = 0.15f) else Color.Transparent)
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) HologramCyan.copy(alpha = 0.5f) else Color.Transparent,
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable { activeSubTab = tab }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSelected) Color.White else TextCoolGray,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Memory List Area
        Box(modifier = Modifier.weight(1f)) {
            when (activeSubTab) {
                "TASKS" -> {
                    if (tasks.isEmpty()) {
                        EmptyDbPlaceholder(msg = "No operational tasks registered, Sir.")
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(tasks) { task ->
                                GridTaskRow(
                                    task = task,
                                    onToggle = { viewModel.toggleTaskCompletedEx(task) },
                                    onDelete = { viewModel.deleteTaskEx(task) }
                                )
                            }
                        }
                    }
                }
                "NOTES" -> {
                    if (notes.isEmpty()) {
                        EmptyDbPlaceholder(msg = "No neural logs written, Sir.")
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(notes) { note ->
                                GridNoteRow(
                                    note = note,
                                    onDelete = { viewModel.deleteNoteEx(note) }
                                )
                            }
                        }
                    }
                }
                "REMINDERS" -> {
                    if (reminders.isEmpty()) {
                        EmptyDbPlaceholder(msg = "No timing warning grids loaded, Sir.")
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(reminders) { reminder ->
                                GridReminderRow(
                                    reminder = reminder,
                                    onToggle = { viewModel.toggleReminderEnabledEx(reminder) },
                                    onDelete = { viewModel.deleteReminderEx(reminder) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Modal dialogs setup
    if (showAddNoteDialog) {
        DatabaseAddNoteDialog(
            onDismiss = { showAddNoteDialog = false },
            onConfirm = { title, body ->
                viewModel.createNoteEx(title, body)
                showAddNoteDialog = false
            }
        )
    }

    if (showAddTaskDialog) {
        DatabaseAddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onConfirm = { title, desc ->
                viewModel.createTaskEx(title, desc)
                showAddTaskDialog = false
            }
        )
    }

    if (showAddReminderDialog) {
        DatabaseAddReminderDialog(
            onDismiss = { showAddReminderDialog = false },
            onConfirm = { title, time ->
                viewModel.createReminderEx(title, time)
                showAddReminderDialog = false
            }
        )
    }
}

@Composable
fun EmptyDbPlaceholder(msg: String) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .border(1.dp, Color.White.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.Layers,
            contentDescription = null,
            tint = TextCoolGray.copy(alpha = 0.3f),
            modifier = Modifier.size(48.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "HARD BANK VOID",
            style = MaterialTheme.typography.labelSmall,
            color = HologramCyan.copy(alpha = 0.5f),
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = msg,
            style = MaterialTheme.typography.bodySmall,
            color = TextCoolGray,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun GridTaskRow(
    task: com.example.data.database.Task,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = HologramCyan,
                    checkmarkColor = Color.Black,
                    uncheckedColor = HologramCyan.copy(alpha = 0.5f)
                ),
                modifier = Modifier.testTag("task_checkbox_click")
            )
            Spacer(modifier = Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (task.isCompleted) TextCoolGray else Color.White,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                )
                if (task.description.isNotBlank()) {
                    Text(
                        text = task.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextCoolGray
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = NeonRed.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun GridNoteRow(
    note: com.example.data.database.Note,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("note_item_${note.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = note.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = note.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextCyber.copy(alpha = 0.8f)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = NeonRed.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun GridReminderRow(
    reminder: com.example.data.database.Reminder,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reminder_item_${reminder.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Alarm,
                contentDescription = null,
                tint = if (reminder.isEnabled) HologramCyan else TextCoolGray,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = reminder.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (reminder.isEnabled) Color.White else TextCoolGray,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "Timer sequence: ${reminder.rTime}",
                    style = MaterialTheme.typography.labelSmall,
                    fontFamily = FontFamily.Monospace,
                    color = if (reminder.isEnabled) HologramCyan else TextCoolGray
                )
            }
            Switch(
                checked = reminder.isEnabled,
                onCheckedChange = { onToggle() },
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = HologramCyan,
                    uncheckedThumbColor = TextCoolGray,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.1f)
                )
            )
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = NeonRed.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
fun DatabaseAddNoteDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Neural Note", color = HologramCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Note Title") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
                TextField(
                    value = content,
                    onValueChange = { content = it },
                    placeholder = { Text("Note Content details...") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title, content) }) {
                Text("Lock Record")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abort")
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun DatabaseAddTaskDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Operational Task", color = HologramCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Task Title") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
                TextField(
                    value = desc,
                    onValueChange = { desc = it },
                    placeholder = { Text("Optional description details...") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title, desc) }) {
                Text("Schedule Grid")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abort")
            }
        },
        containerColor = SurfaceDark
    )
}

@Composable
fun DatabaseAddReminderDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Log Warning Alert", color = HologramCyan) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = { Text("Alarm Title") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
                TextField(
                    value = time,
                    onValueChange = { time = it },
                    placeholder = { Text("Time (Format: HH:mm)") },
                    colors = TextFieldDefaults.colors(focusedTextColor = Color.White)
                )
            }
        },
        confirmButton = {
            Button(onClick = { if (title.isNotBlank()) onConfirm(title, time) }) {
                Text("Arm Warning")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Abort")
            }
        },
        containerColor = SurfaceDark
    )
}
