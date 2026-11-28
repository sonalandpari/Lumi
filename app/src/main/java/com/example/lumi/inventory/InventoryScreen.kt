package com.example.lumi.inventory

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.lumi.Aubergine
import com.example.lumi.SoftCard
import kotlinx.coroutines.launch

private enum class StatusFilter { ALL, EMPTY, AVAILABLE }

private fun normalize(name: String): String =
    name.trim().lowercase().replace(Regex("\\s+"), " ")

@Composable
fun InventoryScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val dao = remember { InventoryDatabase.get(context).inventoryDao() }
    val scope = rememberCoroutineScope()
    val items by remember { dao.observeCategory(InventoryCategory.ESSENTIALS) }
        .collectAsState(initial = emptyList())
    var input by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(StatusFilter.ALL) }
    var renaming by remember { mutableStateOf<InventoryItem?>(null) }
    var deleting by remember { mutableStateOf<InventoryItem?>(null) }

    val emptyCount = items.count { it.status == ItemStatus.EMPTY }
    val availableCount = items.size - emptyCount
    val shown = when (filter) {
        StatusFilter.ALL -> items
        StatusFilter.EMPTY -> items.filter { it.status == ItemStatus.EMPTY }
        StatusFilter.AVAILABLE -> items.filter { it.status != ItemStatus.EMPTY }
    }

    fun addItems() {
        val names = input.split(",", "\n")
            .map { it.trim().replace(Regex("\\s+"), " ") }
            .filter { it.isNotEmpty() }
        if (names.isEmpty()) return
        input = ""
        scope.launch {
            val known = items.map { normalize(it.name) }.toMutableSet()
            var added = 0
            var skipped = 0
            for (name in names) {
                val key = normalize(name)
                if (key in known) {
                    skipped++
                } else {
                    dao.insert(InventoryItem(name = name.replaceFirstChar { it.uppercase() }))
                    known.add(key)
                    added++
                }
            }
            val message = buildString {
                append("Added $added item${if (added == 1) "" else "s"}")
                if (skipped > 0) append(", skipped $skipped already on your list")
            }
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    fun toggle(item: InventoryItem) {
        scope.launch {
            val now = System.currentTimeMillis()
            val becomesEmpty = item.status != ItemStatus.EMPTY
            dao.update(
                item.copy(
                    status = if (becomesEmpty) ItemStatus.EMPTY else ItemStatus.AVAILABLE,
                    updatedAt = now,
                    lastEmptiedAt = if (becomesEmpty) now else item.lastEmptiedAt,
                    lastRestockedAt = if (!becomesEmpty) now else item.lastRestockedAt
                )
            )
        }
    }

    renaming?.let { item ->
        var newName by remember(item.id) { mutableStateOf(item.name) }
        AlertDialog(
            onDismissRequest = { renaming = null },
            title = { Text("Rename item") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val name = newName.trim().replace(Regex("\\s+"), " ")
                    if (name.isEmpty()) return@TextButton
                    if (items.any { it.id != item.id && normalize(it.name) == normalize(name) }) {
                        Toast.makeText(context, "You already have \"$name\"", Toast.LENGTH_SHORT).show()
                    } else {
                        scope.launch {
                            dao.update(item.copy(name = name, updatedAt = System.currentTimeMillis()))
                        }
                        renaming = null
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renaming = null }) { Text("Cancel") }
            }
        )
    }

    deleting?.let { item ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete this item?") },
            text = { Text(item.name) },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { dao.delete(item) }
                    deleting = null
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) { Text("Cancel") }
            }
        )
    }

    Column(modifier = modifier) {
        Text("Essentials", style = MaterialTheme.typography.headlineMedium, color = Aubergine)
        Text(
            "Toiletries and household things you use regularly",
            style = MaterialTheme.typography.bodySmall
        )
        Spacer(Modifier.height(12.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                label = { Text("Add items (separate with commas)") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { addItems() }),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(onClick = { addItems() }, enabled = input.isNotBlank()) { Text("Add") }
        }
        Spacer(Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = filter == StatusFilter.ALL,
                onClick = { filter = StatusFilter.ALL },
                label = { Text("All (${items.size})") }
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
            if (items.isEmpty()) {
                Text(
                    "No items yet. Add what you use regularly above, " +
                            "for example: face wash, moisturiser, shampoo."
                )
            } else if (shown.isEmpty()) {
                Text("Nothing here.")
            } else {
                SoftCard {
                    shown.forEachIndexed { index, item ->
                        if (index > 0) HorizontalDivider()
                        ItemRow(
                            item = item,
                            onToggle = { toggle(item) },
                            onRename = { renaming = item },
                            onDelete = { deleting = item }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ItemRow(
    item: InventoryItem,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    val isEmpty = item.status == ItemStatus.EMPTY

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
        Box {
            TextButton(onClick = { menuOpen = true }) { Text("⋯") }
            DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                DropdownMenuItem(
                    text = { Text("Rename") },
                    onClick = {
                        menuOpen = false
                        onRename()
                    }
                )
                DropdownMenuItem(
                    text = { Text("Delete") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    }
                )
            }
        }
    }
}