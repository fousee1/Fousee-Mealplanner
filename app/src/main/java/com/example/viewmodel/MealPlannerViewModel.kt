package com.example.viewmodel

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CalendarReader
import com.example.data.FlyerSearchRepository
import com.example.data.HouseholdRepository
import com.example.data.GeminiAiRepository
import com.example.data.PlanDocSnapshot
import com.example.data.SeedData
import com.example.data.SpreadsheetMeals
import com.example.model.ActionTodoItem
import com.example.model.AiTaskState
import com.example.model.CalendarEventHint
import com.example.model.DayKey
import com.example.model.HouseholdInfo
import com.example.model.Ingredient
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.model.MealExtractionResult
import com.example.model.OutStatus
import com.example.model.PlanDay
import com.example.model.PlanDaySummary
import com.example.model.PriceMatchDeal
import com.example.model.ProteinType
import com.example.model.ShoppingItem
import com.example.model.WeekHistory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.util.UUID

data class IngredientCheck(
    val ingredient: Ingredient,
    val have: Boolean,
    val isStaple: Boolean,
    val haveQty: Double = 0.0
)

data class MealPantrySummary(
    val checks: List<IngredientCheck>,
    val haveCount: Int,
    val missingCount: Int
) {
    val totalCount: Int get() = checks.size
    val canMakeNow: Boolean get() = totalCount > 0 && missingCount == 0
}

data class MealPlannerUiState(
    val isBootstrapping: Boolean = true,
    val syncError: String? = null,
    val statusBanner: String? = null,
    val household: HouseholdInfo? = null,
    val meals: List<Meal> = SeedData.SEED_MEALS,
    val planDays: List<PlanDay> = emptyList(),
    val weekStart: String = SeedData.currentMondayIso(),
    val energy: Int = 6,
    val lastEnergyPromptWeek: String = "",
    val inventory: List<InventoryItem> = SeedData.SEED_STAPLES,
    val shoppingExtras: List<ShoppingItem> = emptyList(),
    val priceMatchDeals: List<PriceMatchDeal> = emptyList(),
    val history: List<WeekHistory> = emptyList(),
    val todos: List<ActionTodoItem> = emptyList(),
    val calendarHints: List<CalendarEventHint> = emptyList(),
    val hasCheckedCalendar: Boolean = false,
    val aiState: AiTaskState = AiTaskState.Idle,
    val extractedDraft: MealExtractionResult? = null,
    val showEnergyWheel: Boolean = false
) {
    val mealsMissingQuantities: List<Meal>
        get() = meals.filter { m -> m.ingredients.any { !it.isStaple && (it.qty == null || it.qty <= 0.0) } }

    val mealsMissingPhotos: List<Meal>
        get() = meals.filter { m -> m.photoUrl.isBlank() && m.drawableKey.isBlank() }

    val unimportedSpreadsheetMealsCount: Int
        get() {
            val existingIds = meals.map { it.id }.toSet()
            val existingNames = meals.map { SeedData.normalizeKey(it.name) }.toSet()
            return SpreadsheetMeals.ALL.count { m ->
                m.id !in existingIds && SeedData.normalizeKey(m.name) !in existingNames
            }
        }

    val exactStockItems: List<InventoryItem>
        get() = inventory.filter { !it.stapleFlag }

    val exactStockMissingExpiry: List<InventoryItem>
        get() = exactStockItems.filter { it.expiryDate.isBlank() }

    val openSetupCount: Int
        get() {
            var count = mealsMissingQuantities.size + mealsMissingPhotos.size + exactStockMissingExpiry.size
            if (exactStockItems.isEmpty()) count++
            if ((household?.postalCode ?: "").isBlank()) count++
            if ((household?.memberUids?.size ?: 1) < 2) count++
            count += todos.count { !it.done }
            return count
        }

    val expiringSoon: List<InventoryItem>
        get() = inventory.filter { item ->
            !item.stapleFlag && item.expiryDate.isNotBlank() &&
                (SeedData.daysUntilIso(item.expiryDate) ?: 999) in -7..30 &&
                item.qty > 0.0
        }.sortedBy { SeedData.daysUntilIso(it.expiryDate) ?: 999 }

    val staplesNeededThisWeek: List<InventoryItem>
        get() {
            val activeMealIds = planDays.filter { !it.cooked && it.mealId.isNotBlank() }.map { it.mealId }.toSet()
            val neededKeys = meals.filter { it.id in activeMealIds }
                .flatMap { it.ingredients }
                .map { SeedData.normalizeKey(it.name) }
                .toSet()
            return inventory.filter { it.stapleFlag && SeedData.normalizeKey(it.name) in neededKeys }
        }

    fun mealById(id: String): Meal? = meals.firstOrNull { it.id == id }

    fun planFor(day: DayKey): PlanDay? = planDays.firstOrNull { it.day == day.name }

    /**
     * Checks each ingredient in [meal] against Pantry exact stock and weekly staples,
     * staying consistent with [buildShoppingList].
     */
    fun ingredientCheckFor(meal: Meal, servings: Int = meal.defaultServings): MealPantrySummary {
        val scale = servings.coerceAtLeast(1).toDouble() / meal.defaultServings.coerceAtLeast(1).toDouble()
        val checks = meal.ingredients.map { ing ->
            val k = SeedData.normalizeKey(ing.name)
            if (ing.isStaple) {
                val staple = inventory.firstOrNull { it.stapleFlag && SeedData.normalizeKey(it.name) == k }
                val have = staple == null || staple.haveStaple
                IngredientCheck(ingredient = ing, have = have, isStaple = true)
            } else {
                val invItem = inventory.firstOrNull { !it.stapleFlag && SeedData.normalizeKey(it.name) == k }
                val qtyHave = invItem?.qty ?: 0.0
                val needed = if (ing.qty != null && ing.qty > 0.0) ing.qty * scale else 0.0
                val have = if (needed > 0.0) qtyHave >= needed - 0.001 else qtyHave > 0.0
                IngredientCheck(ingredient = ing, have = have, isStaple = false, haveQty = qtyHave)
            }
        }
        val haveCount = checks.count { it.have }
        return MealPantrySummary(
            checks = checks,
            haveCount = haveCount,
            missingCount = checks.size - haveCount
        )
    }

    /** Builds combined shopping list: un-cooked planned meals minus Pantry inventory + extra/Keep items. */
    fun buildShoppingList(): List<ShoppingItem> {
        val mealNeeds = linkedMapOf<String, Pair<Ingredient, Double>>()
        val storeOverride = mutableMapOf<String, String>()
        val extraByKey = shoppingExtras.associateBy { SeedData.normalizeKey(it.name) }

        planDays.filter { !it.cooked && it.mealId.isNotBlank() }.forEach { pd ->
            val meal = mealById(pd.mealId) ?: return@forEach
            val scale = pd.servings.toDouble() / meal.defaultServings.coerceAtLeast(1).toDouble()
            meal.ingredients.forEach { ing ->
                val k = SeedData.normalizeKey(ing.name)
                if (ing.isStaple) {
                    val staple = inventory.firstOrNull { it.stapleFlag && SeedData.normalizeKey(it.name) == k }
                    if (staple == null || staple.haveStaple) return@forEach
                }
                val addQty = (ing.qty ?: 1.0) * scale
                val existing = mealNeeds[k]
                if (existing == null) {
                    mealNeeds[k] = ing to addQty
                } else {
                    mealNeeds[k] = existing.first to (existing.second + addQty)
                }
                extraByKey[k]?.store?.let { storeOverride[k] = it }
            }
        }

        val combined = mutableListOf<ShoppingItem>()

        // Planned meal shortages
        mealNeeds.forEach { (k, pair) ->
            val (ing, rawNeeded) = pair
            val invItem = inventory.firstOrNull { !it.stapleFlag && SeedData.normalizeKey(it.name) == k }
            val have = invItem?.qty ?: 0.0
            val shortage = rawNeeded - have
            val manualMarker = shoppingExtras.firstOrNull { SeedData.normalizeKey(it.name) == k && it.isExtra }
            if (shortage > 0.01 && manualMarker == null) {
                val rounded = if (shortage % 1.0 == 0.0) shortage else kotlin.math.ceil(shortage * 10.0) / 10.0
                combined.add(
                    ShoppingItem(
                        id = "meal_$k",
                        name = ing.name,
                        qty = rounded,
                        unit = ing.unit,
                        store = storeOverride[k] ?: "Superstore",
                        section = SeedData.classifyAisle(ing.name),
                        checked = false,
                        isExtra = false,
                        sourceNote = if (have > 0) "Need ${formatQty(rounded)} more" else "For plan"
                    )
                )
            }
        }

        // Manual / Keep-pasted / checked-off items
        shoppingExtras.forEach { extra ->
            combined.add(extra)
        }

        return combined.sortedWith(
            compareBy<ShoppingItem>(
                { it.checked },
                { storeOrderIndex(it.store, it.section) },
                { it.name.lowercase() }
            )
        )
    }

    private fun storeOrderIndex(store: String, section: String): Int {
        return if (store == "Superstore") {
            val idx = SeedData.SUPERSTORE_AISLES.indexOf(section)
            if (idx >= 0) idx else 99
        } else {
            0
        }
    }

    companion object {
        fun formatQty(q: Double): String {
            return if (q % 1.0 == 0.0) q.toInt().toString()
            else String.format(java.util.Locale.ROOT, "%.1f", q)
        }
    }
}

class MealPlannerViewModel(
    private val householdRepo: HouseholdRepository,
    private val aiRepo: GeminiAiRepository = GeminiAiRepository(),
    private val flyerRepo: FlyerSearchRepository = FlyerSearchRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(MealPlannerUiState())
    val uiState: StateFlow<MealPlannerUiState> = _uiState.asStateFlow()

    private var activeHouseholdId: String? = null
    private var didCheckRollover = false
    private var didAutoMergeAllMeals = false
    private var lastAutoMatchSignature: String = ""

    init {
        bootstrap()
    }

    fun bootstrap() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isBootstrapping = true, syncError = null)
            householdRepo.ensureHousehold()
                .onSuccess { hh ->
                    activeHouseholdId = hh.id
                    _uiState.value = _uiState.value.copy(
                        isBootstrapping = false,
                        household = hh,
                        weekStart = hh.weekStart,
                        energy = hh.energy
                    )
                    startListeners(hh.id)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        isBootstrapping = false,
                        syncError = err.localizedMessage ?: "Couldn't connect to cloud sync."
                    )
                }
        }
    }

    private fun startListeners(hhId: String) {
        viewModelScope.launch {
            householdRepo.observeHousehold(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { hh ->
                    _uiState.value = _uiState.value.copy(household = hh)
                }
        }
        viewModelScope.launch {
            householdRepo.observeMeals(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { meals ->
                    _uiState.value = _uiState.value.copy(meals = meals)
                    if (!didAutoMergeAllMeals && meals.isNotEmpty()) {
                        didAutoMergeAllMeals = true
                        autoMergeAllRecipesIfNeeded(hhId, meals)
                    }
                }
        }
        viewModelScope.launch {
            householdRepo.observePlan(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { snap ->
                    applyPlanSnapshot(hhId, snap)
                }
        }
        viewModelScope.launch {
            householdRepo.observeInventory(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { inv ->
                    _uiState.value = _uiState.value.copy(inventory = inv)
                }
        }
        viewModelScope.launch {
            householdRepo.observeShoppingExtras(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { extras ->
                    _uiState.value = _uiState.value.copy(shoppingExtras = extras)
                }
        }
        viewModelScope.launch {
            householdRepo.observePriceMatchDeals(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { deals ->
                    _uiState.value = _uiState.value.copy(priceMatchDeals = deals)
                }
        }
        viewModelScope.launch {
            householdRepo.observeHistory(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { hist ->
                    _uiState.value = _uiState.value.copy(history = hist)
                }
        }
        viewModelScope.launch {
            householdRepo.observeTodos(hhId)
                .catch { e -> handleStreamError(e) }
                .collectLatest { todoList ->
                    _uiState.value = _uiState.value.copy(todos = todoList)
                }
        }
    }

    private fun handleStreamError(error: Throwable) {
        val firestoreErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreErr == null && error is CancellationException) return
        val msg = (firestoreErr ?: error).message ?: "Sync interrupted."
        Log.e("MealPlannerVM", "Stream error: $msg", error)
        _uiState.value = _uiState.value.copy(syncError = msg)
    }

    private fun applyPlanSnapshot(hhId: String, snap: PlanDocSnapshot) {
        val currentMon = SeedData.currentMondayIso()
        val shouldShowEnergyWheel = snap.lastEnergyPromptWeek != currentMon
        _uiState.value = _uiState.value.copy(
            planDays = snap.days,
            weekStart = snap.weekStart,
            energy = snap.energy,
            lastEnergyPromptWeek = snap.lastEnergyPromptWeek,
            showEnergyWheel = if (didCheckRollover) _uiState.value.showEnergyWheel else shouldShowEnergyWheel
        )
        if (!didCheckRollover) {
            didCheckRollover = true
            if (snap.weekStart.isNotBlank() && snap.weekStart != currentMon) {
                rolloverToNewWeek(hhId, snap, currentMon)
            }
        }
    }

    private fun rolloverToNewWeek(hhId: String, oldSnap: PlanDocSnapshot, currentMon: String) {
        viewModelScope.launch {
            val state = _uiState.value
            if (oldSnap.days.any { it.mealId.isNotBlank() }) {
                val archive = WeekHistory(
                    weekStart = oldSnap.weekStart,
                    title = SeedData.formatWeekTitle(oldSnap.weekStart),
                    energy = oldSnap.energy,
                    days = oldSnap.days.map { d ->
                        PlanDaySummary(
                            day = d.day,
                            mealId = d.mealId,
                            mealName = state.mealById(d.mealId)?.name ?: d.mealId,
                            servings = d.servings,
                            cooked = d.cooked,
                            whoIsOut = d.whoIsOut
                        )
                    }
                )
                val nextHist = (listOf(archive) + state.history.filterNot { it.weekStart == archive.weekStart }).take(52)
                householdRepo.saveHistory(hhId, nextHist)
            }
            // Start fresh week keeping Sunday chicken salad default
            val resetPlan = listOf(
                PlanDay(
                    day = DayKey.SUN.name,
                    mealId = "s1",
                    servings = 4,
                    cooked = false,
                    whoIsOut = OutStatus.HOME.name,
                    reasonNote = "Sunday default"
                )
            )
            householdRepo.savePlan(hhId, resetPlan, currentMon, oldSnap.energy, "")
            showBanner("New week started! Last week was saved to History.")
        }
    }

    fun showBanner(msg: String?) {
        _uiState.value = _uiState.value.copy(statusBanner = msg)
    }

    fun clearAiState() {
        _uiState.value = _uiState.value.copy(aiState = AiTaskState.Idle)
    }

    fun clearSyncError() {
        _uiState.value = _uiState.value.copy(syncError = null)
    }

    fun openEnergyWheel() {
        _uiState.value = _uiState.value.copy(showEnergyWheel = true)
    }

    fun dismissEnergyWheel(saveEnergy: Int?) {
        val hhId = activeHouseholdId
        val nextEnergy = saveEnergy ?: _uiState.value.energy
        val week = SeedData.currentMondayIso()
        _uiState.value = _uiState.value.copy(
            energy = nextEnergy,
            lastEnergyPromptWeek = week,
            showEnergyWheel = false
        )
        if (hhId != null) {
            viewModelScope.launch {
                householdRepo.savePlan(hhId, _uiState.value.planDays, _uiState.value.weekStart, nextEnergy, week)
            }
        }
    }

    // --- Week Planning (strictly 1 meal per day) ---

    fun assignMealToDay(day: DayKey, mealId: String, reasonNote: String = "") {
        val hhId = activeHouseholdId ?: return
        val current = _uiState.value.planDays.toMutableList()
        val existingIdx = current.indexOfFirst { it.day == day.name }
        val existingOut = if (existingIdx >= 0) OutStatus.fromName(current[existingIdx].whoIsOut) else OutStatus.HOME
        val servings = if (existingOut == OutStatus.BOTH_OUT) 4 else existingOut.defaultServings.coerceAtLeast(2)
        val updated = PlanDay(
            day = day.name,
            mealId = mealId,
            servings = servings,
            cooked = false,
            whoIsOut = if (existingOut == OutStatus.BOTH_OUT) OutStatus.HOME.name else existingOut.name,
            reasonNote = reasonNote
        )
        if (existingIdx >= 0) current[existingIdx] = updated else current.add(updated)
        persistPlan(hhId, current)
        showBanner("Set ${day.shortLabel} to ${_uiState.value.mealById(mealId)?.name ?: "meal"}")
    }

    fun removeMealFromDay(day: DayKey) {
        val hhId = activeHouseholdId ?: return
        val current = _uiState.value.planDays.toMutableList()
        val idx = current.indexOfFirst { it.day == day.name }
        if (idx >= 0) {
            val existing = current[idx]
            if (OutStatus.fromName(existing.whoIsOut) == OutStatus.HOME) {
                current.removeAt(idx)
            } else {
                current[idx] = existing.copy(mealId = "", cooked = false, reasonNote = "")
            }
            persistPlan(hhId, current)
        }
    }

    fun moveOrSwapDay(from: DayKey, to: DayKey) {
        if (from == to) return
        val hhId = activeHouseholdId ?: return
        val list = _uiState.value.planDays.toMutableList()
        val fromIdx = list.indexOfFirst { it.day == from.name }
        if (fromIdx < 0) return
        val toIdx = list.indexOfFirst { it.day == to.name }
        val fromItem = list[fromIdx]
        if (toIdx >= 0) {
            val toItem = list[toIdx]
            list[fromIdx] = toItem.copy(day = from.name, whoIsOut = fromItem.whoIsOut)
            list[toIdx] = fromItem.copy(day = to.name, whoIsOut = toItem.whoIsOut)
        } else {
            list[fromIdx] = fromItem.copy(day = to.name)
        }
        persistPlan(hhId, list)
        showBanner("Swapped ${from.shortLabel} ↔ ${to.shortLabel}")
    }

    fun cycleWhoIsOut(day: DayKey) {
        val hhId = activeHouseholdId ?: return
        val list = _uiState.value.planDays.toMutableList()
        val idx = list.indexOfFirst { it.day == day.name }
        if (idx >= 0) {
            val cur = list[idx]
            val nextOut = OutStatus.fromName(cur.whoIsOut).next()
            // Spec: Default 4; 3 if one person eats out; 0 if both out
            val newServings = nextOut.defaultServings
            list[idx] = cur.copy(
                whoIsOut = nextOut.name,
                servings = newServings
            )
        } else {
            list.add(
                PlanDay(
                    day = day.name,
                    mealId = "",
                    servings = OutStatus.ME_OUT.defaultServings,
                    cooked = false,
                    whoIsOut = OutStatus.ME_OUT.name
                )
            )
        }
        persistPlan(hhId, list)
    }

    fun cycleServings(day: DayKey) {
        val hhId = activeHouseholdId ?: return
        val list = _uiState.value.planDays.toMutableList()
        val idx = list.indexOfFirst { it.day == day.name }
        if (idx < 0) return
        val cur = list[idx]
        val cycle = listOf(2, 3, 4, 5, 6, 8)
        val next = cycle.getOrElse((cycle.indexOf(cur.servings) + 1) % cycle.size) { 4 }
        list[idx] = cur.copy(servings = next)
        persistPlan(hhId, list)
    }

    fun suggestAnotherForDay(day: DayKey) {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val current = state.planFor(day)
        val usedIds = state.planDays.filter { it.day != day.name && it.mealId.isNotBlank() }.map { it.mealId }.toSet()
        val neighbors = neighborsOf(day).mapNotNull { state.planFor(it)?.mealId }.mapNotNull { state.mealById(it) }
        val neighborProteins = neighbors.map { it.protein }.toSet()
        val neighborCarbs = neighbors.map { it.carb }.filter { it.isNotBlank() }.toSet()

        val candidates = state.meals.filter { it.id != current?.mealId && it.id !in usedIds }
        val preferred = candidates.filter {
            it.protein !in neighborProteins && (it.carb.isBlank() || it.carb !in neighborCarbs) &&
                (day != DayKey.WED || it.effort == "EASY")
        }.ifEmpty {
            candidates.filter { it.protein !in neighborProteins }
        }.ifEmpty { candidates }

        val pick = preferred.randomOrNull()
        if (pick != null) {
            val reason = when {
                day == DayKey.WED && pick.effort == "EASY" -> "Low effort for Wed"
                pick.protein !in neighborProteins -> "Alternates protein"
                else -> "Fresh pick"
            }
            assignMealToDay(day, pick.id, reason)
        } else {
            showBanner("No other unused meal fits ${day.shortLabel}.")
        }
    }

    fun markDayCooked(day: DayKey) {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val pd = state.planFor(day) ?: return
        if (pd.cooked || pd.mealId.isBlank()) return
        val meal = state.mealById(pd.mealId) ?: return

        val updatedPlan = state.planDays.map {
            if (it.day == day.name) it.copy(cooked = true) else it
        }
        persistPlan(hhId, updatedPlan)

        // Exact quantity deduction when amounts are known; staples untouched!
        val scale = pd.servings.toDouble() / meal.defaultServings.coerceAtLeast(1).toDouble()
        val invMap = state.inventory.associateBy { SeedData.normalizeKey(it.name) }.toMutableMap()
        var deductedCount = 0
        meal.ingredients.forEach { ing ->
            if (ing.isStaple || ing.qty == null || ing.qty <= 0.0) return@forEach
            val k = SeedData.normalizeKey(ing.name)
            val existing = invMap[k] ?: return@forEach
            if (existing.stapleFlag) return@forEach
            val nextQty = (existing.qty - (ing.qty * scale)).coerceAtLeast(0.0)
            invMap[k] = existing.copy(qty = nextQty)
            deductedCount++
        }
        if (deductedCount > 0) {
            persistInventory(hhId, invMap.values.toList())
            showBanner("Cooked! Deducted $deductedCount exact amount(s) from Pantry.")
        } else {
            showBanner("Marked ${day.shortLabel} cooked. Add ingredient amounts to auto-deduct exact quantities.")
        }
    }

    fun suggestFreshWeekWithAi() {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val emptyDays = DayKey.entries.filter { dk ->
            val p = state.planFor(dk)
            (p == null || p.mealId.isBlank()) && OutStatus.fromName(p?.whoIsOut) != OutStatus.BOTH_OUT
        }
        if (emptyDays.isEmpty()) {
            showBanner("All days already have meals. Clear a day to get a fresh suggestion.")
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiState = AiTaskState.Loading("Planning your week with Gemini…"))
            try {
                val aiSuggestions = aiRepo.suggestWeekPlan(
                    emptyDays = emptyDays,
                    existingPlan = state.planDays,
                    meals = state.meals,
                    energy = state.energy,
                    history = state.history,
                    expiringItems = state.expiringSoon
                )
                val updated = state.planDays.toMutableList()
                val usedIds = updated.filter { it.mealId.isNotBlank() }.map { it.mealId }.toMutableSet()

                aiSuggestions.forEach { s ->
                    if (s.mealId in usedIds) return@forEach
                    val existingIdx = updated.indexOfFirst { it.day == s.day.name }
                    val out = if (existingIdx >= 0) OutStatus.fromName(updated[existingIdx].whoIsOut) else OutStatus.HOME
                    val newDay = PlanDay(
                        day = s.day.name,
                        mealId = s.mealId,
                        servings = out.defaultServings.coerceAtLeast(2),
                        cooked = false,
                        whoIsOut = out.name,
                        reasonNote = s.reason
                    )
                    if (existingIdx >= 0) updated[existingIdx] = newDay else updated.add(newDay)
                    usedIds.add(s.mealId)
                }

                // Fill any remaining empty days cleanly honoring Sunday = Chicken Salad & Wed = Easy
                emptyDays.forEach { dk ->
                    if (updated.any { it.day == dk.name && it.mealId.isNotBlank() }) return@forEach
                    val pick = if (dk == DayKey.SUN && "s1" !in usedIds) {
                        state.mealById("s1")
                    } else {
                        state.meals.filter { it.id !in usedIds && (dk != DayKey.WED || it.effort == "EASY") }.randomOrNull()
                            ?: state.meals.firstOrNull { it.id !in usedIds }
                    }
                    if (pick != null) {
                        val note = if (dk == DayKey.SUN) "Sunday default" else if (dk == DayKey.WED) "Low effort for Wed" else "Varied protein & carb"
                        val existingIdx = updated.indexOfFirst { it.day == dk.name }
                        val out = if (existingIdx >= 0) OutStatus.fromName(updated[existingIdx].whoIsOut) else OutStatus.HOME
                        val newDay = PlanDay(dk.name, pick.id, out.defaultServings.coerceAtLeast(2), false, out.name, note)
                        if (existingIdx >= 0) updated[existingIdx] = newDay else updated.add(newDay)
                        usedIds.add(pick.id)
                    }
                }

                persistPlan(hhId, updated)
                _uiState.value = _uiState.value.copy(aiState = AiTaskState.Success("Week filled! Tap any meal to tweak or swap."))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MealPlannerVM", "AI week suggestion failed", e)
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Error(e.localizedMessage ?: "Couldn't reach Gemini right now.")
                )
            }
        }
    }

    fun copyWeekFromHistory(week: WeekHistory) {
        val hhId = activeHouseholdId ?: return
        val copied = week.days.filter { it.mealId.isNotBlank() && _uiState.value.mealById(it.mealId) != null }.map { d ->
            PlanDay(
                day = d.day,
                mealId = d.mealId,
                servings = d.servings,
                cooked = false,
                whoIsOut = d.whoIsOut,
                reasonNote = "From ${week.title}"
            )
        }
        persistPlan(hhId, copied)
        showBanner("Copied ${week.title} to this week.")
    }

    // --- Meals & AI Recipe Extraction ---

    fun extractRecipeWithAi(rawTextOrUrl: String, recipePhoto: Bitmap?) {
        val trimmed = rawTextOrUrl.trim()
        if (trimmed.isBlank() && recipePhoto == null) {
            _uiState.value = _uiState.value.copy(aiState = AiTaskState.Error("Paste a recipe link/text or attach a photo first."))
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                aiState = AiTaskState.Loading("Reading recipe with Gemini…"),
                extractedDraft = null
            )
            try {
                val urlMatch = Regex("https?://\\S+").find(trimmed)?.value
                val page = if (urlMatch != null) aiRepo.fetchRecipePage(urlMatch) else null
                val draft = aiRepo.extractRecipe(trimmed, page, recipePhoto)
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Success("Recipe ready to review! Verify amounts before saving."),
                    extractedDraft = draft
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MealPlannerVM", "Recipe extraction failed", e)
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Error(e.localizedMessage ?: "Couldn't read that recipe.")
                )
            }
        }
    }

    fun clearExtractedDraft() {
        _uiState.value = _uiState.value.copy(extractedDraft = null, aiState = AiTaskState.Idle)
    }

    fun saveNewMeal(
        name: String,
        servings: Int,
        photoUrl: String,
        needsBeano: Boolean,
        effort: String,
        ingredients: List<Ingredient>,
        sourceUrl: String = ""
    ) {
        val hhId = activeHouseholdId ?: return
        val protein = SeedData.detectProtein(name, ingredients.map { it.name })
        val carb = SeedData.detectCarb(name, ingredients.map { it.name })
        val meal = Meal(
            id = "c_${UUID.randomUUID().toString().take(8)}",
            name = name.trim(),
            photoUrl = photoUrl.trim(),
            needsBeano = needsBeano,
            defaultServings = servings.coerceIn(1, 12),
            effort = effort,
            protein = protein.name,
            carb = carb,
            sourceUrl = sourceUrl,
            lowFodmapWarning = SeedData.detectGarlicWarning(ingredients),
            isCustom = true,
            ingredients = ingredients.filter { it.name.isNotBlank() }
        )
        val next = _uiState.value.meals + meal
        persistMeals(hhId, next)
        _uiState.value = _uiState.value.copy(extractedDraft = null, aiState = AiTaskState.Idle)
        showBanner("Saved ${meal.name}")
    }

    fun toggleMealBeano(mealId: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.meals.map { if (it.id == mealId) it.copy(needsBeano = !it.needsBeano) else it }
        persistMeals(hhId, next)
    }

    fun updateMealPhoto(mealId: String, photoUrlOrUri: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.meals.map { if (it.id == mealId) it.copy(photoUrl = photoUrlOrUri) else it }
        persistMeals(hhId, next)
    }

    fun updateMealIngredientQty(mealId: String, index: Int, qty: Double?, unit: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.meals.map { meal ->
            if (meal.id != mealId) meal
            else meal.copy(ingredients = meal.ingredients.mapIndexed { i, ing ->
                if (i == index) ing.copy(qty = qty, unit = unit) else ing
            })
        }
        persistMeals(hhId, next)
    }

    fun bulkUpdateMealIngredients(mealId: String, updatedIngredients: List<Ingredient>) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.meals.map { meal ->
            if (meal.id == mealId) meal.copy(ingredients = updatedIngredients) else meal
        }
        persistMeals(hhId, next)
        val mealName = _uiState.value.mealById(mealId)?.name ?: "meal"
        showBanner("Saved exact quantities for $mealName")
    }

    fun deleteCustomMeal(mealId: String) {
        val hhId = activeHouseholdId ?: return
        val nextMeals = _uiState.value.meals.filterNot { it.id == mealId }
        val nextPlan = _uiState.value.planDays.filterNot { it.mealId == mealId }
        persistMeals(hhId, nextMeals)
        persistPlan(hhId, nextPlan)
    }

    /**
     * Merges missing meals from the original spreadsheet's "Meals" and weekly history tabs,
     * and fills exact BLT / Cottage Cheese Pancake amounts from "Sheet: Recipes" if still blank,
     * without touching any existing edits, custom meals, photos, or user-entered quantities.
     */
    private fun autoMergeAllRecipesIfNeeded(hhId: String, current: List<Meal>) {
        var exactUpdated = 0
        val patchedExisting = current.map { meal ->
            val patch = SpreadsheetMeals.EXACT_RECIPE_UPDATES[meal.id]
            if (patch != null && meal.ingredients.all { it.qty == null || it.qty <= 0.0 }) {
                exactUpdated++
                meal.copy(defaultServings = patch.first, ingredients = patch.second)
            } else {
                meal
            }
        }
        val existingIds = patchedExisting.map { it.id }.toSet()
        val existingNames = patchedExisting.map { SeedData.normalizeKey(it.name) }.toSet()
        val additions = SpreadsheetMeals.ALL.filter { m ->
            m.id !in existingIds && SeedData.normalizeKey(m.name) !in existingNames
        }
        if (additions.isNotEmpty() || exactUpdated > 0) {
            persistMeals(hhId, patchedExisting + additions)
            val summary = buildString {
                if (additions.isNotEmpty()) append("Added ${additions.size} recipes from your spreadsheet")
                if (additions.isNotEmpty() && exactUpdated > 0) append(" & ")
                if (exactUpdated > 0) append("filled exact amounts for $exactUpdated recipe(s)")
                append(".")
            }
            showBanner(summary)
        }
    }

    fun importSpreadsheetMeals() {
        val hhId = activeHouseholdId ?: return
        val current = _uiState.value.meals
        autoMergeAllRecipesIfNeeded(hhId, current)
    }

    // --- Shopping List ---

    fun toggleShoppingItemBought(item: ShoppingItem, qtyBought: Double = item.qty) {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val k = SeedData.normalizeKey(item.name)

        if (!item.checked) {
            // Add to cart -> mark checked in extras & add bought qty to Pantry inventory
            val updatedExtras = state.shoppingExtras.toMutableList()
            val exIdx = updatedExtras.indexOfFirst { it.id == item.id || SeedData.normalizeKey(it.name) == k }
            val checkedRecord = item.copy(
                id = if (item.isExtra) item.id else "chk_$k",
                checked = true,
                isExtra = true,
                boughtQty = qtyBought
            )
            if (exIdx >= 0) updatedExtras[exIdx] = checkedRecord else updatedExtras.add(checkedRecord)
            persistShoppingExtras(hhId, updatedExtras)

            // Add into pantry inventory
            val invList = state.inventory.toMutableList()
            val invIdx = invList.indexOfFirst { SeedData.normalizeKey(it.name) == k }
            if (invIdx >= 0) {
                val cur = invList[invIdx]
                invList[invIdx] = if (cur.stapleFlag) cur.copy(haveStaple = true) else cur.copy(qty = cur.qty + qtyBought)
            } else {
                invList.add(
                    InventoryItem(
                        id = "inv_${UUID.randomUUID().toString().take(8)}",
                        name = item.name,
                        qty = qtyBought,
                        unit = item.unit,
                        stapleFlag = SeedData.isLikelyStaple(item.name),
                        haveStaple = true
                    )
                )
            }
            persistInventory(hhId, invList)
            showBanner("Added ${MealPlannerUiState.formatQty(qtyBought)} ${item.name} to Pantry")
        } else {
            // Uncheck -> remove checked marker
            val updatedExtras = state.shoppingExtras.filterNot { it.id == item.id }
            persistShoppingExtras(hhId, updatedExtras)
        }
    }

    fun addExtraShoppingItem(name: String, store: String, qty: Double = 1.0, unit: String = "") {
        val hhId = activeHouseholdId ?: return
        val clean = name.trim()
        if (clean.isBlank()) return
        val item = ShoppingItem(
            id = "ex_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            qty = qty,
            unit = unit,
            store = store,
            section = SeedData.classifyAisle(clean),
            checked = false,
            isExtra = true,
            sourceNote = "Added"
        )
        persistShoppingExtras(hhId, _uiState.value.shoppingExtras + item)
    }

    fun importFromKeepPaste(rawText: String, store: String = "Superstore") {
        val hhId = activeHouseholdId ?: return
        val parsed = SeedData.parseKeepText(rawText)
        if (parsed.isEmpty()) {
            showBanner("No unchecked items found in pasted text.")
            return
        }
        val existingKeys = _uiState.value.shoppingExtras.map { SeedData.normalizeKey(it.name) }.toSet()
        val additions = parsed.filter { SeedData.normalizeKey(it) !in existingKeys }.map { itemName ->
            ShoppingItem(
                id = "kp_${UUID.randomUUID().toString().take(8)}",
                name = itemName,
                qty = 1.0,
                store = store,
                section = SeedData.classifyAisle(itemName),
                checked = false,
                isExtra = true,
                sourceNote = "Keep paste"
            )
        }
        persistShoppingExtras(hhId, _uiState.value.shoppingExtras + additions)
        showBanner("Imported ${additions.size} item(s) from Google Keep paste.")
    }

    fun moveItemToStore(item: ShoppingItem, newStore: String) {
        val hhId = activeHouseholdId ?: return
        val list = _uiState.value.shoppingExtras.toMutableList()
        val idx = list.indexOfFirst { it.id == item.id || SeedData.normalizeKey(it.name) == SeedData.normalizeKey(item.name) }
        if (idx >= 0) {
            list[idx] = list[idx].copy(store = newStore)
        } else {
            list.add(item.copy(id = "mv_${UUID.randomUUID().toString().take(8)}", store = newStore, isExtra = true))
        }
        persistShoppingExtras(hhId, list)
    }

    fun clearCheckedShoppingItems() {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.shoppingExtras.filterNot { it.checked }
        persistShoppingExtras(hhId, next)
    }

    // --- Pantry / Inventory ---

    fun adjustInventoryQty(itemId: String, delta: Double) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.inventory.mapNotNull { item ->
            if (item.id != itemId) item
            else {
                val q = (item.qty + delta).coerceAtLeast(0.0)
                if (q <= 0.0 && !item.stapleFlag) null else item.copy(qty = q)
            }
        }
        persistInventory(hhId, next)
    }

    fun toggleStapleHave(itemId: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.inventory.map { item ->
            if (item.id == itemId) item.copy(haveStaple = !item.haveStaple) else item
        }
        persistInventory(hhId, next)
    }

    fun addOrUpdateInventoryItem(
        name: String,
        qty: Double,
        unit: String,
        isStaple: Boolean,
        expiryDate: String
    ) {
        val hhId = activeHouseholdId ?: return
        val clean = name.trim()
        if (clean.isBlank()) return
        val k = SeedData.normalizeKey(clean)
        val list = _uiState.value.inventory.toMutableList()
        val idx = list.indexOfFirst { SeedData.normalizeKey(it.name) == k }
        val updated = InventoryItem(
            id = if (idx >= 0) list[idx].id else "inv_${UUID.randomUUID().toString().take(8)}",
            name = clean,
            qty = if (isStaple) 0.0 else qty.coerceAtLeast(0.0),
            unit = unit.trim(),
            stapleFlag = isStaple,
            haveStaple = true,
            expiryDate = expiryDate.trim()
        )
        if (idx >= 0) list[idx] = updated else list.add(updated)
        persistInventory(hhId, list)
    }

    fun markStapleOutAndAddToList(item: InventoryItem) {
        val hhId = activeHouseholdId ?: return
        val nextInv = _uiState.value.inventory.map {
            if (it.id == item.id) it.copy(haveStaple = false) else it
        }
        persistInventory(hhId, nextInv)
        addExtraShoppingItem(item.name, "Superstore", qty = 1.0)
        showBanner("Added ${item.name} to Superstore list.")
    }

    fun setInventoryExpiryDate(itemId: String, expiryIso: String) {
        val hhId = activeHouseholdId ?: return
        val nextInv = _uiState.value.inventory.map {
            if (it.id == itemId) it.copy(expiryDate = expiryIso.trim()) else it
        }
        persistInventory(hhId, nextInv)
        showBanner("Saved expiry date.")
    }

    // --- Open Action Items (synced setup & household todos) ---

    fun addCustomTodo(title: String, note: String = "") {
        val hhId = activeHouseholdId ?: return
        val clean = title.trim()
        if (clean.isBlank()) return
        val item = ActionTodoItem(
            id = "td_${UUID.randomUUID().toString().take(8)}",
            title = clean,
            note = note.trim(),
            done = false
        )
        persistTodos(hhId, listOf(item) + _uiState.value.todos)
    }

    fun toggleTodoDone(todoId: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.todos.map {
            if (it.id == todoId) it.copy(done = !it.done) else it
        }
        persistTodos(hhId, next)
    }

    fun deleteTodo(todoId: String) {
        val hhId = activeHouseholdId ?: return
        persistTodos(hhId, _uiState.value.todos.filterNot { it.id == todoId })
    }

    private fun persistTodos(hhId: String, todos: List<ActionTodoItem>) {
        _uiState.value = _uiState.value.copy(todos = todos)
        viewModelScope.launch {
            householdRepo.saveTodos(hhId, todos)
                .onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    // --- Price Matching ---

    fun addPriceMatchDeal(itemName: String, brandAndSize: String, store: String, priceText: String, note: String = "") {
        val hhId = activeHouseholdId ?: return
        if (itemName.isBlank() || priceText.isBlank()) return
        val deal = PriceMatchDeal(
            id = UUID.randomUUID().toString(),
            itemName = itemName.trim(),
            brandAndSize = brandAndSize.trim(),
            competitorStore = store.trim(),
            priceText = priceText.trim(),
            validNote = note.trim(),
            shownAtCheckout = false
        )
        persistDeals(hhId, _uiState.value.priceMatchDeals + deal)
    }

    fun parseFlyerTextWithAi(flyerText: String) {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val shoppingNames = state.buildShoppingList().filter { !it.checked }.map { it.name }.distinct()
        val stores = state.household?.priceMatchStores ?: SeedData.DEFAULT_PRICE_MATCH_STORES
        if (shoppingNames.isEmpty()) {
            _uiState.value = _uiState.value.copy(aiState = AiTaskState.Error("Add meals or items to your shopping list first."))
            return
        }
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(aiState = AiTaskState.Loading("Matching flyer deals against your list…"))
            try {
                val matched = aiRepo.parseFlyerDeals(flyerText, shoppingNames, stores)
                if (matched.isNotEmpty()) {
                    persistDeals(hhId, state.priceMatchDeals + matched)
                    _uiState.value = _uiState.value.copy(aiState = AiTaskState.Success("Found ${matched.size} matching deal(s)!"))
                } else {
                    _uiState.value = _uiState.value.copy(aiState = AiTaskState.Error("No matching deals found for your list items."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(aiState = AiTaskState.Error(e.localizedMessage ?: "Couldn't read flyer text."))
            }
        }
    }

    fun toggleDealShown(dealId: String) {
        val hhId = activeHouseholdId ?: return
        val next = _uiState.value.priceMatchDeals.map {
            if (it.id == dealId) it.copy(shownAtCheckout = !it.shownAtCheckout) else it
        }
        persistDeals(hhId, next)
    }

    fun deleteDeal(dealId: String) {
        val hhId = activeHouseholdId ?: return
        persistDeals(hhId, _uiState.value.priceMatchDeals.filterNot { it.id == dealId })
    }

    fun savePriceMatchStores(stores: List<String>) {
        val hhId = activeHouseholdId ?: return
        viewModelScope.launch {
            householdRepo.updatePriceMatchStores(hhId, stores)
        }
    }

    fun savePostalCodeAndMatch(rawPostalCode: String) {
        val hhId = activeHouseholdId ?: return
        val normalized = flyerRepo.normalizePostalCode(rawPostalCode)
        if (!flyerRepo.isValidCanadianPostalCode(normalized)) {
            _uiState.value = _uiState.value.copy(
                aiState = AiTaskState.Error("Enter a valid Canadian postal code (e.g. M5V 2T6).")
            )
            return
        }
        viewModelScope.launch {
            householdRepo.updatePostalCode(hhId, normalized)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        household = _uiState.value.household?.copy(postalCode = normalized)
                    )
                    autoMatchWeeklyFlyers(force = true)
                }
                .onFailure { err ->
                    _uiState.value = _uiState.value.copy(
                        aiState = AiTaskState.Error(err.localizedMessage ?: "Couldn't save postal code.")
                    )
                }
        }
    }

    fun autoMatchWeeklyFlyers(force: Boolean = false) {
        val hhId = activeHouseholdId ?: return
        val state = _uiState.value
        val postal = state.household?.postalCode.orEmpty()
        if (!flyerRepo.isValidCanadianPostalCode(postal)) {
            if (force) {
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Error("Save your Canadian postal code first so flyers can load automatically.")
                )
            }
            return
        }
        val shoppingNames = state.buildShoppingList().filter { !it.checked }.map { it.name }.distinct()
        if (shoppingNames.isEmpty()) {
            if (force) {
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Error("Pick meals or add items to your shopping list first.")
                )
            }
            return
        }
        val stores = state.household?.priceMatchStores?.ifEmpty {
            SeedData.DEFAULT_PRICE_MATCH_STORES
        } ?: SeedData.DEFAULT_PRICE_MATCH_STORES

        val signature = "${postal}|${stores.sorted().joinToString(",")}|${shoppingNames.sorted().joinToString(",")}"
        if (!force && (signature == lastAutoMatchSignature || state.aiState is AiTaskState.Loading)) {
            return
        }

        lastAutoMatchSignature = signature
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                aiState = AiTaskState.Loading("Searching local flyers for ${shoppingNames.size.coerceAtMost(25)} items near $postal…")
            )
            try {
                val batch = flyerRepo.searchFlyersForList(postal, shoppingNames, stores)
                if (batch.errorSummary != null) {
                    _uiState.value = _uiState.value.copy(aiState = AiTaskState.Error(batch.errorSummary))
                    return@launch
                }
                if (batch.candidates.isEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        aiState = AiTaskState.Success(
                            "Checked ${batch.itemsSearched} list items at your accepted stores — no flyer sales found this week."
                        )
                    )
                    return@launch
                }
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Loading("Verifying ${batch.candidates.size} flyer matches with Gemini…")
                )
                val verified = aiRepo.matchFlyerCandidates(batch.candidates, shoppingNames, stores)
                // Deduplicate against existing saved deals while filling in all newly found deals
                val existing = state.priceMatchDeals
                val seen = existing.map {
                    "${SeedData.normalizeKey(it.itemName)}|${it.competitorStore.lowercase()}|${it.priceText}"
                }.toMutableSet()
                val merged = existing.toMutableList()
                var addedCount = 0
                verified.forEach { d ->
                    val k = "${SeedData.normalizeKey(d.itemName)}|${d.competitorStore.lowercase()}|${d.priceText}"
                    if (seen.add(k)) {
                        merged.add(d)
                        addedCount++
                    }
                }
                if (addedCount > 0) {
                    persistDeals(hhId, merged)
                    _uiState.value = _uiState.value.copy(
                        aiState = AiTaskState.Success("Auto-found $addedCount new deal(s) across your accepted stores!")
                    )
                } else {
                    _uiState.value = _uiState.value.copy(
                        aiState = AiTaskState.Success("Checked ${batch.itemsSearched} items — your deals are already up to date.")
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("MealPlannerVM", "Auto flyer matching failed", e)
                _uiState.value = _uiState.value.copy(
                    aiState = AiTaskState.Error(e.localizedMessage ?: "Couldn't auto-match flyers right now.")
                )
            }
        }
    }

    // --- Household Join & Calendar ---

    fun joinHousehold(code: String) {
        viewModelScope.launch {
            householdRepo.joinHouseholdByCode(code)
                .onSuccess { newHhId ->
                    activeHouseholdId = newHhId
                    didCheckRollover = false
                    showBanner("Joined household! Live sync active.")
                    startListeners(newHhId)
                }
                .onFailure { err ->
                    showBanner(err.localizedMessage ?: "Could not join household.")
                }
        }
    }

    fun loadCalendarEvents(context: Context) {
        val events = CalendarReader.readUpcomingWeekEvents(context)
        _uiState.value = _uiState.value.copy(
            calendarHints = events,
            hasCheckedCalendar = true
        )
        if (events.isEmpty()) {
            showBanner("No upcoming events found in the next 7 days.")
        } else {
            showBanner("Found ${events.size} upcoming calendar event(s) this week.")
        }
    }

    // --- Persistence helpers ---
    private fun persistPlan(hhId: String, days: List<PlanDay>) {
        _uiState.value = _uiState.value.copy(planDays = days)
        viewModelScope.launch {
            householdRepo.savePlan(
                hhId, days, _uiState.value.weekStart, _uiState.value.energy, _uiState.value.lastEnergyPromptWeek
            ).onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    private fun persistMeals(hhId: String, meals: List<Meal>) {
        _uiState.value = _uiState.value.copy(meals = meals)
        viewModelScope.launch {
            householdRepo.saveMeals(hhId, meals)
                .onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    private fun persistInventory(hhId: String, items: List<InventoryItem>) {
        _uiState.value = _uiState.value.copy(inventory = items)
        viewModelScope.launch {
            householdRepo.saveInventory(hhId, items)
                .onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    private fun persistShoppingExtras(hhId: String, items: List<ShoppingItem>) {
        _uiState.value = _uiState.value.copy(shoppingExtras = items)
        viewModelScope.launch {
            householdRepo.saveShoppingExtras(hhId, items)
                .onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    private fun persistDeals(hhId: String, deals: List<PriceMatchDeal>) {
        _uiState.value = _uiState.value.copy(priceMatchDeals = deals)
        viewModelScope.launch {
            householdRepo.savePriceMatchDeals(hhId, deals)
                .onFailure { showBanner("Sync error: ${it.localizedMessage}") }
        }
    }

    private fun neighborsOf(day: DayKey): List<DayKey> {
        val idx = DayKey.entries.indexOf(day)
        return listOfNotNull(
            DayKey.entries.getOrNull(idx - 1),
            DayKey.entries.getOrNull(idx + 1)
        )
    }
}
