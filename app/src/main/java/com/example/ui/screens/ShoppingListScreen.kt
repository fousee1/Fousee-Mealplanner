package com.example.ui.screens

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.model.ShoppingItem
import com.example.ui.components.QuantityAdjustDialog
import com.example.ui.components.StatusPill
import com.example.viewmodel.MealPlannerUiState

@Composable
fun ShoppingListScreen(
    uiState: MealPlannerUiState,
    onToggleBought: (ShoppingItem, Double) -> Unit,
    onAddExtraItem: (String, String, Double, String) -> Unit,
    onImportKeepPaste: (String, String) -> Unit,
    onMoveToStore: (ShoppingItem, String) -> Unit,
    onClearChecked: () -> Unit,
    onShowBanner: (String) -> Unit = {}
) {
    val stores = uiState.household?.stores?.ifEmpty { SeedData.DEFAULT_STORES } ?: SeedData.DEFAULT_STORES
    var selectedStore by remember { mutableStateOf("Superstore") }
    var quickInput by remember { mutableStateOf("") }
    var showKeepDialog by remember { mutableStateOf(false) }
    var qtyAdjustItem by remember { mutableStateOf<ShoppingItem?>(null) }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            val items = parseVoiceItems(spoken)
            if (items.isNotEmpty()) {
                items.forEach { name -> onAddExtraItem(name, selectedStore, 1.0, "") }
                onShowBanner("Added by voice: ${items.joinToString(", ")}")
            } else {
                onShowBanner("Didn't catch any item name. Try again!")
            }
        }
    }

    val startVoiceAdd = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Say items for $selectedStore (e.g. milk and eggs)")
        }
        try {
            voiceLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            onShowBanner("Voice typing isn't available on this device.")
        }
    }

    val fullList = remember(uiState.planDays, uiState.meals, uiState.inventory, uiState.shoppingExtras) {
        uiState.buildShoppingList()
    }
    val remainingByStore = remember(fullList) {
        fullList.filter { !it.checked }.groupingBy { it.store }.eachCount()
    }
    val visibleItems = remember(fullList, selectedStore) {
        fullList.filter { it.store == selectedStore }
    }
    val unchecked = visibleItems.filter { !it.checked }
    val checked = visibleItems.filter { it.checked }

    val sections = remember(unchecked, selectedStore) {
        if (selectedStore == "Superstore") {
            val grouped = unchecked.groupBy { it.section }
            SeedData.SUPERSTORE_AISLES.mapNotNull { aisle ->
                grouped[aisle]?.takeIf { it.isNotEmpty() }?.let { aisle to it }
            } + grouped.entries
                .filter { it.key !in SeedData.SUPERSTORE_AISLES }
                .map { it.key to it.value }
        } else {
            if (unchecked.isEmpty()) emptyList() else listOf("To buy" to unchecked)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Header + Keep paste + Clear done
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Shopping List",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (selectedStore == "Superstore") "Sorted in Superstore walking order · Student pts Tue"
                            else "${unchecked.size} left at $selectedStore",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = { showKeepDialog = true },
                        modifier = Modifier.testTag("keep_paste_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentPaste,
                            contentDescription = "Paste from Google Keep",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (checked.isNotEmpty()) {
                        IconButton(
                            onClick = onClearChecked,
                            modifier = Modifier.testTag("clear_done_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear checked items",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Store selector chips
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(stores, key = { it }) { store ->
                        val count = remainingByStore[store] ?: 0
                        FilterChip(
                            selected = selectedStore == store,
                            onClick = { selectedStore = store },
                            label = { Text(if (count > 0) "$store ($count)" else store) },
                            modifier = Modifier.height(48.dp)
                        )
                    }
                }

                // Quick add input + Voice mic + Add button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = quickInput,
                        onValueChange = { quickInput = it },
                        placeholder = { Text("Add to $selectedStore…") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shopping_quick_add_input")
                    )
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { startVoiceAdd() }
                            .testTag("shopping_voice_add_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Mic,
                                contentDescription = "Add items by voice",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Button(
                        onClick = {
                            if (quickInput.isNotBlank()) {
                                onAddExtraItem(quickInput.trim(), selectedStore, 1.0, "")
                                quickInput = ""
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(54.dp)
                            .testTag("shopping_quick_add_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add item")
                    }
                }

                // 1-tap usual run-outs
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SeedData.QUICK_USUALS, key = { it }) { usual ->
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onAddExtraItem(usual, selectedStore, 1.0, "") }
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ $usual",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (visibleItems.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "Nothing left at $selectedStore",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "Plan a few dinners, add an item above, or paste a Google Keep list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Sectioned items (walking order for Superstore)
        sections.forEach { (sectionTitle, sectionItems) ->
            item(key = "hdr_$sectionTitle") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = sectionTitle.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${sectionItems.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(sectionItems, key = { it.id }) { item ->
                ShoppingItemRow(
                    item = item,
                    stores = stores,
                    onToggle = { onToggleBought(item, item.qty) },
                    onAdjustAndBuy = { qtyAdjustItem = item },
                    onMoveStore = { newStore -> onMoveToStore(item, newStore) }
                )
            }
        }

        if (checked.isNotEmpty()) {
            item(key = "hdr_in_cart") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "IN CART & ADDED TO PANTRY (${checked.size})",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = onClearChecked,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text("Clear done")
                    }
                }
            }
            items(checked, key = { "c_${it.id}" }) { item ->
                ShoppingItemRow(
                    item = item,
                    stores = stores,
                    onToggle = { onToggleBought(item, item.qty) },
                    onAdjustAndBuy = { qtyAdjustItem = item },
                    onMoveStore = { newStore -> onMoveToStore(item, newStore) }
                )
            }
        }
    }

    if (showKeepDialog) {
        KeepPasteDialog(
            storeName = selectedStore,
            onDismiss = { showKeepDialog = false },
            onImport = { text ->
                onImportKeepPaste(text, selectedStore)
                showKeepDialog = false
            }
        )
    }

    if (qtyAdjustItem != null) {
        val target = qtyAdjustItem!!
        QuantityAdjustDialog(
            itemName = target.name,
            initialQty = target.qty,
            unit = target.unit,
            onConfirm = { qty ->
                onToggleBought(target, qty)
                qtyAdjustItem = null
            },
            onDismiss = { qtyAdjustItem = null }
        )
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    stores: List<String>,
    onToggle: () -> Unit,
    onAdjustAndBuy: () -> Unit,
    onMoveStore: (String) -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (item.checked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (item.checked) 0.4f else 1f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onToggle() }
            .testTag("shopping_item_${item.id}")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Check circle (48.dp touch target)
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable { onToggle() },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (item.checked) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        2.dp,
                        if (item.checked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier.size(26.dp)
                ) {
                    if (item.checked) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Bought",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val qtyLabel = buildString {
                        append(MealPlannerUiState.formatQty(if (item.checked) (item.boughtQty ?: item.qty) else item.qty))
                        if (item.unit.isNotBlank()) append(" ${item.unit}")
                    }
                    StatusPill(
                        text = qtyLabel,
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.sourceNote.isNotBlank()) {
                        Text(
                            text = item.sourceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!item.checked) {
                IconButton(onClick = onAdjustAndBuy) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Adjust quantity bought",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Rounded.MoreVert,
                        contentDescription = "Move store options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    stores.filter { it != item.store }.forEach { otherStore ->
                        DropdownMenuItem(
                            text = { Text("Move to $otherStore") },
                            onClick = {
                                menuExpanded = false
                                onMoveStore(otherStore)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun KeepPasteDialog(
    storeName: String,
    onDismiss: () -> Unit,
    onImport: (String) -> Unit
) {
    var rawText by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Paste from Google Keep") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Google Keep doesn't have an open personal API, so copy your list from Keep and paste it here. Checked/struck lines (~~like this~~) are skipped automatically.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    placeholder = { Text("- Eggs\n- Oat milk\n~~Bread~~") },
                    minLines = 5,
                    maxLines = 10,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("keep_paste_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onImport(rawText) },
                enabled = rawText.isNotBlank(),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("keep_paste_confirm_button")
            ) {
                Text("Add to $storeName")
            }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) {
                Text("Cancel")
            }
        }
    )
}

/** Splits spoken grocery phrases like "milk, eggs, and bananas" into individual item names. */
private fun parseVoiceItems(spoken: String): List<String> {
    if (spoken.isBlank()) return emptyList()
    val cleaned = spoken
        .replace(Regex("^(add|buy|get|we need)\\s+", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+(to the list|to my list|please)$", RegexOption.IGNORE_CASE), "")
        .trim()
    if (cleaned.isBlank()) return emptyList()
    val rawParts = cleaned
        .split(Regex("\\s*,\\s*|\\s+and\\s+", RegexOption.IGNORE_CASE))
        .map { it.trim().replaceFirstChar { c -> c.uppercaseChar() } }
        .filter { it.length >= 2 }
    return rawParts.ifEmpty { listOf(cleaned.replaceFirstChar { it.uppercaseChar() }) }
}

