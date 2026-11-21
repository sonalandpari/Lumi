package com.example.lumi

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.softRaised(
    shape: Shape = RoundedCornerShape(20.dp),
    elevation: Dp = 8.dp
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Rose.copy(alpha = 0.30f),
        spotColor = Rose.copy(alpha = 0.40f)
    )
    .background(Mist, shape)
    .border(1.dp, Color.White.copy(alpha = 0.7f), shape)

@Composable
fun SoftCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .softRaised()
            .padding(16.dp)
    ) {
        content()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFF3DEE7)
@Composable
fun SoftCardPreview() {
    LumiTheme {
        Column(modifier = Modifier.padding(24.dp)) {
            SoftCard {
                Text("Refill face cream", style = MaterialTheme.typography.titleMedium)
                Text("Today · 7:30 PM", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}