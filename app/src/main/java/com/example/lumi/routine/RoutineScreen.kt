package com.example.lumi.routine

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.lumi.Aubergine
import com.example.lumi.SoftCard
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val startedFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

private data class OpenSession(val sessionId: Long, val routine: RoutineDefinition)

private fun startOfToday(): Long {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, 0)
    cal.set(Calendar.MINUTE, 0)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)
    return cal.timeInMillis
}

// Starts today's session. A session left open from an earlier day is closed quietly.
suspend fun startRoutineSession(context: Context, routine: RoutineDefinition): Long {
    val dao = RoutinesDatabase.get(context).routineDao()
    val existing = dao.getActiveSession(routine.id)
    if (existing != null) {
        if (existing.startedAt >= startOfToday()) return existing.id
        dao.updateSession(existing.copy(status = SessionStatus.ABANDONED))
    }
    val sessionId = dao.insertSession(RoutineSession(routineId = routine.id))
    routine.activities.forEach { activity ->
        dao.insertProgress(ProgressRecord(sessionId = sessionId, activityId = activity.id))
    }
    return sessionId
}

private fun scheduleText(s: RoutineSchedule): String {
    val cal = Calendar.getInstance()
    cal.set(Calendar.HOUR_OF_DAY, s.hour)
    cal.set(Calendar.MINUTE, s.minute)
    val time = startedFormat.format(cal.time)
    val days = if (s.daysOfWeek.size == 7) {
        "every day"
    } else {
        listOf(
            Calendar.MONDAY to "Mon", Calendar.TUESDAY to "Tue", Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu", Calendar.FRIDAY to "Fri", Calendar.SATURDAY to "Sat",
            Calendar.SUNDAY to "Sun"
        ).filter { it.first in s.daysOfWeek }.joinToString(", ") { it.second }
    }
    return "⏰ $time · $days"
}

@Composable
fun RoutinesScreen(modifier: Modifier = Modifier) {
    var openSession by remember { mutableStateOf<OpenSession?>(null) }
    val open = openSession

    if (open != null) {
        RoutineSessionScreen(
            sessionId = open.sessionId,
            routine = open.routine,
            onBack = { openSession = null },
            modifier = modifier
        )
    } else {
        Column(modifier = modifier) {
            Text("Routines", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(vertical = 16.dp)
            ) {
                items(RoutineCatalog.all, key = { it.id }) { routine ->
                    RoutineCard(
                        routine = routine,
                        onOpen = { sessionId -> openSession = OpenSession(sessionId, routine) }
                    )
                }
            }
        }
    }
}

@Composable
private fun RoutineCard(routine: RoutineDefinition, onOpen: (Long) -> Unit) {
    val context = LocalContext.current
    val dao = remember { RoutinesDatabase.get(context).routineDao() }
    val scope = rememberCoroutineScope()
    val active by remember(routine.id) { dao.observeActiveSession(routine.id) }
        .collectAsState(initial = null)
    // A session left open from an earlier day counts as not started today
    val session = active?.takeIf { it.startedAt >= startOfToday() }

    SoftCard {
        Text(
            "${routine.emoji} ${routine.name}",
            style = MaterialTheme.typography.titleLarge,
            color = Aubergine
        )
        Text(scheduleText(routine.schedule), style = MaterialTheme.typography.bodyMedium)
        Text("${routine.activities.size} activities", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        if (session == null) {
            Text("Ready")
            Button(onClick = {
                scope.launch {
                    val id = startRoutineSession(context, routine)
                    onOpen(id)
                }
            }) { Text("Start") }
        } else {
            Text("In progress · started ${startedFormat.format(session.startedAt)}")
            Button(onClick = { onOpen(session.id) }) { Text("Continue") }
            TextButton(onClick = {
                scope.launch {
                    dao.updateSession(session.copy(status = SessionStatus.ABANDONED))
                }
            }) { Text("Start over") }
        }
    }
}