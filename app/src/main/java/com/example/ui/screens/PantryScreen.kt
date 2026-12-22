package com.example.ui.screens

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SeedData
import com.example.model.InventoryItem
import com.example.ui.components.ExpiryDatePickerDialog
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.GoldenStar
import com.example.ui.theme.OnGoldenContainer
import com.example.viewmodel.MealPlannerUiState
import java.util.Calendar
import java.util.Locale

@Composable
fun PantryScreen(
    uiState: MealPlannerUiState,
    onAdjustQty: (String, Double) -> Unit,
    onToggleStapleHave: (String) -> Unit,
    onMarkStapleOutAndAdd: (InventoryItem) -> Unit,
    onAddOrUpdateItem: (String, Double, String, Boolean, String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Exact Stock, 1 = Staples
    var showAddDialog by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InventoryItem?>(null) }

    val exactStock = remember(uiState.inventory) {
        uiState.inventory.filter { !it.stapleFlag }.sortedWith(
            compareBy(
                { if (it.expiryDate.isBlank()) 9999 else (SeedData.daysUntilIso(it.expiryDate) ?: 9999) },
                { it.name.lowercase() }
            )
        )
    }
    val staples = remember(uiState.inventory) {
        uiState.inventory.filter { it.stapleFlag }.sortedBy { it.name.lowercase() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pantry & Expiry",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Track exact quantities and expiry dates here. Checking off groceries adds them; cooking deducts exact amounts.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = tabIndex == 0,
                            onClick = { tabIndex = 0 },
                            label = { Text("Exact Stock (${exactStock.size})") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pantry_tab_stock")
                        )
                        FilterChip(
                            selected = tabIndex == 1,
                            onClick = { tabIndex = 1 },
                            label = { Text("Staples (${staples.size})") },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("pantry_tab_staples")
                        )
                    }
                }
            }

            if (tabIndex == 0) {
                // Expiry Tracking Summary Card
                item {
                    val expSoonCount = uiState.expiringSoon.size
                    val trackedCount = exactStock.count { it.expiryDate.isNotBlank() }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (expSoonCount > 0) GoldenContainer else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Expiry tracker: $trackedCount / ${exactStock.size} dated",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = if (expSoonCount > 0) OnGoldenContainer else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = if (expSoonCount > 0) "$expSoonCount item(s) expiring within 30 days"
                                    else "Tap any item or + Quick Add below to track expiry dates.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Expiry tracker",
                                tint = if (expSoonCount > 0) GoldenStar else MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 1-tap Common Pantry Items quick-add bar
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Quick-add what's in your kitchen:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(SeedData.COMMON_PANTRY_ITEMS, key = { it.first }) { (name, qty, unit) ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { onAddOrUpdateItem(name, qty, unit, false, "") }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text("+ $name", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                if (exactStock.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Kitchen,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text("Your exact stock is empty", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap any quick-add chip above, press + Add item, or check items off your Shopping List.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(exactStock, key = { it.id }) { item ->
                        ExactStockRow(
                            item = item,
                            onMinus = { onAdjustQty(item.id, -1.0) },
                            onPlus = { onAdjustQty(item.id, 1.0) },
                            onEdit = { editingItem = item }
                        )
                    }
                }
            } else {
                item {
                    Text(
                        text = "Long-lasting staples (oil, flour, spices) aren't tracked by amount — just whether you still have them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
                items(staples, key = { it.id }) { staple ->
                    StapleRow(
                        item = staple,
                        onToggleHave = { onToggleStapleHave(staple.id) },
                        onAddToList = { onMarkStapleOutAndAdd(staple) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add item") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("pantry_add_fab")
        )
    }

    if (showAddDialog || editingItem != null) {
        AddEditPantryDialog(
            existing = editingItem,
            defaultStaple = tabIndex == 1,
            onDismiss = {
                showAddDialog = false
                editingItem = null
            },
            onSave = { name, qty, unit, isStaple, expiry ->
                onAddOrUpdateItem(name, qty, unit, isStaple, expiry)
                showAddDialog = false
                editingItem = null
            }
        )
    }
}

@Composable
private fun ExactStockRow(
    item: InventoryItem,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onEdit: () -> Unit
) {
    val daysLeft = if (item.expiryDate.isNotBlank()) SeedData.daysUntilIso(item.expiryDate) else null
    val isExpiringSoon = daysLeft != null && daysLeft <= 30

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (isExpiringSoon) 1.5.dp else 1.dp,
            if (isExpiringSoon) GoldenStar else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { onEdit() }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (daysLeft != null) {
                        StatusPill(
                            text = when {
                                daysLeft < 0 -> "Expired"
                                daysLeft == 0 -> "Expires today"
                                daysLeft <= 30 -> "Exp in ${daysLeft}d"
                                else -> "Exp ${item.expiryDate}"
                            },
                            containerColor = if (isExpiringSoon) GoldenContainer
                            else MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = if (isExpiringSoon) OnGoldenContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            icon = if (isExpiringSoon) Icons.Rounded.WarningAmber else null
                        )
                    } else {
                        StatusPill(
                            text = "Tap to set expiry",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            icon = Icons.Rounded.CalendarMonth
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                IconButton(
                    onClick = onMinus,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease ${item.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = buildString {
                        append(MealPlannerUiState.formatQty(item.qty))
                        if (item.unit.isNotBlank()) append(" ${item.unit}")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onPlus,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase ${item.name}",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun StapleRow(
    item: InventoryItem,
    onToggleHave: () -> Unit,
    onAddToList: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f)
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (item.haveStaple) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(38.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onToggleHave() }
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (item.haveStaple) "Have it" else "Running low",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (item.haveStaple) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                IconButton(onClick = onAddToList) {
                    Icon(
                        imageVector = Icons.Rounded.AddShoppingCart,
                        contentDescription = "Add ${item.name} to Superstore list",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AddEditPantryDialog(
    existing: InventoryItem?,
    defaultStaple: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, Boolean, String) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var qtyText by remember(existing) {
        mutableStateOf(
            if (existing == null || existing.qty == 0.0) "1"
            else MealPlannerUiState.formatQty(existing.qty)
        )
    }
    var unit by remember(existing) { mutableStateOf(existing?.unit ?: "") }
    var isStaple by remember(existing) { mutableStateOf(existing?.stapleFlag ?: defaultStaple) }
    var expiryDate by remember(existing) { mutableStateOf(existing?.expiryDate ?: "") }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Add Pantry item" else "Edit ${existing.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Item name") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pantry_dialog_name_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Long-lasting staple (no qty)", style = MaterialTheme.typography.bodySmall)
                    Switch(checked = isStaple, onCheckedChange = { isStaple = it })
                }

                if (!isStaple) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = qtyText,
                            onValueChange = { qtyText = it },
                            label = { Text("Quantity") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = unit,
                            onValueChange = { unit = it },
                            label = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it },
                            label = { Text("Expiry (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(
                            onClick = { showDatePicker = true },
                            modifier = Modifier.height(54.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = "Pick expiry date")
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(7 to "+7d", 14 to "+14d", 30 to "+30d", 90 to "+90d", 180 to "+6m", 365 to "+1y")) { (days, lbl) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(50))
                                    .clickable { expiryDate = isoDaysFromNow(days) }
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        qtyText.toDoubleOrNull() ?: 1.0,
                        unit.trim(),
                        isStaple,
                        expiryDate.trim()
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("pantry_dialog_save_button")
            ) { Text("Save") }
        },
        dismissButton = {
            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier.height(48.dp)
            ) { Text("Cancel") }
        }
    )

    if (showDatePicker) {
        ExpiryDatePickerDialog(
            initialIsoDate = expiryDate,
            onDateSelected = { expiryDate = it },
            onDismiss = { showDatePicker = false }
        )
    }
}

private fun isoDaysFromNow(days: Int): String {
    val cal = Calendar.getInstance()
    cal.add(Calendar.DAY_OF_YEAR, days)
    return String.format(
        Locale.ROOT,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
}
