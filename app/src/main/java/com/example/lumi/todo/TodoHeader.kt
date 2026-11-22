package com.example.lumi.todo

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun TodoHeader(modifier: Modifier = Modifier) {
    val date = remember {
        SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(System.currentTimeMillis())
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth()
    ) {
        Text("🦊", fontSize = 48.sp)
        Spacer(Modifier.width(12.dp))
        Column {
            Text("To-Do", style = MaterialTheme.typography.headlineMedium, color = _root_ide_package_.com.example.lumi.Aubergine)
            Text(date, style = MaterialTheme.typography.bodyMedium)
            Text(
                "Let's get a few things done.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3DEE7)
@Composable
fun TodoHeaderPreview() {
    _root_ide_package_.com.example.lumi.LumiTheme { TodoHeader(modifier = Modifier.padding(16.dp)) }
}