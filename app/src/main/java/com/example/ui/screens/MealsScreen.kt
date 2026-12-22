package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.scale
import com.example.data.SeedData
import com.example.model.AiTaskState
import com.example.model.DayKey
import com.example.model.Ingredient
import com.example.model.Meal
import com.example.model.MealExtractionResult
import com.example.model.ProteinType
import com.example.ui.components.AiTaskStatusCard
import com.example.ui.components.FodmapGarlicBanner
import com.example.ui.components.MealThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.GoldenStar
import com.example.ui.theme.OnGoldenContainer
import com.example.viewmodel.MealPantrySummary
import com.example.viewmodel.MealPlannerUiState

@Composable
fun MealsScreen(
    uiState: MealPlannerUiState,
    onAssignMealToDay: (DayKey, String, String) -> Unit,
    onToggleBeano: (String) -> Unit,
    onUpdateMealPhoto: (String, String) -> Unit,
    onUpdateIngredientQty: (String, Int, Double?, String) -> Unit,
    onDeleteCustomMeal: (String) -> Unit,
    onExtractRecipe: (String, Bitmap?) -> Unit,
    onClearExtractedDraft: () -> Unit,
    onSaveNewMeal: (String, Int, String, Boolean, String, List<Ingredient>, String) -> Unit,
    onImportSpreadsheetMeals: () -> Unit = {}
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL | BEANO | EASY | ProteinType
    var selectedMealId by remember { mutableStateOf<String?>(null) }
    var showAddSheet by remember { mutableStateOf(false) }

    val selectedMeal = selectedMealId?.let { id -> uiState.meals.firstOrNull { it.id == id } }

    val mealSummaries = remember(uiState.meals, uiState.inventory) {
        uiState.meals.associate { it.id to uiState.ingredientCheckFor(it) }
    }

    if (selectedMeal != null) {
        BackHandler { selectedMealId = null }
        MealDetailView(
            meal = selectedMeal,
            pantrySummary = mealSummaries[selectedMeal.id],
            onBack = { selectedMealId = null },
            onAssignDay = { day -> onAssignMealToDay(day, selectedMeal.id, "") },
            onToggleBeano = { onToggleBeano(selectedMeal.id) },
            onUpdatePhoto = { uri -> onUpdateMealPhoto(selectedMeal.id, uri) },
            onUpdateIngredient = { idx, qty, unit -> onUpdateIngredientQty(selectedMeal.id, idx, qty, unit) },
            onDelete = {
                onDeleteCustomMeal(selectedMeal.id)
                selectedMealId = null
            }
        )
        return
    }

    val readyCount = remember(mealSummaries) {
        mealSummaries.values.count { it.canMakeNow }
    }

    val filteredMeals = remember(uiState.meals, searchQuery, selectedFilter, mealSummaries) {
        val q = searchQuery.trim().lowercase()
        val base = uiState.meals.filter { m ->
            val matchesQuery = q.isBlank() || q in m.name.lowercase() ||
                m.ingredients.any { q in it.name.lowercase() }
            val summary = mealSummaries[m.id]
            val matchesFilter = when (selectedFilter) {
                "ALL", "BEST_MATCH" -> true
                "READY" -> summary?.canMakeNow == true
                "BEANO" -> m.needsBeano
                "EASY" -> m.effort == "EASY"
                else -> m.protein == selectedFilter
            }
            matchesQuery && matchesFilter
        }
        if (selectedFilter == "BEST_MATCH" || selectedFilter == "READY") {
            base.sortedWith(
                compareBy<Meal> { mealSummaries[it.id]?.missingCount ?: 99 }
                    .thenByDescending { mealSummaries[it.id]?.haveCount ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
        } else {
            base
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Meals",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search meals or ingredients…") },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("meals_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to "All (${uiState.meals.size})",
                        "BEST_MATCH" to "Use pantry",
                        "READY" to "Have all ($readyCount)",
                        "EASY" to "Low effort",
                        "BEANO" to "💨 Beano",
                        ProteinType.CHICKEN.name to "Chicken",
                        ProteinType.BEEF.name to "Beef",
                        ProteinType.PORK.name to "Pork",
                        ProteinType.FISH.name to "Fish",
                        ProteinType.OTHER.name to "Veg / Other"
                    )
                    items(chips, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = selectedFilter == key,
                            onClick = { selectedFilter = key },
                            label = { Text(label) },
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("meals_filter_${key.lowercase()}")
                        )
                    }
                }

                if (uiState.unimportedSpreadsheetMealsCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_spreadsheet_meals_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FileDownload,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${uiState.unimportedSpreadsheetMealsCount} more meals from your spreadsheet",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "Keeps all your saved edits, photos & quantities.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Button(
                                onClick = onImportSpreadsheetMeals,
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("import_spreadsheet_meals_button")
                            ) {
                                Text("Import")
                            }
                        }
                    }
                }
            }

            if (filteredMeals.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (selectedFilter == "READY") "No meal is 100% ready yet" else "No matching meals",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (selectedFilter == "READY") {
                                    "Add what's in your fridge/pantry on the Pantry tab, or tap \"Use pantry\" to sort by fewest missing items."
                                } else {
                                    "Try clearing your search or picking another filter."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 158.dp),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 92.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filteredMeals, key = { it.id }) { meal ->
                        MealGridCard(
                            meal = meal,
                            pantrySummary = mealSummaries[meal.id],
                            onClick = { selectedMealId = meal.id }
                        )
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                onClearExtractedDraft()
                showAddSheet = true
            },
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text("Add meal") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_meal_fab")
        )
    }

    if (showAddSheet) {
        AddMealSheet(
            aiState = uiState.aiState,
            extractedDraft = uiState.extractedDraft,
            onDismiss = {
                showAddSheet = false
                onClearExtractedDraft()
            },
            onExtract = onExtractRecipe,
            onClearDraft = onClearExtractedDraft,
            onSave = { name, servings, photoUrl, needsBeano, effort, ingredients, sourceUrl ->
                onSaveNewMeal(name, servings, photoUrl, needsBeano, effort, ingredients, sourceUrl)
                showAddSheet = false
            }
        )
    }
}

@Composable
private fun MealGridCard(
    meal: Meal,
    pantrySummary: MealPantrySummary?,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag("meal_card_${meal.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
            ) {
                MealThumbnail(
                    meal = meal,
                    size = 200.dp,
                    cornerRadius = 0.dp,
                    showBeanoBadge = true,
                    modifier = Modifier.fillMaxSize()
                )
                if (meal.photoUrl.isBlank() && meal.drawableKey.isBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = "Add photo",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Add photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = meal.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (pantrySummary != null && pantrySummary.totalCount > 0) {
                        StatusPill(
                            text = if (pantrySummary.canMakeNow) "Ready"
                            else "${pantrySummary.missingCount} missing",
                            containerColor = if (pantrySummary.canMakeNow) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            },
                            contentColor = if (pantrySummary.canMakeNow) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            icon = if (pantrySummary.canMakeNow) Icons.Rounded.Check else Icons.Rounded.Close
                        )
                    }
                    if (meal.effort == "EASY") {
                        StatusPill(
                            text = "Easy",
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    if (meal.lowFodmapWarning.isNotBlank()) {
                        StatusPill(
                            text = "Garlic!",
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MealDetailView(
    meal: Meal,
    pantrySummary: MealPantrySummary?,
    onBack: () -> Unit,
    onAssignDay: (DayKey) -> Unit,
    onToggleBeano: () -> Unit,
    onUpdatePhoto: (String) -> Unit,
    onUpdateIngredient: (Int, Double?, String) -> Unit,
    onDelete: () -> Unit
) {
    var editingIngIndex by remember { mutableStateOf<Int?>(null) }

    val context = LocalContext.current
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Provider may not support persistable URI grants; still works for session
            }
            onUpdatePhoto(uri.toString())
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                MealThumbnail(
                    meal = meal,
                    size = 220.dp,
                    cornerRadius = 0.dp,
                    showBeanoBadge = true,
                    modifier = Modifier.fillMaxSize()
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable { onBack() }
                        .testTag("meal_detail_back_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back to Meals"
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("meal_change_photo_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = "Choose photo",
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Photo", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = meal.name,
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onToggleBeano,
                        modifier = Modifier
                            .testTag("meal_beano_toggle")
                            .semantics {
                                contentDescription = if (meal.needsBeano) "Remove Beano marker" else "Mark needs Beano"
                            }
                    ) {
                        Text(
                            text = "💨",
                            fontSize = 24.sp,
                            modifier = Modifier.alpha(if (meal.needsBeano) 1f else 0.3f)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusPill(text = ProteinType.fromName(meal.protein).label)
                    StatusPill(
                        text = if (meal.effort == "EASY") "Low effort" else "Normal prep",
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (meal.needsBeano) {
                        StatusPill(
                            text = "💨 Take Beano",
                            containerColor = GoldenContainer,
                            contentColor = OnGoldenContainer
                        )
                    }
                }

                FodmapGarlicBanner(warning = meal.lowFodmapWarning)

                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Put on this week's plan (replaces existing day)",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DayKey.entries) { dk ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onAssignDay(dk) }
                                .testTag("assign_day_${dk.name.lowercase()}")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dk.shortLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Ingredients (${meal.ingredients.size})",
                        style = MaterialTheme.typography.titleMedium
                    )
                    if (pantrySummary != null && pantrySummary.totalCount > 0) {
                        StatusPill(
                            text = if (pantrySummary.canMakeNow) "All in pantry"
                            else "${pantrySummary.haveCount}✓ · ${pantrySummary.missingCount}✗",
                            containerColor = if (pantrySummary.canMakeNow) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            },
                            contentColor = if (pantrySummary.canMakeNow) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                            icon = if (pantrySummary.canMakeNow) Icons.Rounded.Check else Icons.Rounded.Close
                        )
                    }
                }
                Text(
                    text = "Green ✓ = in Pantry · Red ✗ = missing. Tap any row to set exact amounts for auto-deduct.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        items(meal.ingredients.size) { index ->
            val ing = meal.ingredients[index]
            val check = pantrySummary?.checks?.getOrNull(index)
            val haveIt = check?.have == true
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { editingIngIndex = index }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (haveIt) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                        contentDescription = if (haveIt) "Have ${ing.name} in pantry" else "Missing ${ing.name}",
                        tint = if (haveIt) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = ing.name,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                if (ing.isStaple) {
                                    append(if (haveIt) "Staple · Have" else "Staple · Out of stock")
                                } else {
                                    if (ing.qty != null) append("${MealPlannerUiState.formatQty(ing.qty)} ${ing.unit}".trim())
                                    else append("No amount set yet")
                                    append(if (haveIt) " · In pantry" else " · Missing")
                                    if (check != null && check.haveQty > 0.0) {
                                        append(" (${MealPlannerUiState.formatQty(check.haveQty)} on hand)")
                                    }
                                }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (haveIt) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.error
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit quantity for ${ing.name}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (meal.isCustom) {
            item {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_custom_meal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Delete,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delete custom meal", color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }

    if (editingIngIndex != null) {
        val idx = editingIngIndex!!
        val ing = meal.ingredients[idx]
        var qtyText by remember(ing) { mutableStateOf(ing.qty?.toString() ?: "") }
        var unitText by remember(ing) { mutableStateOf(ing.unit) }
        AlertDialog(
            onDismissRequest = { editingIngIndex = null },
            title = { Text(ing.name) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Exact quantity (optional)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = unitText,
                        onValueChange = { unitText = it },
                        label = { Text("Unit (g, cup, tbsp, pack…)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateIngredient(idx, qtyText.toDoubleOrNull(), unitText.trim())
                        editingIngIndex = null
                    },
                    modifier = Modifier.height(48.dp)
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(
                    onClick = { editingIngIndex = null },
                    modifier = Modifier.height(48.dp)
                ) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddMealSheet(
    aiState: AiTaskState,
    extractedDraft: MealExtractionResult?,
    onDismiss: () -> Unit,
    onExtract: (String, Bitmap?) -> Unit,
    onClearDraft: () -> Unit,
    onSave: (String, Int, String, Boolean, String, List<Ingredient>, String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var rawInput by remember { mutableStateOf("") }
    var attachedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Review/edit state
    var name by remember { mutableStateOf("") }
    var servingsText by remember { mutableStateOf("4") }
    var photoUrl by remember { mutableStateOf("") }
    var needsBeano by remember { mutableStateOf(false) }
    var isEasy by remember { mutableStateOf(false) }
    val draftIngredients = remember { mutableStateListOf<Ingredient>() }
    var newIngName by remember { mutableStateOf("") }
    var newIngQty by remember { mutableStateOf("") }
    var newIngUnit by remember { mutableStateOf("") }

    LaunchedEffect(extractedDraft) {
        if (extractedDraft != null) {
            name = extractedDraft.name
            servingsText = extractedDraft.servings.toString()
            photoUrl = extractedDraft.photoUrl
            needsBeano = extractedDraft.needsBeano
            isEasy = extractedDraft.effort == "EASY"
            draftIngredients.clear()
            draftIngredients.addAll(extractedDraft.ingredients)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            attachedBitmap = loadScaledBitmap(context, uri, 1024)
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Add a meal",
                style = MaterialTheme.typography.headlineSmall
            )
            Text(
                text = "Paste a recipe link/text or pick a photo of a printed recipe. Gemini reads exact amounts without inventing numbers.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = rawInput,
                onValueChange = { rawInput = it },
                label = { Text("Recipe URL or pasted recipe text") },
                minLines = 3,
                maxLines = 6,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_meal_url_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = {
                        photoPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("add_meal_pick_photo_button")
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (attachedBitmap == null) "Recipe photo" else "Photo ready")
                }

                Button(
                    onClick = { onExtract(rawInput, attachedBitmap) },
                    enabled = aiState !is AiTaskState.Loading,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1.2f)
                        .height(48.dp)
                        .testTag("add_meal_extract_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Read recipe")
                }
            }

            if (attachedBitmap != null) {
                Image(
                    bitmap = attachedBitmap!!.asImageBitmap(),
                    contentDescription = "Selected recipe photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
            }

            AiTaskStatusCard(aiState = aiState, onDismiss = onClearDraft)

            val liveWarning = SeedData.detectGarlicWarning(draftIngredients)
            if (extractedDraft?.lowFodmapWarning?.isNotBlank() == true || liveWarning.isNotBlank()) {
                FodmapGarlicBanner(
                    warning = liveWarning.ifBlank { extractedDraft?.lowFodmapWarning ?: "" }
                )
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Meal details", style = MaterialTheme.typography.titleSmall)

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Meal name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("add_meal_name_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = servingsText,
                            onValueChange = { servingsText = it },
                            label = { Text("Servings") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                        OutlinedTextField(
                            value = photoUrl,
                            onValueChange = { photoUrl = it },
                            label = { Text("Photo URL (optional)") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("💨 Needs Beano", style = MaterialTheme.typography.bodyMedium)
                        }
                        Switch(checked = needsBeano, onCheckedChange = { needsBeano = it })
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Low effort (good for Wed)", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = isEasy, onCheckedChange = { isEasy = it })
                    }

                    Text(
                        text = "Ingredients (${draftIngredients.size})",
                        style = MaterialTheme.typography.labelLarge
                    )
                    draftIngredients.forEachIndexed { idx, ing ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = buildString {
                                    if (ing.qty != null) append("${MealPlannerUiState.formatQty(ing.qty)} ")
                                    if (ing.unit.isNotBlank()) append("${ing.unit} ")
                                    append(ing.name)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = { draftIngredients.removeAt(idx) },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text("Remove")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = newIngName,
                            onValueChange = { newIngName = it },
                            placeholder = { Text("Ingredient") },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f)
                        )
                        OutlinedTextField(
                            value = newIngQty,
                            onValueChange = { newIngQty = it },
                            placeholder = { Text("Qty") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(0.6f)
                        )
                        OutlinedTextField(
                            value = newIngUnit,
                            onValueChange = { newIngUnit = it },
                            placeholder = { Text("Unit") },
                            singleLine = true,
                            modifier = Modifier.weight(0.7f)
                        )
                        IconButton(
                            onClick = {
                                if (newIngName.isNotBlank()) {
                                    draftIngredients.add(
                                        Ingredient(
                                            name = newIngName.trim(),
                                            qty = newIngQty.toDoubleOrNull(),
                                            unit = newIngUnit.trim(),
                                            isStaple = SeedData.isLikelyStaple(newIngName)
                                        )
                                    )
                                    newIngName = ""
                                    newIngQty = ""
                                    newIngUnit = ""
                                }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add ingredient")
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val urlMatch = Regex("https?://\\S+").find(rawInput)?.value ?: ""
                    onSave(
                        name,
                        servingsText.toIntOrNull() ?: 4,
                        photoUrl,
                        needsBeano,
                        if (isEasy) "EASY" else "NORMAL",
                        draftIngredients.toList(),
                        urlMatch
                    )
                },
                enabled = name.isNotBlank(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("add_meal_save_button")
            ) {
                Text("Save meal", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun loadScaledBitmap(context: Context, uri: Uri, maxDim: Int): Bitmap? {
    return try {
        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, _, _ ->
                decoder.isMutableRequired = false
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            @Suppress("DEPRECATION")
            MediaStore.Images.Media.getBitmap(context.contentResolver, uri)
        }
        val largest = maxOf(raw.width, raw.height)
        if (largest <= maxDim) raw
        else {
            val scale = maxDim.toFloat() / largest.toFloat()
            raw.scale((raw.width * scale).toInt().coerceAtLeast(1), (raw.height * scale).toInt().coerceAtLeast(1))
        }
    } catch (_: Exception) {
        null
    }
}
