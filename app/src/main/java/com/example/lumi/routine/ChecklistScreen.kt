package com.example.lumi.routine

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lumi.Aubergine
import com.example.lumi.SoftCard
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

private data class FlatStep(val step: ChecklistStep, val depth: Int, val required: Boolean)

// Turns nested steps into one list. A step is only required if all its parents are required too.
private fun flatten(
    steps: List<ChecklistStep>,
    depth: Int = 0,
    parentRequired: Boolean = true
): List<FlatStep> = steps.flatMap { s ->
    val req = parentRequired && s.required
    listOf(FlatStep(s, depth, req)) + flatten(s.children, depth + 1, req)
}

private val lastDoneFormat = SimpleDateFormat("d MMM", Locale.getDefault())

@Composable
fun ChecklistScreen(
    sessionId: Long,
    activityId: String,
    title: String,
    steps: List<ChecklistStep>,
    onDone: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dao = remember { RoutinesDatabase.get(context).routineDao() }
    val scope = rememberCoroutineScope()
    val records by remember(sessionId) { dao.observeProgress(sessionId) }
        .collectAsState(initial = emptyList())
    val flat = remember(steps) { flatten(steps) }
    val leaves = flat.filter { it.step.children.isEmpty() }
    val trackedKeys = remember(flat) { flat.mapNotNull { it.step.trackedKey }.distinct() }
    var lastTracked by remember { mutableStateOf<Map<String, Long?>>(emptyMap()) }

    BackHandler { onBack() }

    // Every step gets a row to update. Created once, the first time this checklist opens.
    LaunchedEffect(sessionId, activityId) {
        val existing = dao.getProgress(sessionId)
            .filter { it.activityId == activityId && it.stepId != null }
            .map { it.stepId }
            .toSet()
        leaves.filter { it.step.id !in existing }.forEach {
            dao.insertProgress(
                ProgressRecord(sessionId = sessionId, activityId = activityId, stepId = it.step.id)
            )
        }
    }

    // Refresh the "Last done" dates whenever progress changes
    LaunchedEffect(records) {
        lastTracked = trackedKeys.associateWith { dao.lastTracked(it)?.performedAt }
    }

    fun recordFor(stepId: String) =
        records.firstOrNull { it.activityId == activityId && it.stepId == stepId }

    fun isDone(stepId: String) = recordFor(stepId)?.status == ProgressStatus.DONE

    fun toggle(step: ChecklistStep) {
        val record = recordFor(step.id) ?: return
        val nowDone = record.status != ProgressStatus.DONE
        scope.launch {
            val now = System.currentTimeMillis()
            // History first, then progress, so the screen refreshes after both are saved
            step.trackedKey?.let { key ->
                if (nowDone) dao.insertTracked(TrackedEntry(trackedKey = key, sessionId = sessionId))
                else dao.deleteTrackedForSession(key, sessionId)
            }
            dao.updateProgress(
                record.copy(
                    status = if (nowDone) ProgressStatus.DONE else ProgressStatus.PENDING,
                    updatedAt = now,
                    completedAt = if (nowDone) now else null
                )
            )
        }
    }

    val requiredLeaves = leaves.filter { it.required }
    val requiredDone = requiredLeaves.count { isDone(it.step.id) }
    val canFinish = requiredDone == requiredLeaves.size

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        TextButton(onClick = onBack) { Text("← Back to routine") }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Text(
            "$requiredDone of ${requiredLeaves.size} required steps done",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(16.dp))

        SoftCard {
            flat.forEach { f ->
                val isParent = f.step.children.isNotEmpty()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (f.depth * 24).dp)
                        .then(
                            if (!isParent) Modifier.clickable { toggle(f.step) } else Modifier
                        )
                ) {
                    if (isParent) {
                        Text(
                            f.step.label,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        Checkbox(
                            checked = isDone(f.step.id),
                            onCheckedChange = { toggle(f.step) }
                        )
                        Column {
                            Text(f.step.label)
                            val tags = listOfNotNull(
                                if (!f.required) "Optional" else null,
                                if (f.step.trackedKey != null) "Tracked" else null
                            ).joinToString(" · ")
                            if (tags.isNotEmpty()) {
                                Text(
                                    tags,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            f.step.trackedKey?.let { key ->
                                val last = lastTracked[key]
                                Text(
                                    if (last != null) "Last done: ${lastDoneFormat.format(last)}"
                                    else "Never recorded",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onDone,
            enabled = canFinish,
            modifier = Modifier.fillMaxWidth()
        ) { Text("Done") }
        if (!canFinish) {
            Text(
                "Finish the required steps to continue",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}