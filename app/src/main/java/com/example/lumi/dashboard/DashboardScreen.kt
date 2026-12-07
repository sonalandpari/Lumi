package com.example.lumi.dashboard

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.lumi.Aubergine
import com.example.lumi.SoftCard
import com.example.lumi.assistant.ChatBox
import com.example.lumi.season.ExamSeason
import java.text.SimpleDateFormat
import java.util.Locale

private fun whenText(daysLeft: Int): String = when (daysLeft) {
    0 -> "today"
    1 -> "tomorrow"
    else -> "in $daysLeft days"
}

@Composable
private fun NextMilestoneCard() {
    val upcoming = remember { ExamSeason.upcoming(System.currentTimeMillis()) }
    val format = remember { SimpleDateFormat("EEE d MMM", Locale.getDefault()) }

    SoftCard {
        Text("📚 Coming up", style = MaterialTheme.typography.titleSmall, color = Aubergine)
        val first = upcoming.firstOrNull()
        if (first == null) {
            Text("No dated milestones ahead.", style = MaterialTheme.typography.bodyMedium)
        } else {
            Text(
                first.milestone.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                "${format.format(first.milestone.startMillis())} · ${whenText(first.daysLeft)}",
                style = MaterialTheme.typography.bodyMedium
            )
            upcoming.getOrNull(1)?.let { second ->
                Text(
                    "Then: ${second.milestone.title} · ${format.format(second.milestone.startMillis())}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        ExamSeason.undated.forEach {
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun DashboardScreen(onOpenDetailed: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(16.dp)
    ) {
        Text("Dashboard", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        NextMilestoneCard()
        Spacer(Modifier.height(12.dp))
        ChatBox(modifier = Modifier.weight(1f))
        Spacer(Modifier.height(12.dp))
        Button(onClick = onOpenDetailed, modifier = Modifier.fillMaxWidth()) {
            Text("Detailed View")
        }
    }
}