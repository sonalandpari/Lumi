package com.example.lumi

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private val doneFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

private fun kindLabel(kind: ActivityKind): String = when (kind) {
    ActivityKind.SimpleAction -> "Quick action"
    is ActivityKind.GuidedTimed -> "Guided timer"
    is ActivityKind.Checklist -> "Checklist"
    is ActivityKind.InventorySelection -> "Pick from inventory"
}

@Composable
fun RoutineSessionScreen(
    sessionId: Long,
    routine: RoutineDefinition,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dao = remember { RoutinesDatabase.get(context).routineDao() }
    val scope = rememberCoroutineScope()
    val records by remember(sessionId) { dao.observeProgress(sessionId) }
        .collectAsState(initial = emptyList())
    var timedId by remember { mutableStateOf<String?>(null) }

    BackHandler(enabled = timedId == null) { onBack() }

    fun recordFor(activityId: String): ProgressRecord? =
        records.firstOrNull { it.activityId == activityId && it.stepId == null }

    fun setDone(activityId: String, done: Boolean) {
        val record = recordFor(activityId) ?: return
        scope.launch {
            val now = System.currentTimeMillis()
            dao.updateProgress(
                record.copy(
                    status = if (done) ProgressStatus.DONE else ProgressStatus.PENDING,
                    updatedAt = now,
                    completedAt = if (done) now else null
                )
            )
        }
    }

    val currentId = routine.activities.firstOrNull {
        (recordFor(it.id)?.status ?: ProgressStatus.PENDING) == ProgressStatus.PENDING
    }?.id
    val doneCount = records.count { it.stepId == null && it.status == ProgressStatus.DONE }

    val timedActivity = routine.activities.firstOrNull { it.id == timedId }
    val timedKind = timedActivity?.kind as? ActivityKind.GuidedTimed

    if (timedActivity != null && timedKind != null) {
        GuidedTimedScreen(
            title = timedActivity.title,
            kind = timedKind,
            onFinished = {
                setDone(timedActivity.id, true)
                timedId = null
            },
            onCancel = { timedId = null },
            modifier = modifier
        )
    } else {
        Column(modifier = modifier.verticalScroll(rememberScrollState())) {
            TextButton(onClick = onBack) { Text("← Routines") }
            Text(routine.name, style = MaterialTheme.typography.headlineMedium, color = Aubergine)
            Text(
                "$doneCount of ${routine.activities.size} done",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))

            SoftCard {
                routine.activities.forEach { activity ->
                    val record = recordFor(activity.id)
                    val status = record?.status ?: ProgressStatus.PENDING
                    val isCurrent = activity.id == currentId
                    val doneAt = record?.completedAt
                    val subtitle =
                        if (status == ProgressStatus.DONE && doneAt != null) {
                            "Done · ${doneFormat.format(doneAt)}"
                        } else {
                            "${kindLabel(activity.kind)} · " +
                                    if (activity.required) "Required" else "Optional"
                        }
                    val interactive = activity.kind == ActivityKind.SimpleAction ||
                            activity.kind is ActivityKind.GuidedTimed

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isCurrent) Oyster else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .padding(8.dp)
                    ) {
                        Text(
                            when (status) {
                                ProgressStatus.DONE -> "✅"
                                ProgressStatus.SKIPPED -> "⏭️"
                                else -> if (isCurrent) "▶️" else "⚪"
                            },
                            fontSize = 20.sp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                activity.title,
                                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (!interactive) {
                            Text("Soon", style = MaterialTheme.typography.bodySmall)
                        } else if (status == ProgressStatus.DONE) {
                            TextButton(onClick = { setDone(activity.id, false) }) { Text("Undo") }
                        } else if (activity.kind is ActivityKind.GuidedTimed) {
                            Button(onClick = { timedId = activity.id }) { Text("Start") }
                        } else {
                            Button(onClick = { setDone(activity.id, true) }) { Text("Done") }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }
        }
    }
}