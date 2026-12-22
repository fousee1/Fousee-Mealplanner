package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.content.ContextCompat
import com.example.data.SeedData
import com.example.model.AiTaskState
import com.example.model.DayKey
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.model.OutStatus
import com.example.model.PlanDay
import com.example.ui.components.AiTaskStatusCard
import com.example.ui.components.MealThumbnail
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.GoldenStar
import com.example.ui.theme.OnGoldenContainer
import com.example.viewmodel.MealPantrySummary
import com.example.viewmodel.MealPlannerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(
    uiState: MealPlannerUiState,
    onOpenEnergyWheel: () -> Unit,
    onSuggestFreshWeek: () -> Unit,
    onDismissAiState: () -> Unit,
    onAssignMeal: (DayKey, String, String) -> Unit,
    onRemoveMeal: (DayKey) -> Unit,
    onMoveOrSwapDay: (DayKey, DayKey) -> Unit,
    onCycleWhoIsOut: (DayKey) -> Unit,
    onCycleServings: (DayKey) -> Unit,
    onSuggestAnother: (DayKey) -> Unit,
    onMarkCooked: (DayKey) -> Unit,
    onToggleStapleHave: (String) -> Unit,
    onMarkStapleOutAndAdd: (InventoryItem) -> Unit,
    onLoadCalendar: () -> Unit,
    onJumpToPantry: () -> Unit,
    onJumpToActionItems: () -> Unit = {}
) {
    val context = LocalContext.current
    val today = remember { SeedData.todayDayKey() }

    var pickerForDay by remember { mutableStateOf<DayKey?>(null) }
    var swapSourceDay by remember { mutableStateOf<DayKey?>(null) }

    // Drag-to-swap bounds tracking across day cards
    val dayBounds = remember { mutableStateMapOf<DayKey, Rect>() }
    var draggingDay by remember { mutableStateOf<DayKey?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val calendarPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onLoadCalendar()
    }

    val handleCalendarClick = {
        val granted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) onLoadCalendar()
        else calendarPermissionLauncher.launch(Manifest.permission.READ_CALENDAR)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "This Week",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = SeedData.formatWeekTitle(uiState.weekStart),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Energy Wheel Pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (uiState.energy <= 3) MaterialTheme.colorScheme.secondaryContainer
                            else MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onOpenEnergyWheel() }
                                .testTag("plan_energy_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = "Weekly energy",
                                    tint = if (uiState.energy <= 3) MaterialTheme.colorScheme.secondary
                                    else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "${uiState.energy}/10",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.energy <= 3) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        // Optional Calendar Check Button
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { handleCalendarClick() }
                                .testTag("plan_calendar_check_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.CalendarMonth,
                                    contentDescription = "Check calendar for busy nights",
                                    tint = if (uiState.hasCheckedCalendar) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }

                // AI Suggest fresh week action + status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onSuggestFreshWeek,
                        enabled = uiState.aiState !is AiTaskState.Loading,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("suggest_fresh_week_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Suggest fresh week")
                    }
                    if (uiState.openSetupCount > 0) {
                        OutlinedButton(
                            onClick = onJumpToActionItems,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("plan_action_items_button")
                        ) {
                            Text("${uiState.openSetupCount} to-do")
                        }
                    }
                }

                AiTaskStatusCard(
                    aiState = uiState.aiState,
                    onDismiss = onDismissAiState
                )
            }
        }

        // Swap banner when user tapped ⇄
        if (swapSourceDay != null) {
            item {
                val src = swapSourceDay!!
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Tap any day to swap with ${src.fullName}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = { swapSourceDay = null },
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }

        // Expiring-soon banner (<= 30 days)
        if (uiState.expiringSoon.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = GoldenContainer,
                    border = BorderStroke(1.dp, GoldenStar.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onJumpToPantry() }
                        .testTag("expiring_soon_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Expiring pantry items",
                            tint = GoldenStar,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Use soon (${uiState.expiringSoon.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = OnGoldenContainer
                            )
                            Text(
                                text = uiState.expiringSoon.take(3).joinToString(" · ") { item ->
                                    val days = SeedData.daysUntilIso(item.expiryDate) ?: 0
                                    if (days <= 0) "${item.name} (expired)" else "${item.name} (${days}d)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = OnGoldenContainer.copy(alpha = 0.9f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = "Pantry",
                            style = MaterialTheme.typography.labelLarge,
                            color = OnGoldenContainer
                        )
                    }
                }
            }
        }

        // Calendar hints banner when user checked calendar
        if (uiState.hasCheckedCalendar && uiState.calendarHints.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Busy calendar hints",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.calendarHints.take(8)) { hint ->
                                StatusPill(
                                    text = "${hint.day.shortLabel}: ${hint.title.take(18)}",
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    icon = Icons.Rounded.CalendarMonth
                                )
                            }
                        }
                    }
                }
            }
        }

        // Vertical M -> S Day Rows (strictly 1 meal per day)
        items(DayKey.entries, key = { it.name }) { day ->
            val planDay = uiState.planFor(day)
            val meal = planDay?.mealId?.takeIf { it.isNotBlank() }?.let { uiState.mealById(it) }
            val isToday = day == today
            val isSwapTargetMode = swapSourceDay != null && swapSourceDay != day
            val isSwapSource = swapSourceDay == day
            val isDragging = draggingDay == day
            val pantrySummary = meal?.let { uiState.ingredientCheckFor(it, planDay?.servings ?: it.defaultServings) }

            DayPlanRow(
                day = day,
                planDay = planDay,
                meal = meal,
                pantrySummary = pantrySummary,
                isToday = isToday,
                isSwapSource = isSwapSource,
                isSwapTargetMode = isSwapTargetMode,
                isDragging = isDragging,
                dragOffsetY = if (isDragging) dragOffsetY else 0f,
                busyEventsCount = uiState.calendarHints.count { it.day == day },
                onBoundsChanged = { rect -> dayBounds[day] = rect },
                onRowClick = {
                    if (swapSourceDay != null) {
                        if (swapSourceDay != day) {
                            onMoveOrSwapDay(swapSourceDay!!, day)
                        }
                        swapSourceDay = null
                    } else if (meal == null) {
                        pickerForDay = day
                    }
                },
                onPickMeal = { pickerForDay = day },
                onCycleWhoIsOut = { onCycleWhoIsOut(day) },
                onCycleServings = { onCycleServings(day) },
                onSuggestAnother = { onSuggestAnother(day) },
                onStartSwap = { swapSourceDay = if (swapSourceDay == day) null else day },
                onMarkCooked = { onMarkCooked(day) },
                onRemove = { onRemoveMeal(day) },
                onDragStart = {
                    draggingDay = day
                    dragOffsetY = 0f
                },
                onDragDelta = { dy ->
                    dragOffsetY += dy
                },
                onDragEnd = {
                    val srcBounds = dayBounds[day]
                    if (srcBounds != null) {
                        val dropCenterY = srcBounds.center.y + dragOffsetY
                        val targetDay = dayBounds.entries.firstOrNull { (k, rect) ->
                            k != day && dropCenterY in rect.top..rect.bottom
                        }?.key
                        if (targetDay != null) {
                            onMoveOrSwapDay(day, targetDay)
                        }
                    }
                    draggingDay = null
                    dragOffsetY = 0f
                },
                onDragCancel = {
                    draggingDay = null
                    dragOffsetY = 0f
                }
            )
        }

        // Weekly Staples Check ("still have it?") — ONLY for staples needed by planned meals
        if (uiState.staplesNeededThisWeek.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_staples_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Staples needed this week",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Still have these at home? Tap any you're out of to add it to your Superstore list.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.staplesNeededThisWeek, key = { it.id }) { staple ->
                                FilterChip(
                                    selected = !staple.haveStaple,
                                    onClick = {
                                        if (staple.haveStaple) onMarkStapleOutAndAdd(staple)
                                        else onToggleStapleHave(staple.id)
                                    },
                                    label = {
                                        Text(
                                            text = if (staple.haveStaple) "${staple.name} · Have" else "${staple.name} · Need",
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.height(48.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Fast Day Meal Picker Sheet
    if (pickerForDay != null) {
        val targetDay = pickerForDay!!
        DayMealPickerSheet(
            day = targetDay,
            meals = uiState.meals,
            pantrySummaryFor = { uiState.ingredientCheckFor(it) },
            onDismiss = { pickerForDay = null },
            onSelectMeal = { mealId ->
                onAssignMeal(targetDay, mealId, "")
                pickerForDay = null
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DayPlanRow(
    day: DayKey,
    planDay: PlanDay?,
    meal: Meal?,
    pantrySummary: MealPantrySummary?,
    isToday: Boolean,
    isSwapSource: Boolean,
    isSwapTargetMode: Boolean,
    isDragging: Boolean,
    dragOffsetY: Float,
    busyEventsCount: Int,
    onBoundsChanged: (Rect) -> Unit,
    onRowClick: () -> Unit,
    onPickMeal: () -> Unit,
    onCycleWhoIsOut: () -> Unit,
    onCycleServings: () -> Unit,
    onSuggestAnother: () -> Unit,
    onStartSwap: () -> Unit,
    onMarkCooked: () -> Unit,
    onRemove: () -> Unit,
    onDragStart: () -> Unit,
    onDragDelta: (Float) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit
) {
    val outStatus = OutStatus.fromName(planDay?.whoIsOut)
    val isFilled = meal != null
    val isCooked = planDay?.cooked == true
    val rhythmHint = when (day) {
        DayKey.TUE -> "Shop · Student pts"
        DayKey.WED -> "Low effort"
        DayKey.SUN -> "Chicken salad"
        else -> null
    }

    val borderColor = when {
        isSwapSource -> MaterialTheme.colorScheme.secondary
        isSwapTargetMode -> MaterialTheme.colorScheme.primary
        isToday -> MaterialTheme.colorScheme.secondary
        isFilled -> MaterialTheme.colorScheme.outline
        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    }

    val cardBg = when {
        isSwapTargetMode -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        isCooked -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        isFilled -> MaterialTheme.colorScheme.surface
        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
    }

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = cardBg,
        border = BorderStroke(if (isToday || isSwapSource || isSwapTargetMode) 1.75.dp else 1.dp, borderColor),
        shadowElevation = if (isDragging) 8.dp else 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .zIndex(if (isDragging) 10f else 0f)
            .graphicsLayer { translationY = dragOffsetY }
            .onGloballyPositioned { coords -> onBoundsChanged(coords.boundsInWindow()) }
            .animateContentSize()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onRowClick() }
            .testTag("day_row_${day.name.lowercase()}")
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Day badge (M T W T F S S) colored differently for filled vs empty
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = when {
                        isCooked -> MaterialTheme.colorScheme.primaryContainer
                        isFilled -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    modifier = Modifier.size(48.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = day.letter,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                isCooked -> MaterialTheme.colorScheme.onPrimaryContainer
                                isFilled -> MaterialTheme.colorScheme.onPrimary
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                        Text(
                            text = day.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                isCooked -> MaterialTheme.colorScheme.onPrimaryContainer
                                isFilled -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                if (meal != null) {
                    MealThumbnail(meal = meal, size = 58.dp, cornerRadius = 14.dp)
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = meal.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (isCooked) TextDecoration.LineThrough else TextDecoration.None,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isCooked) {
                                StatusPill(
                                    text = "Cooked",
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    icon = Icons.Rounded.Check
                                )
                            } else if (planDay?.reasonNote?.isNotBlank() == true) {
                                StatusPill(
                                    text = planDay.reasonNote,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (rhythmHint != null) {
                                StatusPill(
                                    text = rhythmHint,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (busyEventsCount > 0) {
                                StatusPill(
                                    text = "$busyEventsCount busy",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    // Drag handle for vertical move/swap
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(48.dp)
                            .pointerInput(day) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { onDragStart() },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        onDragDelta(dragAmount.y)
                                    },
                                    onDragEnd = { onDragEnd() },
                                    onDragCancel = { onDragCancel() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DragIndicator,
                            contentDescription = "Hold and drag to swap ${day.fullName}",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = if (outStatus == OutStatus.BOTH_OUT) "Both eating out" else "Pick a dinner",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            if (rhythmHint != null) {
                                StatusPill(
                                    text = rhythmHint,
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (busyEventsCount > 0) {
                                StatusPill(
                                    text = "$busyEventsCount busy",
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    IconButton(
                        onClick = onPickMeal,
                        modifier = Modifier.testTag("pick_meal_${day.name.lowercase()}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Add meal for ${day.fullName}",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Per-meal ingredient checkmarks (green ✓ have vs red ✗ missing)
            if (meal != null && !isCooked && pantrySummary != null && pantrySummary.totalCount > 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (pantrySummary.canMakeNow) {
                            "All ${pantrySummary.totalCount} items in pantry"
                        } else {
                            "${pantrySummary.haveCount} have · ${pantrySummary.missingCount} missing"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pantrySummary.canMakeNow) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        pantrySummary.checks.forEach { chk ->
                            val bg = if (chk.have) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            }
                            val fg = if (chk.have) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = bg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = if (chk.have) Icons.Rounded.Check else Icons.Rounded.Close,
                                        contentDescription = if (chk.have) "Have ${chk.ingredient.name}" else "Missing ${chk.ingredient.name}",
                                        tint = fg,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = chk.ingredient.name,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (chk.have) MaterialTheme.colorScheme.onPrimaryContainer else fg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Action row (WhoIsOut + meal controls)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // 1-tap WhoIsOut pill (default 4, 3 if one person eats out, 0 if both out)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (outStatus == OutStatus.HOME) MaterialTheme.colorScheme.surfaceVariant
                    else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(36.dp)
                        .clip(RoundedCornerShape(50))
                        .clickable { onCycleWhoIsOut() }
                        .testTag("who_out_${day.name.lowercase()}")
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = when (outStatus) {
                                OutStatus.HOME -> "At home"
                                OutStatus.ME_OUT -> "Me out · 3"
                                OutStatus.SPOUSE_OUT -> "Spouse out · 3"
                                OutStatus.BOTH_OUT -> "Both out"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (outStatus == OutStatus.HOME) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }

                AnimatedVisibility(visible = meal != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        // Servings cycle button
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .height(36.dp)
                                .clip(RoundedCornerShape(50))
                                .clickable { onCycleServings() }
                                .testTag("servings_${day.name.lowercase()}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "×${planDay?.servings ?: 4}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        IconButton(
                            onClick = onSuggestAnother,
                            modifier = Modifier.testTag("suggest_another_${day.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Suggest another meal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        IconButton(
                            onClick = onStartSwap,
                            modifier = Modifier.testTag("swap_${day.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = "Swap day",
                                tint = if (isSwapSource) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        if (!isCooked) {
                            IconButton(
                                onClick = onMarkCooked,
                                modifier = Modifier.testTag("cook_${day.name.lowercase()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Mark cooked and deduct pantry",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("remove_${day.name.lowercase()}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Remove meal",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DayMealPickerSheet(
    day: DayKey,
    meals: List<Meal>,
    pantrySummaryFor: (Meal) -> MealPantrySummary,
    onDismiss: () -> Unit,
    onSelectMeal: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by remember { mutableStateOf("") }
    var pantryFilter by remember { mutableStateOf("ALL") } // ALL | READY | FEWEST

    val habitKeywords = SeedData.DAY_HABITS[day].orEmpty()
    val usualMeals = remember(day, meals) {
        meals.filter { m ->
            val lower = m.name.lowercase()
            habitKeywords.any { kw -> kw.split(";").all { token -> token.trim() in lower } }
        }.take(6)
    }

    val mealSummaries = remember(meals, pantrySummaryFor) {
        meals.associate { it.id to pantrySummaryFor(it) }
    }

    val filteredMeals = remember(query, meals, pantryFilter, mealSummaries) {
        val q = query.trim().lowercase()
        val base = meals.filter { m ->
            val matchesQuery = q.isBlank() || q in m.name.lowercase() ||
                m.ingredients.any { q in it.name.lowercase() }
            val summary = mealSummaries[m.id]
            val matchesPantry = when (pantryFilter) {
                "READY" -> summary?.canMakeNow == true
                else -> true
            }
            matchesQuery && matchesPantry
        }
        if (pantryFilter == "FEWEST" || pantryFilter == "READY") {
            base.sortedWith(
                compareBy<Meal> { mealSummaries[it.id]?.missingCount ?: 99 }
                    .thenByDescending { mealSummaries[it.id]?.haveCount ?: 0 }
                    .thenBy { it.name.lowercase() }
            )
        } else {
            base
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
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Pick dinner for ${day.fullName}",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search meals or ingredients…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("day_picker_search")
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val readyCount = mealSummaries.values.count { it.canMakeNow }
                val options = listOf(
                    "ALL" to "All meals",
                    "FEWEST" to "Fewest missing",
                    "READY" to "Have all ($readyCount)"
                )
                items(options, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = pantryFilter == key,
                        onClick = { pantryFilter = key },
                        label = { Text(label) },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("picker_filter_${key.lowercase()}")
                    )
                }
            }

            if (query.isBlank() && pantryFilter == "ALL" && usualMeals.isNotEmpty()) {
                Text(
                    text = "Usual for ${day.shortLabel}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(usualMeals, key = { "u_${it.id}" }) { meal ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectMeal(meal.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (meal.needsBeano) {
                                    Text(
                                        text = "💨",
                                        fontSize = 14.sp
                                    )
                                }
                                Text(
                                    text = meal.name.substringBefore(";").take(22),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                }
            }

            if (filteredMeals.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (pantryFilter == "READY") {
                            "No meal has 100% of its ingredients in your Pantry yet. Tap \"Fewest missing\" to see your closest matches."
                        } else {
                            "No meals match your search."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.height(320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredMeals, key = { it.id }) { meal ->
                        val summary = mealSummaries[meal.id]
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectMeal(meal.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MealThumbnail(meal = meal, size = 50.dp, cornerRadius = 12.dp)
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = meal.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (summary != null && summary.totalCount > 0) {
                                            StatusPill(
                                                text = if (summary.canMakeNow) "Ready"
                                                else "${summary.haveCount}✓ · ${summary.missingCount}✗",
                                                containerColor = if (summary.canMakeNow) {
                                                    MaterialTheme.colorScheme.primaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                                },
                                                contentColor = if (summary.canMakeNow) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.error
                                                },
                                                icon = if (summary.canMakeNow) Icons.Rounded.Check else Icons.Rounded.Close
                                            )
                                        }
                                        if (meal.effort == "EASY") {
                                            Text(
                                                text = "Low effort",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Assign ${meal.name}",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
