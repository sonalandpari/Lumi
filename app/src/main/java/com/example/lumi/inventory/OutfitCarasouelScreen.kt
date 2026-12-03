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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumi.Aubergine
import com.example.lumi.Oyster
import com.example.lumi.SoftCard
import kotlin.math.absoluteValue

private fun statusNote(status: String): String = when (status) {
    ItemStatus.LAUNDRY -> "in the laundry"
    ItemStatus.IN_USE -> "already in use"
    else -> "not available"
}

private fun emojiFor(piece: CatalogItem): String =
    Inventory.sections.firstOrNull { it.name == piece.group }?.emoji ?: "👚"

@Composable
fun OutfitCarouselScreen(
    outfits: List<Outfit>,
    onChosen: (Outfit) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val states by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    val statusById = states.associate { it.itemId to it.status }
    fun statusOf(piece: CatalogItem) = statusById[piece.id] ?: ItemStatus.AVAILABLE
    fun blockers(outfit: Outfit) = outfit.pieces.filter { statusOf(it) != ItemStatus.AVAILABLE }

    val pagerState = rememberPagerState(pageCount = { outfits.size })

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
        Spacer(Modifier.height(12.dp))

        if (outfits.isEmpty()) {
            Text("No outfits yet. Add some in Outfits.kt.")
        } else {
            val current = outfits[pagerState.currentPage.coerceIn(0, outfits.size - 1)]
            val currentBlockers = blockers(current)

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 56.dp),
                    pageSpacing = 16.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val outfit = outfits[page]
                    val distance = ((pagerState.currentPage - page) +
                            pagerState.currentPageOffsetFraction).absoluteValue.coerceIn(0f, 1f)
                    val problems = blockers(outfit).size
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
                                modifier = Modifier.fillMaxWidth().height(170.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(outfit.emoji, fontSize = 64.sp)
                                Text(
                                    outfit.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Aubergine
                                )
                                Text(
                                    if (problems == 0) "✓ Everything is ready"
                                    else "$problems piece${if (problems == 1) "" else "s"} not available",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    outfits.indices.forEach { i ->
                        val selected = i == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .size(if (selected) 10.dp else 8.dp)
                                .background(if (selected) Aubergine else Oyster, CircleShape)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))
                Text(
                    "What ${current.name} is made of",
                    style = MaterialTheme.typography.titleMedium,
                    color = Aubergine
                )
                Spacer(Modifier.height(8.dp))
                current.pieces.forEach { piece ->
                    val status = statusOf(piece)
                    val ok = status == ItemStatus.AVAILABLE
                    SoftCard(modifier = Modifier.alpha(if (ok) 1f else 0.4f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // This square is where the piece's image goes later
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Oyster, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emojiFor(piece), fontSize = 24.sp)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(piece.name)
                                if (!ok) {
                                    Text(
                                        statusNote(status),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            Spacer(Modifier.height(8.dp))
            if (currentBlockers.isNotEmpty()) {
                Text(
                    "Can't choose yet: " + currentBlockers.joinToString {
                        "${it.name} (${statusNote(statusOf(it))})"
                    },
                    style = MaterialTheme.typography.bodySmall
                )
                Spacer(Modifier.height(4.dp))
            }
            Button(
                onClick = { onChosen(current) },
                enabled = currentBlockers.isEmpty()
            ) { Text("Choose this outfit") }
            Spacer(Modifier.height(8.dp))
        }
    }
}