package com.example.lumi.routine

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumi.Aubergine
import com.example.lumi.Rose
import com.example.lumi.SoftCard
import kotlinx.coroutines.delay

private enum class TimerPhase { COUNTDOWN, RUNNING, FINISHED }

@Composable
fun GuidedTimedScreen(
    title: String,
    kind: ActivityKind.GuidedTimed,
    onFinished: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var phase by remember { mutableStateOf(TimerPhase.COUNTDOWN) }
    var countdownLeft by remember { mutableIntStateOf(kind.countdownSeconds) }
    var sectionIndex by remember { mutableIntStateOf(0) }
    var secondsLeft by remember { mutableIntStateOf(kind.sections.first().seconds) }
    var showLeaveDialog by remember { mutableStateOf(false) }

    // Back gesture asks first instead of leaving straight away
    BackHandler { showLeaveDialog = true }

    // Keep the screen awake while the timer is on screen
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    // The timer pauses while the "Stop brushing?" question is open
    LaunchedEffect(Unit) {
        while (countdownLeft > 0) {
            delay(1000)
            if (!showLeaveDialog) countdownLeft--
        }
        phase = TimerPhase.RUNNING
        for (i in kind.sections.indices) {
            sectionIndex = i
            secondsLeft = kind.sections[i].seconds
            while (secondsLeft > 0) {
                delay(1000)
                if (!showLeaveDialog) secondsLeft--
            }
        }
        phase = TimerPhase.FINISHED
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = { showLeaveDialog = false },
            title = { Text("Stop brushing?") },
            text = { Text("The timer is paused. If you stop, you'll start again from the beginning.") },
            confirmButton = {
                TextButton(onClick = { showLeaveDialog = false }) { Text("Keep brushing") }
            },
            dismissButton = {
                TextButton(onClick = onCancel) { Text("Stop") }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { showLeaveDialog = true }) { Text("✕ Cancel") }
        }
        Text(title, style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Spacer(Modifier.height(24.dp))

        SoftCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                when (phase) {
                    TimerPhase.COUNTDOWN -> {
                        Text("Get ready", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "$countdownLeft",
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Bold,
                            color = Rose
                        )
                    }

                    TimerPhase.RUNNING -> {
                        val section = kind.sections[sectionIndex]
                        Text(
                            "Section ${sectionIndex + 1} of ${kind.sections.size}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            section.label,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Aubergine
                        )
                        Text(
                            "$secondsLeft",
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Bold,
                            color = Rose
                        )
                        LinearProgressIndicator(
                            progress = { 1f - secondsLeft.toFloat() / section.seconds },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    TimerPhase.FINISHED -> {
                        Text(
                            "All done! 🦷",
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = Aubergine
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(onClick = onFinished) { Text("Done") }
                    }
                }
            }
        }

        if (phase != TimerPhase.FINISHED) {
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onFinished) { Text("Done early") }
        }

        Spacer(Modifier.height(24.dp))

        SoftCard {
            kind.sections.forEachIndexed { i, section ->
                val isCurrent = phase == TimerPhase.RUNNING && i == sectionIndex
                val marker = when (phase) {
                    TimerPhase.COUNTDOWN -> "⚪"
                    TimerPhase.RUNNING ->
                        if (i < sectionIndex) "✅" else if (i == sectionIndex) "▶️" else "⚪"

                    TimerPhase.FINISHED -> "✅"
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    Text(marker)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        section.label,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }
    }
}