package com.example.lumi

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private val allRoutines = listOf(RoutineCatalog.morning)
private val startedFormat = SimpleDateFormat("h:mm a", Locale.getDefault())

// Starts a session (or returns the one already running) and creates one progress row per activity
suspend fun startRoutineSession(context: Context, routine: RoutineDefinition): Long {
    val dao = RoutinesDatabase.get(context).routineDao()
    val existing = dao.getActiveSession(routine.id)
    if (existing != null) return existing.id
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
    Column(modifier = modifier) {
        Text("Routines", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(vertical = 16.dp)
        ) {
            items(allRoutines, key = { it.id }) { routine ->
                RoutineCard(routine)
            }
        }
    }
}

@Composable
private fun RoutineCard(routine: RoutineDefinition) {
    val context = LocalContext.current
    val dao = remember { RoutinesDatabase.get(context).routineDao() }
    val scope = rememberCoroutineScope()
    val active by remember(routine.id) { dao.observeActiveSession(routine.id) }
        .collectAsState(initial = null)

    SoftCard {
        Text(routine.name, style = MaterialTheme.typography.titleLarge, color = Aubergine)
        Text(scheduleText(routine.schedule), style = MaterialTheme.typography.bodyMedium)
        Text("${routine.activities.size} activities", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        val session = active
        if (session == null) {
            Text("Ready")
            Button(onClick = {
                scope.launch { startRoutineSession(context, routine) }
            }) { Text("Start") }
        } else {
            Text("In progress · started ${startedFormat.format(session.startedAt)}")
            TextButton(onClick = {
                scope.launch {
                    dao.updateSession(session.copy(status = SessionStatus.ABANDONED))
                }
            }) { Text("Reset (testing)") }
        }
    }
}