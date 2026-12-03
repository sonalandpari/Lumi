package com.example.lumi.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lumi.Aubergine
import com.example.lumi.SoftCard
import kotlinx.coroutines.launch

private fun statusesFor(kind: String): List<String> =
    if (kind == ItemKind.WEARABLE) {
        listOf(ItemStatus.AVAILABLE, ItemStatus.IN_USE, ItemStatus.LAUNDRY)
    } else {
        listOf(ItemStatus.AVAILABLE, ItemStatus.EMPTY)
    }

private fun statusLabel(status: String): String = when (status) {
    ItemStatus.AVAILABLE -> "Available"
    ItemStatus.IN_USE -> "In use"
    ItemStatus.LAUNDRY -> "Laundry"
    ItemStatus.EMPTY -> "Empty"
    else -> status
}

// The Inventory tab: a home of cards (one per section), and a list screen for the card you open
@Composable
fun InventoryScreen(modifier: Modifier = Modifier) {
    var openName by remember { mutableStateOf<String?>(null) }
    val open = Inventory.sections.firstOrNull { it.name == openName }

    BackHandler(enabled = open != null) { openName = null }

    if (open == null) {
        InventoryHome(onOpen = { openName = it.name }, modifier = modifier)
    } else {
        SectionScreen(section = open, onBack = { openName = null }, modifier = modifier)
    }
}

@Composable
private fun InventoryHome(onOpen: (CatalogSection) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val states by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    val stateById = states.associateBy { it.itemId }
    fun statusOf(item: CatalogItem) = stateById[item.id]?.status ?: ItemStatus.AVAILABLE

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text("Inventory", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Text("Tap a card to see what's inside", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))

        Inventory.sections.forEach { section ->
            val items = section.items
            val wearable = items.any { it.kind == ItemKind.WEARABLE }
            val summary = buildString {
                append("${items.size} item${if (items.size == 1) "" else "s"}")
                if (wearable) {
                    val inUse = items.count { statusOf(it) == ItemStatus.IN_USE }
                    val laundry = items.count { statusOf(it) == ItemStatus.LAUNDRY }
                    if (inUse > 0) append(" · $inUse in use")
                    if (laundry > 0) append(" · $laundry in laundry")
                } else {
                    val empty = items.count { statusOf(it) == ItemStatus.EMPTY }
                    if (empty > 0) append(" · $empty empty")
                }
            }
            SoftCard(modifier = Modifier.clickable { onOpen(section) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(section.emoji, fontSize = 36.sp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            section.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Aubergine
                        )
                        Text(summary, style = MaterialTheme.typography.bodySmall)
                    }
                    Text("›", fontSize = 28.sp, color = Aubergine)
                }
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SectionScreen(
    section: CatalogSection,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val scope = rememberCoroutineScope()
    val states by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf<String?>(null) } // null means All

    val kind = section.items.firstOrNull()?.kind ?: ItemKind.CONSUMABLE
    val stateById = states.associateBy { it.itemId }
    fun statusOf(item: CatalogItem) = stateById[item.id]?.status ?: ItemStatus.AVAILABLE
    val shown = if (filter == null) {
        section.items
    } else {
        section.items.filter { statusOf(it) == filter }
    }

    fun setStatus(item: CatalogItem, newStatus: String) {
        val current = stateById[item.id]
        val old = current?.status ?: ItemStatus.AVAILABLE
        if (newStatus == old) return
        scope.launch {
            val now = System.currentTimeMillis()
            dao.upsert(
                ItemState(
                    itemId = item.id,
                    status = newStatus,
                    updatedAt = now,
                    lastEmptiedAt = if (newStatus == ItemStatus.EMPTY) now else current?.lastEmptiedAt,
                    lastRestockedAt =
                        if (old == ItemStatus.EMPTY && newStatus == ItemStatus.AVAILABLE) now
                        else current?.lastRestockedAt,
                    // Washed clothes start fresh
                    wearCount =
                        if (old == ItemStatus.LAUNDRY && newStatus == ItemStatus.AVAILABLE) 0
                        else (current?.wearCount ?: 0),
                    lastWornAt = current?.lastWornAt
                )
            )
        }
    }

    Column(modifier = modifier) {
        TextButton(onClick = onBack) { Text("← Inventory") }
        Text(
            "${section.emoji} ${section.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = Aubergine
        )
        Spacer(Modifier.height(12.dp))

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            FilterChip(
                selected = filter == null,
                onClick = { filter = null },
                label = { Text("All (${section.items.size})") }
            )
            statusesFor(kind).forEach { status ->
                val count = section.items.count { statusOf(it) == status }
                FilterChip(
                    selected = filter == status,
                    onClick = { filter = status },
                    label = { Text("${statusLabel(status)} ($count)") }
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (section.items.isEmpty()) {
                Text("This section is empty. Add items in its catalog file, then press Run.")
            } else if (shown.isEmpty()) {
                Text("Nothing here.")
            } else {
                SoftCard {
                    shown.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider()
                        if (item.kind == ItemKind.WEARABLE) {
                            WearRow(
                                item = item,
                                state = stateById[item.id],
                                onSet = { setStatus(item, it) }
                            )
                        } else {
                            val isEmpty = statusOf(item) == ItemStatus.EMPTY
                            ConsumableRow(
                                item = item,
                                isEmpty = isEmpty,
                                onToggle = {
                                    setStatus(
                                        item,
                                        if (isEmpty) ItemStatus.AVAILABLE else ItemStatus.EMPTY
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConsumableRow(item: CatalogItem, isEmpty: Boolean, onToggle: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name)
            if (item.note.isNotBlank()) {
                Text(item.note, style = MaterialTheme.typography.bodySmall)
            }
        }
        if (isEmpty) {
            Button(onClick = onToggle) { Text("Empty") }
        } else {
            OutlinedButton(onClick = onToggle) { Text("Available") }
        }
    }
}

@Composable
private fun WearRow(item: CatalogItem, state: ItemState?, onSet: (String) -> Unit) {
    var menuOpen by remember { mutableStateOf(false) }
    val status = state?.status ?: ItemStatus.AVAILABLE
    val worn = state?.wearCount ?: 0
    val wornText = when {
        item.wearLimit != null -> "Worn $worn of ${item.wearLimit}"
        worn > 0 -> "Worn $worn times"
        else -> null
    }
    val details = listOfNotNull(
        wornText,
        item.place.ifBlank { null },
        item.note.ifBlank { null }
    ).joinToString(" · ")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(item.name)
            if (details.isNotEmpty()) {
                Text(details, style = MaterialTheme.typography.bodySmall)
            }
        }
        Box {
            if (status == ItemStatus.AVAILABLE) {
                OutlinedButton(onClick = { menuOpen = true }) { Text(statusLabel(status)) }
            } else {
                Button(onClick = { menuOpen = true }) { Text(statusLabel(status)) }
            }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                statusesFor(ItemKind.WEARABLE).forEach { option ->
                    DropdownMenuItem(
                        text = { Text(statusLabel(option)) },
                        onClick = {
                            menuOpen = false
                            onSet(option)
                        }
                    )
                }
            }
        }
    }
}