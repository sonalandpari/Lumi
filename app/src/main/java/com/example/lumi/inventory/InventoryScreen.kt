package com.example.lumi.inventory

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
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
import com.example.lumi.Oyster
import com.example.lumi.SoftCard
import kotlinx.coroutines.launch

private enum class StatusFilter { ALL, EMPTY, AVAILABLE }

// The Inventory tab: a home of category cards, and a list screen for the card you open
@Composable
fun InventoryScreen(modifier: Modifier = Modifier) {
    var openId by remember { mutableStateOf<String?>(null) }
    val open = InventoryCategories.all.firstOrNull { it.id == openId }

    BackHandler(enabled = open != null) { openId = null }

    if (open == null) {
        InventoryHome(onOpen = { openId = it.id }, modifier = modifier)
    } else {
        CategoryScreen(category = open, onBack = { openId = null }, modifier = modifier)
    }
}

@Composable
private fun InventoryHome(onOpen: (CatalogCategory) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val states by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    val stateById = states.associateBy { it.itemId }

    Column(modifier = modifier.verticalScroll(rememberScrollState())) {
        Text("Inventory", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Text("Tap a category to see what's inside", style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(16.dp))

        InventoryCategories.all.forEach { category ->
            val items = category.items
            val emptyCount = items.count { stateById[it.id]?.status == ItemStatus.EMPTY }
            val summary = buildString {
                append("${items.size} item${if (items.size == 1) "" else "s"}")
                if (emptyCount > 0) append(" · $emptyCount empty")
            }
            SoftCard(modifier = Modifier.clickable { onOpen(category) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(category.emoji, fontSize = 36.sp)
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            category.name,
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
private fun CategoryScreen(
    category: CatalogCategory,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val scope = rememberCoroutineScope()
    val states by remember { dao.observeAll() }.collectAsState(initial = emptyList())
    var filter by remember { mutableStateOf(StatusFilter.ALL) }

    val sections = remember(category.id) { category.sections.filter { it.items.isNotEmpty() } }
    val allItems = remember(category.id) { sections.flatMap { it.items } }
    val stateById = states.associateBy { it.itemId }
    fun isEmpty(item: CatalogItem) = stateById[item.id]?.status == ItemStatus.EMPTY
    fun matches(item: CatalogItem) = when (filter) {
        StatusFilter.ALL -> true
        StatusFilter.EMPTY -> isEmpty(item)
        StatusFilter.AVAILABLE -> !isEmpty(item)
    }

    val emptyCount = allItems.count { isEmpty(it) }
    val availableCount = allItems.size - emptyCount
    val visibleSections = sections
        .map { it to it.items.filter { item -> matches(item) } }
        .filter { it.second.isNotEmpty() }

    fun toggle(item: CatalogItem) {
        scope.launch {
            val now = System.currentTimeMillis()
            val current = stateById[item.id]
            val becomesEmpty = current?.status != ItemStatus.EMPTY
            dao.upsert(
                ItemState(
                    itemId = item.id,
                    status = if (becomesEmpty) ItemStatus.EMPTY else ItemStatus.AVAILABLE,
                    updatedAt = now,
                    lastEmptiedAt = if (becomesEmpty) now else current?.lastEmptiedAt,
                    lastRestockedAt = if (!becomesEmpty) now else current?.lastRestockedAt
                )
            )
        }
    }

    Column(modifier = modifier) {
        TextButton(onClick = onBack) { Text("← Inventory") }
        Text(
            "${category.emoji} ${category.name}",
            style = MaterialTheme.typography.headlineMedium,
            color = Aubergine
        )
        Text(
            "Tap an item's button when you run out or restock",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == StatusFilter.ALL,
                onClick = { filter = StatusFilter.ALL },
                label = { Text("All (${allItems.size})") }
            )
            FilterChip(
                selected = filter == StatusFilter.EMPTY,
                onClick = { filter = StatusFilter.EMPTY },
                label = { Text("Empty ($emptyCount)") }
            )
            FilterChip(
                selected = filter == StatusFilter.AVAILABLE,
                onClick = { filter = StatusFilter.AVAILABLE },
                label = { Text("Available ($availableCount)") }
            )
        }
        Spacer(Modifier.height(12.dp))

        Column(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            if (allItems.isEmpty()) {
                Text("This category is empty. Add items in its catalog file, then press Run.")
            } else if (visibleSections.isEmpty()) {
                Text("Nothing here.")
            } else {
                visibleSections.forEach { (section, sectionItems) ->
                    GroupLabel(section.name)
                    Spacer(Modifier.height(6.dp))
                    SoftCard {
                        sectionItems.forEachIndexed { index, item ->
                            if (index > 0) HorizontalDivider()
                            ItemRow(
                                item = item,
                                isEmpty = isEmpty(item),
                                onToggle = { toggle(item) }
                            )
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(name: String) {
    Box(
        modifier = Modifier
            .background(Oyster, RoundedCornerShape(50))
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Text(
            name.uppercase(),
            style = MaterialTheme.typography.labelLarge,
            color = Aubergine
        )
    }
}

@Composable
private fun ItemRow(item: CatalogItem, isEmpty: Boolean, onToggle: () -> Unit) {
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