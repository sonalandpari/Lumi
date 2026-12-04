package com.example.lumi.routine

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
import com.example.lumi.Aubergine
import com.example.lumi.Oyster
import com.example.lumi.SoftCard
import com.example.lumi.inventory.OutfitCarouselScreen
import com.example.lumi.inventory.WearResult
import com.example.lumi.inventory.markOutfitWorn
import com.example.lumi.inventory.outfitProvider
import com.example.lumi.inventory.previewOutfitWorn
import com.example.lumi.inventory.releaseStaleInUse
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

private fun describe(result: WearResult): String {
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
    var checklistId by remember { mutableStateOf<String?>(null) }
    var carouselId by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<WearResult?>(null) }
    var summary by remember { mutableStateOf<WearResult?>(null) }
    var finishing by remember { mutableStateOf(false) }

    // Pieces still "In use" from an earlier day become Available again
    LaunchedEffect(Unit) { releaseStaleInUse(context) }

    BackHandler(enabled = timedId == null && checklistId == null && carouselId == null) {
        onBack()
    }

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

    // Saves the chosen outfit on the Dressing activity and marks it done
    fun setOutfit(activityId: String, outfitId: String) {
        val record = recordFor(activityId) ?: return
        scope.launch {
            val now = System.currentTimeMillis()
            dao.updateProgress(
                record.copy(
                    status = ProgressStatus.DONE,
                    choice = outfitId,
                    updatedAt = now,
                    completedAt = now
                )
            )
        }
    }

    val currentId = routine.activities.firstOrNull {
        (recordFor(it.id)?.status ?: ProgressStatus.PENDING) == ProgressStatus.PENDING
    }?.id
    val doneCount = records.count { it.stepId == null && it.status == ProgressStatus.DONE }
    val requiredDone = routine.activities
        .filter { it.required }
        .all { recordFor(it.id)?.status == ProgressStatus.DONE }

    // The outfit chosen in the Dressing step, if any
    val dressing = routine.activities.firstOrNull { it.kind is ActivityKind.InventorySelection }
    val chosenOutfit = dressing?.let { d ->
        outfitProvider.outfits().firstOrNull { it.id == recordFor(d.id)?.choice }
    }

    val timedActivity = routine.activities.firstOrNull { it.id == timedId }
    val timedKind = timedActivity?.kind as? ActivityKind.GuidedTimed
    val checklistActivity = routine.activities.firstOrNull { it.id == checklistId }
    val checklistKind = checklistActivity?.kind as? ActivityKind.Checklist
    val carouselActivity = routine.activities.firstOrNull { it.id == carouselId }

    confirm?.let { preview ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text("Finish your ${routine.name.lowercase()}?") },
            text = { Text(describe(preview)) },
            confirmButton = {
                TextButton(
                    enabled = !finishing,
                    onClick = {
                        scope.launch {
                            finishing = true
                            val result = if (chosenOutfit != null) {
                                markOutfitWorn(context, chosenOutfit)
                            } else {
                                WearResult(emptyList(), emptyList())
                            }
                            val session = dao.getSession(sessionId)
                            if (session != null) {
                                dao.updateSession(
                                    session.copy(
                                        status = SessionStatus.COMPLETED,
                                        completedAt = System.currentTimeMillis()
                                    )
                                )
                            }
                            confirm = null
                            summary = result
                            finishing = false
                        }
                    }
                ) { Text("Leave 🎒") }
            },
            dismissButton = {
                TextButton(onClick = { confirm = null }) { Text("Not yet") }
            }
        )
    }

    summary?.let { result ->
        AlertDialog(
            onDismissRequest = { },
            title = { Text("Have a great day! 🎒") },
            text = { Text(describe(result)) },
            confirmButton = {
                TextButton(onClick = {
                    summary = null
                    onBack()
                }) { Text("OK") }
            }
        )
    }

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
    } else if (checklistActivity != null && checklistKind != null) {
        ChecklistScreen(
            sessionId = sessionId,
            activityId = checklistActivity.id,
            title = checklistActivity.title,
            steps = checklistKind.steps,
            onDone = {
                setDone(checklistActivity.id, true)
                checklistId = null
            },
            onBack = { checklistId = null },
            modifier = modifier
        )
    } else if (carouselActivity != null) {
        OutfitCarouselScreen(
            outfits = outfitProvider.outfits(),
            onChosen = { outfit ->
                setOutfit(carouselActivity.id, outfit.id)
                // Natural flow: continue into the next activity if it is an unfinished checklist
                val index = routine.activities.indexOfFirst { it.id == carouselActivity.id }
                val next = routine.activities.getOrNull(index + 1)
                carouselId = null
                if (next != null && next.kind is ActivityKind.Checklist &&
                    recordFor(next.id)?.status != ProgressStatus.DONE
                ) {
                    checklistId = next.id
                }
            },
            onCancel = { carouselId = null },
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
                    val stepsTicked = records.count {
                        it.activityId == activity.id && it.stepId != null &&
                                it.status == ProgressStatus.DONE
                    }
                    val outfitName = if (activity.kind is ActivityKind.InventorySelection) {
                        outfitProvider.outfits().firstOrNull { it.id == record?.choice }
                            ?.let { "${it.emoji} ${it.name}" }
                    } else null
                    val subtitle =
                        if (status == ProgressStatus.DONE && doneAt != null) {
                            "${outfitName ?: "Done"} · ${doneFormat.format(doneAt)}"
                        } else {
                            "${kindLabel(activity.kind)} · " +
                                    (if (activity.required) "Required" else "Optional") +
                                    (if (activity.kind is ActivityKind.Checklist && stepsTicked > 0)
                                        " · $stepsTicked steps ticked" else "")
                        }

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
                        when (activity.kind) {
                            is ActivityKind.InventorySelection ->
                                if (status == ProgressStatus.DONE) {
                                    TextButton(onClick = { carouselId = activity.id }) { Text("Change") }
                                } else {
                                    Button(onClick = { carouselId = activity.id }) { Text("Choose") }
                                }
                            is ActivityKind.GuidedTimed ->
                                if (status == ProgressStatus.DONE) {
                                    TextButton(onClick = { setDone(activity.id, false) }) { Text("Undo") }
                                } else {
                                    Button(onClick = { timedId = activity.id }) { Text("Start") }
                                }
                            is ActivityKind.Checklist ->
                                if (status == ProgressStatus.DONE) {
                                    TextButton(onClick = { setDone(activity.id, false) }) { Text("Undo") }
                                } else {
                                    Button(onClick = { checklistId = activity.id }) { Text("Open") }
                                }
                            ActivityKind.SimpleAction ->
                                if (status == ProgressStatus.DONE) {
                                    TextButton(onClick = { setDone(activity.id, false) }) { Text("Undo") }
                                } else {
                                    Button(onClick = { setDone(activity.id, true) }) { Text("Done") }
                                }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
            }

            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        confirm = if (chosenOutfit != null) {
                            previewOutfitWorn(context, chosenOutfit)
                        } else {
                            WearResult(emptyList(), emptyList())
                        }
                    }
                },
                enabled = requiredDone && !finishing,
                modifier = Modifier.fillMaxWidth()
            ) { Text("Leave for college 🎒") }
            if (!requiredDone) {
                Text(
                    "Finish the required steps first",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}