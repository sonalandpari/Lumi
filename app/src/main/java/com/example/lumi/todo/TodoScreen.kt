package com.example.lumi.todo

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
private val dayFormat = SimpleDateFormat("EEE, d MMM", Locale.getDefault())
private val fullFormat = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault())

private fun formatTime(millis: Long): String = fullFormat.format(millis)


private fun normalize(title: String): String =
    title.trim().lowercase().replace(Regex("\\s+"), " ")

private fun isDuplicate(tasks: List<Task>, title: String, ignoreId: Long? = null): Boolean {
    val wanted = normalize(title)
    return tasks.any { !it.done && it.id != ignoreId && normalize(it.title) == wanted }
}

private fun startOfDay(millis: Long, plusDays: Int = 0): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = millis
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    cal.add(Calendar.DAY_OF_YEAR, plusDays)
    return cal.timeInMillis
}

private fun friendlyTime(at: Long, now: Long): String {
    val time = timeFormat.format(at)
    return when {
        at >= startOfDay(now) && at < startOfDay(now, 1) -> "Today · $time"
        at >= startOfDay(now, 1) && at < startOfDay(now, 2) -> "Tomorrow · $time"
        at >= startOfDay(now, -1) && at < startOfDay(now) -> "Yesterday · $time"
        else -> "${dayFormat.format(at)} · $time"
    }
}

data class TaskGroups(
    val overdue: List<Task>,
    val today: List<Task>,
    val upcoming: List<Task>,
    val noReminder: List<Task>
)

fun groupTasks(tasks: List<Task>, now: Long): TaskGroups {
    val todayStart = startOfDay(now)
    val tomorrowStart = startOfDay(now, 1)
    // Open tasks always show. Ticked tasks stay (crossed out) for the rest of the day they were ticked.
    val visible = tasks.filter { !it.done || (it.completedAt ?: 0L) >= todayStart }
    return TaskGroups(
        overdue = visible.filter { it.reminderAt != null && it.reminderAt < todayStart }
            .sortedBy { it.reminderAt },
        today = visible.filter {
            it.reminderAt != null && it.reminderAt >= todayStart && it.reminderAt < tomorrowStart
        }.sortedBy { it.reminderAt },
        upcoming = visible.filter { it.reminderAt != null && it.reminderAt >= tomorrowStart }
            .sortedBy { it.reminderAt },
        noReminder = visible.filter { it.reminderAt == null }.sortedBy { it.createdAt }
    )
}

private data class SectionInfo(val name: String, val emoji: String, val tasks: List<Task>)

@Composable
fun TodoScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { AppDatabase.get(context).taskDao() }
    val scope = rememberCoroutineScope()
    val tasks by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var newTitle by remember { mutableStateOf("") }
    var newReminder by remember { mutableStateOf<Long?>(null) }
    var expandedId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Task?>(null) }
    var deleting by remember { mutableStateOf<Task?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000)
            now = System.currentTimeMillis()
        }
    }

    fun toggle(task: Task) {
        scope.launch {
            val stamp = System.currentTimeMillis()
            val updated = task.copy(
                done = !task.done,
                updatedAt = stamp,
                completedAt = if (!task.done) stamp else null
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
                if (isDuplicate(tasks, title, task.id)) {
                    Toast.makeText(
                        context, "You already have a task with this name", Toast.LENGTH_SHORT
                    ).show()
                } else {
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
        TodoHeader()
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newTitle,
                onValueChange = { newTitle = it },
                label = { Text("What needs doing?") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = {
                val title = newTitle.trim()
                if (title.isNotEmpty()) {
                    if (isDuplicate(tasks, title)) {
                        Toast.makeText(
                            context, "You already have this task", Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        val reminder = newReminder
                        scope.launch {
                            val id = dao.insert(Task(title = title, reminderAt = reminder))
                            scheduleTaskReminder(
                                context,
                                Task(id = id, title = title, reminderAt = reminder)
                            )
                        }
                        newTitle = ""
                        newReminder = null
                    }
                }
            }) {
                Text("Add")
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = {
                pickDateTime(context, newReminder) { picked ->
                    if (picked <= System.currentTimeMillis()) {
                        Toast.makeText(
                            context, "Pick a time in the future", Toast.LENGTH_SHORT
                        ).show()
                    } else {
                        newReminder = picked
                    }
                }
            }) {
                Text(newReminder?.let { "⏰ ${formatTime(it)}" } ?: "⏰ Set reminder")
            }
            if (newReminder != null) {
                TextButton(onClick = { newReminder = null }) { Text("Clear") }
            }
        }

        TaskSections(
            tasks = tasks,
            now = now,
            expandedId = expandedId,
            onExpandToggle = { id -> expandedId = if (expandedId == id) null else id },
            onToggle = { toggle(it) },
            onEdit = { editing = it },
            onDelete = { deleting = it },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun TaskSections(
    tasks: List<Task>,
    now: Long,
    expandedId: Long?,
    onExpandToggle: (Long) -> Unit,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit,
    modifier: Modifier = Modifier
) {
    val groups = groupTasks(tasks, now)

    val sections = listOf(
        SectionInfo("Overdue", "❗", groups.overdue),
        SectionInfo("Today", "📅", groups.today),
        SectionInfo("Upcoming", "🕒", groups.upcoming),
        SectionInfo("No reminder", "📝", groups.noReminder)
    ).filter { it.tasks.isNotEmpty() }

    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        if (sections.isEmpty()) {
            item { Text("Nothing here yet. Add your first task above.") }
        }
        sections.forEach { section ->
            item(key = section.name) {
                TaskSection(
                    section = section,
                    now = now,
                    expandedId = expandedId,
                    onExpandToggle = onExpandToggle,
                    onToggle = onToggle,
                    onEdit = onEdit,
                    onDelete = onDelete
                )
            }
        }
    }
}

@Composable
private fun TaskSection(
    section: SectionInfo,
    now: Long,
    expandedId: Long?,
    onExpandToggle: (Long) -> Unit,
    onToggle: (Task) -> Unit,
    onEdit: (Task) -> Unit,
    onDelete: (Task) -> Unit
) {
    _root_ide_package_.com.example.lumi.SoftCard {
        Text(
            "${section.emoji} ${section.name} (${section.tasks.count { !it.done }})",
            style = MaterialTheme.typography.titleMedium,
            color = _root_ide_package_.com.example.lumi.Aubergine,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        section.tasks.forEach { task ->
            TaskRow(
                task = task,
                now = now,
                expanded = expandedId == task.id,
                onToggle = { onToggle(task) },
                onExpandToggle = { onExpandToggle(task.id) },
                onEdit = { onEdit(task) },
                onDelete = { onDelete(task) }
            )
        }
    }
}

@Composable
fun OverdueBadge() {
    Box(
        modifier = _root_ide_package_.androidx.compose.ui.Modifier.Companion
            .background(_root_ide_package_.com.example.lumi.Oyster, RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text("Overdue", style = MaterialTheme.typography.labelSmall, color = _root_ide_package_.com.example.lumi.Aubergine)
    }
}

@Composable
fun TaskRow(
    task: Task,
    now: Long,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExpandToggle: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Checkbox(checked = task.done, onCheckedChange = { onToggle() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    task.title,
                    textDecoration = if (task.done) TextDecoration.LineThrough else null
                )
                task.reminderAt?.let { at ->
                    Text(
                        "⏰ ${friendlyTime(at, now)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (!task.done && task.reminderAt != null && task.reminderAt < now) {
                OverdueBadge()
            }
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clickable { onExpandToggle() },
                contentAlignment = Alignment.Center
            ) {
                Text(if (expanded) "▾" else "▸", color = _root_ide_package_.com.example.lumi.Aubergine)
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

@Preview(showBackground = true, backgroundColor = 0xFFF3DEE7, heightDp = 800)
@Composable
fun TaskSectionsPreview() {
    val now = System.currentTimeMillis()
    val hour = 60 * 60 * 1000L
    val sample = listOf(
        Task(id = 1, title = "Refill face cream", description = "Almost empty", reminderAt = now - 2 * hour),
        Task(id = 2, title = "Submit assignment", reminderAt = now + 1 * hour),
        Task(id = 3, title = "Change bedsheet", reminderAt = now + 2 * hour),
        Task(id = 4, title = "Buy detergent", reminderAt = now + 26 * hour),
        Task(id = 5, title = "Organise desk", done = true, completedAt = now - hour),
        Task(id = 6, title = "Call home")
    )
    _root_ide_package_.com.example.lumi.LumiTheme {
        TaskSections(
            tasks = sample,
            now = now,
            expandedId = 1,
            onExpandToggle = {},
            onToggle = {},
            onEdit = {},
            onDelete = {},
            modifier = Modifier.padding(16.dp)
        )
    }
}