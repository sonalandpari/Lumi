package com.example.lumi

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val LumiColors = lightColorScheme(
    primary = Rose,
    onPrimary = Color.White,
    primaryContainer = Oyster,
    onPrimaryContainer = Aubergine,
    secondary = Aubergine,
    onSecondary = Color.White,
    background = Blush,
    onBackground = Midnight,
    surface = Mist,
    onSurface = Midnight,
    surfaceVariant = Oyster,
    onSurfaceVariant = Aubergine,
    outline = Rose
)

@Composable
fun LumiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LumiColors, content = content)
}

@Preview(showBackground = true)
@Composable
fun PalettePreview() {
    LumiTheme {
        Column(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.background)
                .padding(16.dp)
        ) {
            Text("Lumi", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Oyster, Rose, Aubergine, Slate, Midnight).forEach {
                    Box(Modifier.size(48.dp).background(it))
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(onClick = {}) { Text("Add") }
            Spacer(Modifier.height(12.dp))
            Text("Rose text on blush (harder to read)", color = Rose)
            Text("Aubergine text on blush (easier to read)", color = Aubergine)
        }
    }
}