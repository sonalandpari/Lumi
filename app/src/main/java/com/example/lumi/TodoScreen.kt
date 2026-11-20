package com.example.lumi

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp

@Composable
fun TodoScreen(modifier: Modifier = Modifier) {
    val tasks = remember { mutableStateListOf<Task>() }
    var newTitle by remember { mutableStateOf("") }
    var nextId by remember { mutableStateOf(1L) }

    val remaining = tasks.filter { !it.done }
    val completed = tasks.filter { it.done }

    fun toggle(task: Task) {
        val index = tasks.indexOfFirst { it.id == task.id }
        if (index >= 0) tasks[index] = task.copy(done = !task.done)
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
                    tasks.add(Task(id = nextId, title = title))
                    nextId++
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
                TaskRow(task) { toggle(task) }
            }
            item {
                Text(
                    "Completed (${completed.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                )
            }
            items(completed, key = { it.id }) { task ->
                TaskRow(task) { toggle(task) }
            }
        }
    }
}

@Composable
fun TaskRow(task: Task, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Checkbox(checked = task.done, onCheckedChange = { onToggle() })
        Text(
            task.title,
            textDecoration = if (task.done) TextDecoration.LineThrough else null
        )
    }
}