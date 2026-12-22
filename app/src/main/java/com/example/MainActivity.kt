package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Kitchen
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.signOut
import com.example.data.HouseholdRepository
import com.example.firebase.configureAppCheck
import com.example.ui.components.EnergyDragWheelDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.MealsScreen
import com.example.ui.screens.MoreScreen
import com.example.ui.screens.PantryScreen
import com.example.ui.screens.PlanScreen
import com.example.ui.screens.ShoppingListScreen
import com.example.ui.theme.MealPlannerTheme
import com.example.viewmodel.MealPlannerViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

private enum class AppTab(val label: String, val icon: ImageVector, val testTag: String) {
    PLAN("Plan", Icons.Rounded.CalendarToday, "nav_plan"),
    MEALS("Meals", Icons.Rounded.RestaurantMenu, "nav_meals"),
    LIST("List", Icons.Rounded.ShoppingCart, "nav_list"),
    PANTRY("Pantry", Icons.Rounded.Kitchen, "nav_pantry"),
    MORE("More", Icons.Rounded.MoreHoriz, "nav_more")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must run before any Firebase AI Logic / Auth / Firestore ViewModels or Composables.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            MealPlannerTheme {
                MealPlannerRoot()
            }
        }
    }
}

@Composable
private fun MealPlannerRoot() {
    val auth = remember { Firebase.auth }
    var currentUserId by remember { mutableStateOf(auth.currentUser?.uid) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUserId = firebaseAuth.currentUser?.uid
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val uid = currentUserId
    if (uid == null) {
        AuthScreen(onSignedIn = { currentUserId = auth.currentUser?.uid })
    } else {
        key(uid) {
            SignedInAppShell(uid = uid)
        }
    }
}

@Composable
private fun SignedInAppShell(uid: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val vm: MealPlannerViewModel = viewModel(
        key = uid,
        factory = remember(context) {
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MealPlannerViewModel(HouseholdRepository(context.applicationContext)) as T
                }
            }
        }
    )

    val uiState by vm.uiState.collectAsStateWithLifecycle()
    var selectedTab by remember { mutableIntStateOf(0) }
    var actionItemsTrigger by remember { mutableIntStateOf(0) }

    // Auto-clear transient status banners gently
    LaunchedEffect(uiState.statusBanner) {
        if (uiState.statusBanner != null) {
            delay(3500)
            vm.showBanner(null)
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                AppTab.entries.forEachIndexed { idx, tab ->
                    NavigationBarItem(
                        selected = selectedTab == idx,
                        onClick = { selectedTab = idx },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label
                            )
                        },
                        label = { Text(tab.label) },
                        modifier = Modifier.testTag(tab.testTag)
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.isBootstrapping) {
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Text(
                        text = "Syncing your kitchen…",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
            } else {
                when (AppTab.entries[selectedTab]) {
                    AppTab.PLAN -> PlanScreen(
                        uiState = uiState,
                        onOpenEnergyWheel = vm::openEnergyWheel,
                        onSuggestFreshWeek = vm::suggestFreshWeekWithAi,
                        onDismissAiState = vm::clearAiState,
                        onAssignMeal = vm::assignMealToDay,
                        onRemoveMeal = vm::removeMealFromDay,
                        onMoveOrSwapDay = vm::moveOrSwapDay,
                        onCycleWhoIsOut = vm::cycleWhoIsOut,
                        onCycleServings = vm::cycleServings,
                        onSuggestAnother = vm::suggestAnotherForDay,
                        onMarkCooked = vm::markDayCooked,
                        onToggleStapleHave = vm::toggleStapleHave,
                        onMarkStapleOutAndAdd = vm::markStapleOutAndAddToList,
                        onLoadCalendar = { vm.loadCalendarEvents(context) },
                        onJumpToPantry = { selectedTab = AppTab.PANTRY.ordinal },
                        onJumpToActionItems = {
                            actionItemsTrigger++
                            selectedTab = AppTab.MORE.ordinal
                        }
                    )

                    AppTab.MEALS -> MealsScreen(
                        uiState = uiState,
                        onAssignMealToDay = { day, mealId, note ->
                            vm.assignMealToDay(day, mealId, note)
                        },
                        onToggleBeano = vm::toggleMealBeano,
                        onUpdateMealPhoto = vm::updateMealPhoto,
                        onUpdateIngredientQty = vm::updateMealIngredientQty,
                        onDeleteCustomMeal = vm::deleteCustomMeal,
                        onExtractRecipe = vm::extractRecipeWithAi,
                        onClearExtractedDraft = vm::clearExtractedDraft,
                        onSaveNewMeal = vm::saveNewMeal,
                        onImportSpreadsheetMeals = vm::importSpreadsheetMeals
                    )

                    AppTab.LIST -> ShoppingListScreen(
                        uiState = uiState,
                        onToggleBought = vm::toggleShoppingItemBought,
                        onAddExtraItem = vm::addExtraShoppingItem,
                        onImportKeepPaste = vm::importFromKeepPaste,
                        onMoveToStore = vm::moveItemToStore,
                        onClearChecked = vm::clearCheckedShoppingItems,
                        onShowBanner = vm::showBanner
                    )

                    AppTab.PANTRY -> PantryScreen(
                        uiState = uiState,
                        onAdjustQty = vm::adjustInventoryQty,
                        onToggleStapleHave = vm::toggleStapleHave,
                        onMarkStapleOutAndAdd = vm::markStapleOutAndAddToList,
                        onAddOrUpdateItem = vm::addOrUpdateInventoryItem
                    )

                    AppTab.MORE -> MoreScreen(
                        uiState = uiState,
                        openActionItemsTrigger = actionItemsTrigger,
                        onAddDeal = vm::addPriceMatchDeal,
                        onParseFlyerText = vm::parseFlyerTextWithAi,
                        onSavePostalCodeAndMatch = vm::savePostalCodeAndMatch,
                        onAutoMatchFlyers = vm::autoMatchWeeklyFlyers,
                        onDismissAiState = vm::clearAiState,
                        onToggleDealShown = vm::toggleDealShown,
                        onDeleteDeal = vm::deleteDeal,
                        onSavePriceMatchStores = vm::savePriceMatchStores,
                        onCopyHistoryWeek = { week ->
                            vm.copyWeekFromHistory(week)
                            selectedTab = AppTab.PLAN.ordinal
                        },
                        onJoinHousehold = vm::joinHousehold,
                        onLoadCalendar = { vm.loadCalendarEvents(context) },
                        onShowBanner = vm::showBanner,
                        onBulkSaveMealIngredients = vm::bulkUpdateMealIngredients,
                        onUpdateMealPhoto = vm::updateMealPhoto,
                        onSetInventoryExpiry = vm::setInventoryExpiryDate,
                        onAddCustomTodo = vm::addCustomTodo,
                        onToggleTodoDone = vm::toggleTodoDone,
                        onDeleteTodo = vm::deleteTodo,
                        onJumpToPantry = { selectedTab = AppTab.PANTRY.ordinal },
                        onSignOut = {
                            signOut(credentialManager, scope)
                        }
                    )
                }
            }

            // Gentle floating status banner / sync error retry
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                AnimatedVisibility(visible = uiState.syncError != null) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp)
                    ) {
                        androidx.compose.foundation.layout.Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = uiState.syncError ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                vm.clearSyncError()
                                vm.bootstrap()
                            }) {
                                Text("Retry")
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = uiState.statusBanner != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.onBackground,
                        shadowElevation = 4.dp
                    ) {
                        Text(
                            text = uiState.statusBanner ?: "",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.background,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        }
    }

    if (uiState.showEnergyWheel) {
        EnergyDragWheelDialog(
            initialEnergy = uiState.energy,
            onSave = { value -> vm.dismissEnergyWheel(value) },
            onSkip = { vm.dismissEnergyWheel(null) }
        )
    }
}
