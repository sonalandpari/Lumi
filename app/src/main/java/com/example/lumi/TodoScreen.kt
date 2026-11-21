package com.example.lumi

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val dateFormat = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())
private fun formatTime(millis: Long): String = dateFormat.format(millis)

@Composable
fun TodoScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).taskDao() }
    val scope = rememberCoroutineScope()
    val tasks by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    var newTitle by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Task?>(null) }
    var deleting by remember { mutableStateOf<Task?>(null) }

    val remaining = tasks.filter { !it.done }
    val completed = tasks.filter { it.done }

    fun toggle(task: Task) {
        scope.launch {
            val now = System.currentTimeMillis()
            val updated = task.copy(
                done = !task.done,
                updatedAt = now,
                completedAt = if (!task.done) now else null
            )
            dao.update(updated)
            if (updated.done) cancelTaskReminder(context, updated.id)
            else scheduleTaskReminder(context, updated)
        }
    }

    editing?.let { task ->
        EditTaskDialog(
            task = task,
            onDismiss = { editing = null },
            onSave = { title, description, reminderAt ->
                scope.launch {
                    val updated = task.copy(
                        title = title,
                        description = description,
                        reminderAt = reminderAt,
                        updatedAt = System.currentTimeMillis()
                    )
                    dao.update(updated)
                    cancelTaskReminder(context, updated.id)
                    scheduleTaskReminder(context, updated)
                }
                editing = null
            }
        )
    }

    deleting?.let { task ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this task?") },
            text = { Text(task.title) },
            confirmButton = {
                TextButton(onClick = {
                    cancelTaskReminder(context, task.id)
                    scope.launch { dao.delete(task) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("New task") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val title = newTitle.trim()
                if (title.isNotEmpty()) {
                    scope.launch { dao.insert(Task(title = title)) }
                    newTitle = ""
                }
            }) {
                Text("Add")
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            item {
                Text(
                    "Remaining (${remaining.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                )
            }
            items(remaining, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    expanded = expandedId == task.id,
                    onToggle = { toggle(task) },
                    onExpandToggle = {
                        expandedId = if (expandedId == task.id) null else task.id
                    },
                    onEdit = { editing = task },
                    onDelete = { deleting = task }
                )
            }
            item {
                Text(
                    "Completed (${completed.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                )
            }
            items(completed, key = { it.id }) { task ->
                TaskRow(
                    task = task,
                    expanded = expandedId == task.id,
                    onToggle = { toggle(task) },
                    onExpandToggle = {
                        expandedId = if (expandedId == task.id) null else task.id
                    },
                    onEdit = { editing = task },
                    onDelete = { deleting = task }
                )
            }
        }
    }
}

@Composable
fun TaskRow(
    task: Task,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExpandToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onExpandToggle() }
        ) {
            Checkbox(checked = task.done, onCheckedChange = { onToggle() })
            Column {
                Text(
                    task.title,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                )
                task.reminderAt?.let { at ->
                    val overdue = !task.done && at < System.currentTimeMillis()
                    Text(
                        "⏰ ${formatTime(at)}" + if (overdue) " · overdue" else "",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }
        if (expanded) {
            Column(modifier = Modifier.padding(start = 48.dp, bottom = 8.dp)) {
                if (task.description.isNotBlank()) {
                    Text(task.description)
                }
                Text(
                    "Created: ${formatTime(task.createdAt)}",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    "Last changed: ${formatTime(task.updatedAt)}",
                    style = MaterialTheme.typography.bodySmall
                )
                task.completedAt?.let {
                    Text(
                        "Completed: ${formatTime(it)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                Row {
                    TextButton(onClick = onEdit) { Text("Edit") }
                    TextButton(onClick = onDelete) { Text("Delete") }
                }
            }
        }
    }
}

@Composable
fun EditTaskDialog(
    task: Task,
    onDismiss: () -> Unit,
    onSave: (String, String, Long?) -> Unit
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(task.title) }
    var description by remember { mutableStateOf(task.description) }
    var reminderAt by remember { mutableStateOf(task.reminderAt) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit task") },
        text = {
            Column {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Description (optional)") }
                )
                Spacer(Modifier.height(12.dp))
                Text(reminderAt?.let { "⏰ ${formatTime(it)}" } ?: "No reminder")
                Row {
                    TextButton(onClick = {
                        pickDateTime(context, reminderAt) { picked ->
                            if (picked <= System.currentTimeMillis()) {
                                Toast.makeText(
                                    context, "Pick a time in the future", Toast.LENGTH_SHORT
                                ).show()
                            } else {
                                reminderAt = picked
                            }
                        }
                    }) { Text(if (reminderAt == null) "Set reminder" else "Change") }
                    if (reminderAt != null) {
                        TextButton(onClick = { reminderAt = null }) { Text("Clear") }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) onSave(title.trim(), description.trim(), reminderAt)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}