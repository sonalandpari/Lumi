package com.example.lumi.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumi.Aubergine
import com.example.lumi.Oyster
import com.example.lumi.SoftCard
import kotlin.math.absoluteValue

@Composable
fun OutfitCarouselScreen(
    outfits: List<Outfit>,
    onChosen: (Outfit) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    // Outfits that are unavailable (for example in the laundry) are not offered
    val available = outfits.filter { it.unavailableReason == null }
    val hidden = outfits.size - available.size
    val pagerState = rememberPagerState(pageCount = { available.size })

    BackHandler { onCancel() }

    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = onCancel) { Text("← Back") }
        }
        Text("Choose your outfit", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Text("Swipe to browse", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(24.dp))

        if (available.isEmpty()) {
            Text("No outfits available right now.")
        } else {
            HorizontalPager(
                state = pagerState,
                contentPadding = PaddingValues(horizontal = 56.dp),
                pageSpacing = 16.dp,
                modifier = Modifier.fillMaxWidth()
            ) { page ->
                val outfit = available[page]
                // 0 for the centred card, up to 1 for cards further away
                val distance = ((pagerState.currentPage - page) +
                        pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                Box(
                    modifier = Modifier.graphicsLayer {
                        val scale = 1f - 0.15f * distance
                        scaleX = scale
                        scaleY = scale
                        alpha = 1f - 0.4f * distance
                    }
                ) {
                    SoftCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(260.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(outfit.emoji, fontSize = 72.sp)
                            Spacer(Modifier.height(8.dp))
                            Text(
                                outfit.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = Aubergine
                            )
                            Spacer(Modifier.height(8.dp))
                            outfit.items.forEach { Text("• $it") }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                available.indices.forEach { i ->
                    val selected = i == pagerState.currentPage
                    Box(
                        modifier = Modifier
                            .size(if (selected) 10.dp else 8.dp)
                            .background(if (selected) Aubergine else Oyster, CircleShape)
                    )
                }
            }
            if (hidden > 0) {
                Spacer(Modifier.height(8.dp))
                Text(
                    "$hidden outfit${if (hidden > 1) "s" else ""} hidden (in laundry)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(24.dp))
            Button(onClick = { onChosen(available[pagerState.currentPage]) }) {
                Text("Choose this outfit")
            }
        }
    }
}