package com.example.lumi.routine

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.lumi.inventory.WearResult
import com.example.lumi.todo.Task
import com.example.lumi.todo.openTasksDueBetween
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// "This morning" ends at this hour. Change it if your mornings are longer.
private const val MORNING_END_HOUR = 12

private val taskTimeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

// Open tasks due between midnight and the end of the morning today
suspend fun morningTasks(context: Context, now: Long = System.currentTimeMillis()): List<Task> {
    val cal = Calendar.getInstance()
    cal.timeInMillis = now
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    val start = cal.timeInMillis
    cal.set(Calendar.HOUR_OF_DAY, MORNING_END_HOUR)
    val end = cal.timeInMillis
    return openTasksDueBetween(context, start, end)
}

fun describeWear(result: WearResult, hasOutfit: Boolean): String {
    if (!hasOutfit) return "You haven't chosen an outfit, so no clothes will be counted."
    val lines = mutableListOf<String>()
    if (result.toLaundry.isNotEmpty()) {
        lines.add("Going to the laundry: ${result.toLaundry.joinToString()}.")
    }
    if (result.inUse.isNotEmpty()) {
        lines.add("In use today: ${result.inUse.joinToString()}.")
    }
    if (lines.isEmpty()) lines.add("No clothes will change.")
    return lines.joinToString("\n")
}

@Composable
fun DepartureDialog(
    checkpoint: List<String>,
    tasks: List<Task>,
    preview: WearResult,
    hasOutfit: Boolean,
    busy: Boolean,
    onLeave: () -> Unit,
    onNotYet: () -> Unit
) {
    var ticked by remember { mutableStateOf(setOf<String>()) }

    AlertDialog(
        // Tapping outside counts as "Not yet", so nothing is ever lost by accident
        onDismissRequest = onNotYet,
        title = { Text("Before you leave 🎒") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                if (checkpoint.isNotEmpty()) {
                    Text("Have you got everything?", style = MaterialTheme.typography.titleSmall)
                    checkpoint.forEach { item ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    ticked = if (item in ticked) ticked - item else ticked + item
                                }
                        ) {
                            Checkbox(
                                checked = item in ticked,
                                onCheckedChange = {
                                    ticked = if (item in ticked) ticked - item else ticked + item
                                }
                            )
                            Text(item)
                        }
                    }
                }
                if (tasks.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    Text("To-Dos for this morning", style = MaterialTheme.typography.titleSmall)
                    tasks.forEach { task ->
                        val at = task.reminderAt
                        val time = if (at != null) " · ${taskTimeFormat.format(at)}" else ""
                        Text("• ${task.title}$time")
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(describeWear(preview, hasOutfit), style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = {
            TextButton(enabled = !busy, onClick = onLeave) { Text("Leave 🎒") }
        },
        dismissButton = {
            TextButton(onClick = onNotYet) { Text("Not yet") }
        }
    )
}