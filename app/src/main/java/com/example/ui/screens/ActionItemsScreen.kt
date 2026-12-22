package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.Ingredient
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.ui.components.ExpiryDatePickerDialog
import com.example.ui.components.MealThumbnail
import com.example.ui.components.StatusPill
import com.example.viewmodel.MealPlannerUiState

@Composable
fun ActionItemsView(
    uiState: MealPlannerUiState,
    onBack: () -> Unit,
    onBulkSaveMealIngredients: (String, List<Ingredient>) -> Unit,
    onUpdateMealPhoto: (String, String) -> Unit,
    onSetInventoryExpiry: (String, String) -> Unit,
    onAddCustomTodo: (String, String) -> Unit,
    onToggleTodoDone: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onOpenPantry: () -> Unit,
    onOpenPriceMatch: () -> Unit,
    onOpenHousehold: () -> Unit
) {
    val context = LocalContext.current
    var newTodoText by remember { mutableStateOf("") }
    var editingMealQtys by remember { mutableStateOf<Meal?>(null) }
    var photoTargetMealId by remember { mutableStateOf<String?>(null) }
    var urlDialogMeal by remember { mutableStateOf<Meal?>(null) }
    var expiryTargetItem by remember { mutableStateOf<InventoryItem?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        val targetId = photoTargetMealId
        photoTargetMealId = null
        if (uri != null && targetId != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Provider may not support persistable URI grants; still works for session
            }
            onUpdateMealPhoto(targetId, uri.toString())
        }
    }

    val totalMeals = uiState.meals.size.coerceAtLeast(1)
    val mealsWithAllQtys = uiState.meals.size - uiState.mealsMissingQuantities.size
    val mealsWithPhotos = uiState.meals.size - uiState.mealsMissingPhotos.size

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("action_items_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                }
                Text("Open Action Items", style = MaterialTheme.typography.headlineMedium)
            }
        }

        // Progress Overview
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Checklist,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "${uiState.openSetupCount} open item(s) to finish",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }

                    Text(
                        text = "Exact ingredient quantities: $mealsWithAllQtys / ${uiState.meals.size} meals",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LinearProgressIndicator(
                        progress = { mealsWithAllQtys.toFloat() / totalMeals.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )

                    Text(
                        text = "Meal photos: $mealsWithPhotos / ${uiState.meals.size} meals",
                        style = MaterialTheme.typography.bodySmall
                    )
                    LinearProgressIndicator(
                        progress = { mealsWithPhotos.toFloat() / totalMeals.toFloat() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }
        }

        // Custom Synced Action Items
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Custom action items (synced to both phones)", style = MaterialTheme.typography.titleSmall)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newTodoText,
                            onValueChange = { newTodoText = it },
                            placeholder = { Text("Add a setup or kitchen to-do…") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_todo_input")
                        )
                        Button(
                            onClick = {
                                if (newTodoText.isNotBlank()) {
                                    onAddCustomTodo(newTodoText, "")
                                    newTodoText = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("custom_todo_add_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add action item")
                        }
                    }

                    if (uiState.todos.isNotEmpty()) {
                        uiState.todos.forEach { todo ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onToggleTodoDone(todo.id) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (todo.done) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    if (todo.done) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = "Done",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = todo.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (todo.done) TextDecoration.LineThrough else TextDecoration.None,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onDeleteTodo(todo.id) },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete to-do",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick Setup Gaps
        if (uiState.exactStockItems.isEmpty() || (uiState.household?.postalCode ?: "").isBlank() || (uiState.household?.memberUids?.size ?: 1) < 2) {
            item {
                Text(
                    text = "Quick setup steps",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (uiState.exactStockItems.isEmpty()) {
                item {
                    SetupGapCard(
                        title = "Add what's currently in your Pantry",
                        subtitle = "Log exact quantities and expiry dates so shopping subtracts what you already own.",
                        actionLabel = "Open Pantry",
                        onAction = onOpenPantry
                    )
                }
            }
            if ((uiState.household?.postalCode ?: "").isBlank()) {
                item {
                    SetupGapCard(
                        title = "Enter postal code for auto price-matching",
                        subtitle = "Lets Price Match search local flyers automatically every week.",
                        actionLabel = "Set postal",
                        onAction = onOpenPriceMatch
                    )
                }
            }
            if ((uiState.household?.memberUids?.size ?: 1) < 2) {
                item {
                    SetupGapCard(
                        title = "Connect your spouse's phone",
                        subtitle = "Share your 6-character code so both phones stay synced live.",
                        actionLabel = "Invite code",
                        onAction = onOpenHousehold
                    )
                }
            }
        }

        // Pantry Items Missing Expiry Dates
        if (uiState.exactStockMissingExpiry.isNotEmpty()) {
            item {
                Text(
                    text = "Pantry items missing expiry dates (${uiState.exactStockMissingExpiry.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            items(uiState.exactStockMissingExpiry, key = { "exp_${it.id}" }) { inv ->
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
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inv.name, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "${MealPlannerUiState.formatQty(inv.qty)} ${inv.unit}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { expiryTargetItem = inv },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Set date")
                        }
                    }
                }
            }
        }

        // Meals Missing Exact Ingredient Quantities (Bulk Fill!)
        if (uiState.mealsMissingQuantities.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Meals needing exact quantities (${uiState.mealsMissingQuantities.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Tap Fill qtys to enter all amounts for a meal in one quick screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(uiState.mealsMissingQuantities, key = { "qty_${it.id}" }) { meal ->
                val missingCount = meal.ingredients.count { !it.isStaple && (it.qty == null || it.qty <= 0.0) }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MealThumbnail(meal = meal, size = 48.dp, cornerRadius = 12.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(meal.name, style = MaterialTheme.typography.titleSmall, maxLines = 1)
                            StatusPill(
                                text = "$missingCount ingredient(s) missing qty",
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Button(
                            onClick = { editingMealQtys = meal },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Fill qtys")
                        }
                    }
                }
            }
        }

        // Meals Missing Photos
        if (uiState.mealsMissingPhotos.isNotEmpty()) {
            item {
                Column(modifier = Modifier.padding(top = 4.dp)) {
                    Text(
                        text = "Meals missing photos (${uiState.mealsMissingPhotos.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Use a web image URL so both phones see it, or pick your own photo from this phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(uiState.mealsMissingPhotos, key = { "ph_${it.id}" }) { meal ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        MealThumbnail(meal = meal, size = 44.dp, cornerRadius = 10.dp)
                        Text(
                            text = meal.name,
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f),
                            maxLines = 2
                        )
                        IconButton(
                            onClick = { urlDialogMeal = meal },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(Icons.Rounded.Link, contentDescription = "Paste image URL for ${meal.name}")
                        }
                        OutlinedButton(
                            onClick = {
                                photoTargetMealId = meal.id
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Photo")
                        }
                    }
                }
            }
        }
    }

    if (editingMealQtys != null) {
        val meal = editingMealQtys!!
        BulkIngredientsDialog(
            meal = meal,
            onDismiss = { editingMealQtys = null },
            onSaveAll = { updated ->
                onBulkSaveMealIngredients(meal.id, updated)
                editingMealQtys = null
            }
        )
    }

    if (urlDialogMeal != null) {
        val meal = urlDialogMeal!!
        var urlText by remember(meal) { mutableStateOf(meal.photoUrl) }
        AlertDialog(
            onDismissRequest = { urlDialogMeal = null },
            title = { Text("Photo URL for ${meal.name}") },
            text = {
                OutlinedTextField(
                    value = urlText,
                    onValueChange = { urlText = it },
                    label = { Text("https:// image link") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateMealPhoto(meal.id, urlText.trim())
                        urlDialogMeal = null
                    },
                    enabled = urlText.startsWith("http"),
                    modifier = Modifier.height(48.dp)
                ) { Text("Save URL") }
            },
            dismissButton = {
                TextButton(
                    onClick = { urlDialogMeal = null },
                    modifier = Modifier.height(48.dp)
                ) { Text("Cancel") }
            }
        )
    }

    if (expiryTargetItem != null) {
        val inv = expiryTargetItem!!
        ExpiryDatePickerDialog(
            initialIsoDate = inv.expiryDate,
            onDateSelected = { iso -> onSetInventoryExpiry(inv.id, iso) },
            onDismiss = { expiryTargetItem = null }
        )
    }
}

@Composable
private fun SetupGapCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            OutlinedButton(onClick = onAction, modifier = Modifier.height(48.dp)) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
private fun BulkIngredientsDialog(
    meal: Meal,
    onDismiss: () -> Unit,
    onSaveAll: (List<Ingredient>) -> Unit
) {
    val qtyTexts = remember(meal.id) {
        mutableStateListOf<String>().apply {
            meal.ingredients.forEach { ing ->
                add(if (ing.qty != null) MealPlannerUiState.formatQty(ing.qty) else "")
            }
        }
    }
    val unitTexts = remember(meal.id) {
        mutableStateListOf<String>().apply {
            meal.ingredients.forEach { ing -> add(ing.unit) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fill quantities: ${meal.name.substringBefore(";")}") },
        text = {
            Column(
                modifier = Modifier
                    .height(340.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                meal.ingredients.forEachIndexed { idx, ing ->
                    if (ing.isStaple) {
                        Text(
                            text = "${ing.name} (staple — no amount needed)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = ing.name,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = qtyTexts[idx],
                                    onValueChange = { qtyTexts[idx] = it },
                                    placeholder = { Text("Qty") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.9f)
                                )
                                OutlinedTextField(
                                    value = unitTexts[idx],
                                    onValueChange = { unitTexts[idx] = it },
                                    placeholder = { Text("Unit (g, cup, each)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.1f)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = meal.ingredients.mapIndexed { idx, ing ->
                        if (ing.isStaple) ing
                        else ing.copy(
                            qty = qtyTexts[idx].toDoubleOrNull()?.takeIf { it > 0.0 },
                            unit = unitTexts[idx].trim()
                        )
                    }
                    onSaveAll(updated)
                },
                modifier = Modifier
                    .height(48.dp)
                    .testTag("bulk_qty_save_button")
            ) {
                Text("Save all")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel")
            }
        }
    )
}
