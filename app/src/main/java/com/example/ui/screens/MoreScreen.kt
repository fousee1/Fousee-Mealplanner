package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SeedData
import com.example.model.AiTaskState
import com.example.model.Ingredient
import com.example.model.PriceMatchDeal
import com.example.model.WeekHistory
import com.example.ui.components.AiTaskStatusCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.GoldenContainer
import com.example.ui.theme.OnGoldenContainer
import com.example.viewmodel.MealPlannerUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

private enum class MoreSection {
    HUB, ACTION_ITEMS, PRICE_MATCH, HISTORY, HOUSEHOLD
}

@Composable
fun MoreScreen(
    uiState: MealPlannerUiState,
    openActionItemsTrigger: Int = 0,
    onAddDeal: (String, String, String, String, String) -> Unit,
    onParseFlyerText: (String) -> Unit,
    onSavePostalCodeAndMatch: (String) -> Unit,
    onAutoMatchFlyers: (Boolean) -> Unit,
    onDismissAiState: () -> Unit,
    onToggleDealShown: (String) -> Unit,
    onDeleteDeal: (String) -> Unit,
    onSavePriceMatchStores: (List<String>) -> Unit,
    onCopyHistoryWeek: (WeekHistory) -> Unit,
    onJoinHousehold: (String) -> Unit,
    onLoadCalendar: () -> Unit,
    onShowBanner: (String) -> Unit,
    onBulkSaveMealIngredients: (String, List<Ingredient>) -> Unit,
    onUpdateMealPhoto: (String, String) -> Unit,
    onSetInventoryExpiry: (String, String) -> Unit,
    onAddCustomTodo: (String, String) -> Unit,
    onToggleTodoDone: (String) -> Unit,
    onDeleteTodo: (String) -> Unit,
    onJumpToPantry: () -> Unit,
    onSignOut: () -> Unit
) {
    var section by remember { mutableStateOf(MoreSection.HUB) }

    LaunchedEffect(openActionItemsTrigger) {
        if (openActionItemsTrigger > 0) {
            section = MoreSection.ACTION_ITEMS
        }
    }

    when (section) {
        MoreSection.HUB -> MoreHubView(
            uiState = uiState,
            onOpenActionItems = { section = MoreSection.ACTION_ITEMS },
            onOpenPriceMatch = { section = MoreSection.PRICE_MATCH },
            onOpenHistory = { section = MoreSection.HISTORY },
            onOpenHousehold = { section = MoreSection.HOUSEHOLD }
        )
        MoreSection.ACTION_ITEMS -> {
            BackHandler { section = MoreSection.HUB }
            ActionItemsView(
                uiState = uiState,
                onBack = { section = MoreSection.HUB },
                onBulkSaveMealIngredients = onBulkSaveMealIngredients,
                onUpdateMealPhoto = onUpdateMealPhoto,
                onSetInventoryExpiry = onSetInventoryExpiry,
                onAddCustomTodo = onAddCustomTodo,
                onToggleTodoDone = onToggleTodoDone,
                onDeleteTodo = onDeleteTodo,
                onOpenPantry = onJumpToPantry,
                onOpenPriceMatch = { section = MoreSection.PRICE_MATCH },
                onOpenHousehold = { section = MoreSection.HOUSEHOLD }
            )
        }
        MoreSection.PRICE_MATCH -> {
            BackHandler { section = MoreSection.HUB }
            PriceMatchView(
                uiState = uiState,
                onBack = { section = MoreSection.HUB },
                onAddDeal = onAddDeal,
                onParseFlyerText = onParseFlyerText,
                onSavePostalCodeAndMatch = onSavePostalCodeAndMatch,
                onAutoMatchFlyers = onAutoMatchFlyers,
                onDismissAiState = onDismissAiState,
                onToggleDealShown = onToggleDealShown,
                onDeleteDeal = onDeleteDeal,
                onSavePriceMatchStores = onSavePriceMatchStores
            )
        }
        MoreSection.HISTORY -> {
            BackHandler { section = MoreSection.HUB }
            HistoryView(
                history = uiState.history,
                onBack = { section = MoreSection.HUB },
                onCopyWeek = {
                    onCopyHistoryWeek(it)
                    section = MoreSection.HUB
                }
            )
        }
        MoreSection.HOUSEHOLD -> {
            BackHandler { section = MoreSection.HUB }
            HouseholdView(
                uiState = uiState,
                onBack = { section = MoreSection.HUB },
                onJoinHousehold = onJoinHousehold,
                onLoadCalendar = onLoadCalendar,
                onShowBanner = onShowBanner,
                onSignOut = onSignOut
            )
        }
    }
}

@Composable
private fun MoreHubView(
    uiState: MealPlannerUiState,
    onOpenActionItems: () -> Unit,
    onOpenPriceMatch: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenHousehold: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "More",
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }

        item {
            MoreMenuCard(
                icon = Icons.Rounded.Checklist,
                title = "Open Action Items",
                subtitle = "${uiState.openSetupCount} item(s) to finish — quantities, photos, expiry & to-dos",
                onClick = onOpenActionItems,
                testTag = "more_action_items_card"
            )
        }
        item {
            MoreMenuCard(
                icon = Icons.Rounded.LocalOffer,
                title = "Price Match & Checkout",
                subtitle = "${uiState.priceMatchDeals.size} deal(s) saved · Auto flyer match by postal code",
                onClick = onOpenPriceMatch,
                testTag = "more_price_match_card"
            )
        }
        item {
            MoreMenuCard(
                icon = Icons.Rounded.History,
                title = "Past Weeks History",
                subtitle = "${uiState.history.size} archived week(s) saved automatically",
                onClick = onOpenHistory,
                testTag = "more_history_card"
            )
        }
        item {
            MoreMenuCard(
                icon = Icons.Rounded.People,
                title = "Household Sync & Settings",
                subtitle = "Invite code ${uiState.household?.inviteCode ?: "—"} · ${uiState.household?.memberUids?.size ?: 1} connected",
                onClick = onOpenHousehold,
                testTag = "more_household_card"
            )
        }

        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Weekly rhythm & Phase 2 note", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = "• Shop Tuesday (Superstore student points)\n• Cook Sunday (Sun/Mon/Tue, chicken salad Sun)\n• Cook Wednesday (low effort)\n• Phase 2 planned: Tuesday evening garbage & recycling reminders.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun MoreMenuCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SubScreenHeader(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack, modifier = Modifier.testTag("more_sub_back_button")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
        }
        Text(text = title, style = MaterialTheme.typography.headlineMedium)
    }
}

@Composable
private fun PriceMatchView(
    uiState: MealPlannerUiState,
    onBack: () -> Unit,
    onAddDeal: (String, String, String, String, String) -> Unit,
    onParseFlyerText: (String) -> Unit,
    onSavePostalCodeAndMatch: (String) -> Unit,
    onAutoMatchFlyers: (Boolean) -> Unit,
    onDismissAiState: () -> Unit,
    onToggleDealShown: (String) -> Unit,
    onDeleteDeal: (String) -> Unit,
    onSavePriceMatchStores: (List<String>) -> Unit
) {
    var cashierMode by remember { mutableStateOf(false) }
    var postalInput by remember(uiState.household?.postalCode) {
        mutableStateOf(uiState.household?.postalCode ?: "")
    }
    var flyerText by remember { mutableStateOf("") }
    var dealItem by remember { mutableStateOf("") }
    var dealBrandSize by remember { mutableStateOf("") }
    var dealStore by remember { mutableStateOf("Walmart") }
    var dealPrice by remember { mutableStateOf("") }
    var newAcceptedStore by remember { mutableStateOf("") }

    val acceptedStores = uiState.household?.priceMatchStores?.ifEmpty {
        SeedData.DEFAULT_PRICE_MATCH_STORES
    } ?: SeedData.DEFAULT_PRICE_MATCH_STORES

    val savedPostal = uiState.household?.postalCode.orEmpty()

    // Automatically search local flyers when opening Price Match if a postal code is saved
    LaunchedEffect(savedPostal) {
        if (savedPostal.isNotBlank()) {
            onAutoMatchFlyers(false)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader("Price Match", onBack) }

        // Automatic Weekly Flyer Search by Canadian Postal Code
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Automatic weekly flyer match",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Enter your Canadian postal code once (synced to both phones). Whenever you pick meals, this tab automatically searches local flyers from your accepted stores for every item on your list.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = postalInput,
                            onValueChange = { postalInput = it.uppercase().take(7) },
                            label = { Text("Postal code (e.g. M5V 2T6)") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("price_match_postal_input")
                        )
                        Button(
                            onClick = { onSavePostalCodeAndMatch(postalInput) },
                            enabled = postalInput.isNotBlank() && uiState.aiState !is AiTaskState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(54.dp)
                                .testTag("save_postal_match_button")
                        ) {
                            Text("Save & scan")
                        }
                    }
                    if (savedPostal.isNotBlank()) {
                        OutlinedButton(
                            onClick = { onAutoMatchFlyers(true) },
                            enabled = uiState.aiState !is AiTaskState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("auto_match_refresh_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Refresh deals for this week's list")
                        }
                    }
                    AiTaskStatusCard(aiState = uiState.aiState, onDismiss = onDismissAiState)
                }
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GoldenContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Heads up: Uses Flipp/Reebee's public web flyer search (unofficial endpoint, free & no key). If a store flyer ever changes, manual entry and flyer-text paste below still work.",
                    style = MaterialTheme.typography.bodySmall,
                    color = OnGoldenContainer,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !cashierMode,
                    onClick = { cashierMode = false },
                    label = { Text("Manage deals (${uiState.priceMatchDeals.size})") },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                )
                FilterChip(
                    selected = cashierMode,
                    onClick = { cashierMode = true },
                    label = { Text("Cashier view") },
                    leadingIcon = { Icon(Icons.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("cashier_mode_chip")
                )
            }
        }

        if (cashierMode) {
            if (uiState.priceMatchDeals.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "No price-match deals added yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(uiState.priceMatchDeals, key = { it.id }) { deal ->
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = if (deal.shownAtCheckout) MaterialTheme.colorScheme.surfaceVariant
                        else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, if (deal.shownAtCheckout) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(22.dp))
                            .clickable { onToggleDealShown(deal.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = deal.itemName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    textDecoration = if (deal.shownAtCheckout) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (deal.brandAndSize.isNotBlank()) {
                                    Text(
                                        text = deal.brandAndSize,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = deal.competitorStore,
                                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = deal.priceText,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        } else {
            // Saved deals list
            if (uiState.priceMatchDeals.isNotEmpty()) {
                items(uiState.priceMatchDeals, key = { it.id }) { deal ->
                    DealManageCard(
                        deal = deal,
                        onToggleShown = { onToggleDealShown(deal.id) },
                        onDelete = { onDeleteDeal(deal.id) }
                    )
                }
            }

            // AI Flyer Text Matcher
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Paste flyer text → AI match", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = flyerText,
                            onValueChange = { flyerText = it },
                            placeholder = { Text("Paste weekly flyer text mentioning store, item, size, and price…") },
                            minLines = 3,
                            maxLines = 6,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("flyer_text_input")
                        )
                        Button(
                            onClick = { onParseFlyerText(flyerText) },
                            enabled = flyerText.isNotBlank() && uiState.aiState !is AiTaskState.Loading,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("match_flyer_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Match against my list")
                        }
                        AiTaskStatusCard(aiState = uiState.aiState, onDismiss = onDismissAiState)
                    }
                }
            }

            // Manual deal entry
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
                        Text("Add deal manually", style = MaterialTheme.typography.titleSmall)
                        OutlinedTextField(
                            value = dealItem,
                            onValueChange = { dealItem = it },
                            label = { Text("Item on list") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = dealBrandSize,
                            onValueChange = { dealBrandSize = it },
                            label = { Text("Exact brand, size & weight") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = dealStore,
                                onValueChange = { dealStore = it },
                                label = { Text("Store") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = dealPrice,
                                onValueChange = { dealPrice = it },
                                label = { Text("Price") },
                                singleLine = true,
                                modifier = Modifier.weight(0.7f)
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                onAddDeal(dealItem, dealBrandSize, dealStore, dealPrice, "")
                                dealItem = ""
                                dealBrandSize = ""
                                dealPrice = ""
                            },
                            enabled = dealItem.isNotBlank() && dealPrice.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save deal")
                        }
                    }
                }
            }

            // Editable accepted stores list
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Accepted stores (tap × to remove)", style = MaterialTheme.typography.titleSmall)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(acceptedStores, key = { it }) { st ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .height(36.dp)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            onSavePriceMatchStores(acceptedStores.filterNot { it == st })
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(st, style = MaterialTheme.typography.labelSmall)
                                        Icon(
                                            Icons.Rounded.Close,
                                            contentDescription = "Remove $st",
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newAcceptedStore,
                                onValueChange = { newAcceptedStore = it },
                                placeholder = { Text("Add store…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newAcceptedStore.isNotBlank() && newAcceptedStore.trim() !in acceptedStores) {
                                        onSavePriceMatchStores(acceptedStores + newAcceptedStore.trim())
                                        newAcceptedStore = ""
                                    }
                                },
                                modifier = Modifier.height(52.dp)
                            ) {
                                Text("Add")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DealManageCard(
    deal: PriceMatchDeal,
    onToggleShown: () -> Unit,
    onDelete: () -> Unit
) {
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
            IconButton(onClick = onToggleShown) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Toggle shown at checkout",
                    tint = if (deal.shownAtCheckout) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${deal.itemName} · ${deal.priceText}",
                    style = MaterialTheme.typography.titleSmall,
                    textDecoration = if (deal.shownAtCheckout) TextDecoration.LineThrough else TextDecoration.None
                )
                Text(
                    text = listOfNotNull(
                        deal.competitorStore.takeIf { it.isNotBlank() },
                        deal.brandAndSize.takeIf { it.isNotBlank() }
                    ).joinToString(" — "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Delete deal",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
private fun HistoryView(
    history: List<WeekHistory>,
    onBack: () -> Unit,
    onCopyWeek: (WeekHistory) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader("Past Weeks", onBack) }

        if (history.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "When a new Monday begins, last week is saved here automatically as \"Week of <date>\" so suggestions can learn your favorites.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(history, key = { it.weekStart }) { week ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(week.title, style = MaterialTheme.typography.titleMedium)
                            StatusPill(text = "Energy ${week.energy}/10")
                        }
                        week.days.forEach { d ->
                            Text(
                                text = "${d.day}: ${d.mealName} (×${d.servings})${if (d.cooked) " ✓" else ""}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        OutlinedButton(
                            onClick = { onCopyWeek(week) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                        ) {
                            Text("Copy to this week")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HouseholdView(
    uiState: MealPlannerUiState,
    onBack: () -> Unit,
    onJoinHousehold: (String) -> Unit,
    onLoadCalendar: () -> Unit,
    onShowBanner: (String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val user = remember { Firebase.auth.currentUser }
    val inviteCode = uiState.household?.inviteCode ?: ""
    var joinCode by remember { mutableStateOf("") }

    val calendarGranted = ContextCompat.checkSelfPermission(
        context, Manifest.permission.READ_CALENDAR
    ) == PackageManager.PERMISSION_GRANTED
    var hasCalendarPerm by remember { mutableStateOf(calendarGranted) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCalendarPerm = granted
        if (granted) onLoadCalendar()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { SubScreenHeader("Household Sync", onBack) }

        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("Signed in as", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(user?.displayName ?: "Google Account", style = MaterialTheme.typography.titleMedium)
                    Text(user?.email ?: "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(4.dp))
                    StatusPill(
                        text = "${uiState.household?.memberUids?.size ?: 1} phone(s) synced live",
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        // Invite spouse card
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
                    Text("Share with your spouse", style = MaterialTheme.typography.titleMedium)
                    Text(
                        text = "On the second phone, sign in with Google, open More → Household Sync, and enter this 6-character code.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = inviteCode.ifBlank { "……" },
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Fousee Invite", inviteCode))
                                onShowBanner("Copied code $inviteCode")
                            },
                            enabled = inviteCode.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("copy_invite_code_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Copy")
                        }
                        Button(
                            onClick = {
                                val sendIntent = Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(Intent.EXTRA_TEXT, "Join our Fousee household with code: $inviteCode")
                                    type = "text/plain"
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share household code"))
                            },
                            enabled = inviteCode.isNotBlank(),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("share_invite_code_button")
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share")
                        }
                    }
                }
            }
        }

        // Join existing household
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Join another household", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = joinCode,
                        onValueChange = { joinCode = it.uppercase().take(8) },
                        label = { Text("6-character invite code") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("join_household_code_input")
                    )
                    Button(
                        onClick = {
                            onJoinHousehold(joinCode)
                            joinCode = ""
                        },
                        enabled = joinCode.length >= 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("join_household_button")
                    ) {
                        Text("Join household")
                    }
                }
            }
        }

        // Optional Calendar permission status
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Calendar check (optional)", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (hasCalendarPerm) "Enabled — reads busy events on demand"
                            else "Reads next 7 days only when you tap the calendar button.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            if (hasCalendarPerm) onLoadCalendar()
                            else permissionLauncher.launch(Manifest.permission.READ_CALENDAR)
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (hasCalendarPerm) "Check" else "Allow")
                    }
                }
            }
        }

        // Compliant GitHub Releases update checker (opens browser, no REQUEST_INSTALL_PACKAGES)
        item {
            AppUpdatesCard()
        }

        // Sign out
        item {
            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(8.dp))
                Text("Sign out", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}
