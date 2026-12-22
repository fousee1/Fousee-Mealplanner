package com.example.model

import androidx.annotation.Keep

enum class DayKey(val shortLabel: String, val letter: String, val fullName: String, val calendarDow: Int) {
    MON("Mon", "M", "Monday", java.util.Calendar.MONDAY),
    TUE("Tue", "T", "Tuesday", java.util.Calendar.TUESDAY),
    WED("Wed", "W", "Wednesday", java.util.Calendar.WEDNESDAY),
    THU("Thu", "T", "Thursday", java.util.Calendar.THURSDAY),
    FRI("Fri", "F", "Friday", java.util.Calendar.FRIDAY),
    SAT("Sat", "S", "Saturday", java.util.Calendar.SATURDAY),
    SUN("Sun", "S", "Sunday", java.util.Calendar.SUNDAY);

    companion object {
        fun fromName(raw: String?): DayKey? = entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.shortLabel.equals(raw, ignoreCase = true) }
    }
}

enum class OutStatus(val label: String, val defaultServings: Int) {
    HOME("At home", 4),
    ME_OUT("Me out", 3),
    SPOUSE_OUT("Spouse out", 3),
    BOTH_OUT("Both out", 0);

    fun next(): OutStatus = when (this) {
        HOME -> ME_OUT
        ME_OUT -> SPOUSE_OUT
        SPOUSE_OUT -> BOTH_OUT
        BOTH_OUT -> HOME
    }

    companion object {
        fun fromName(raw: String?): OutStatus = entries.firstOrNull { it.name == raw } ?: HOME
    }
}

enum class ProteinType(val label: String) {
    CHICKEN("Chicken"),
    BEEF("Beef"),
    PORK("Pork"),
    FISH("Fish"),
    OTHER("Veg / Other");

    companion object {
        fun fromName(raw: String?): ProteinType = entries.firstOrNull { it.name == raw } ?: OTHER
    }
}

@Keep
data class Ingredient(
    val name: String = "",
    val qty: Double? = null,
    val unit: String = "",
    val isStaple: Boolean = false
)

@Keep
data class Meal(
    val id: String = "",
    val name: String = "",
    val photoUrl: String = "",
    val drawableKey: String = "",
    val needsBeano: Boolean = false,
    val defaultServings: Int = 4,
    val effort: String = "NORMAL", // EASY | NORMAL
    val protein: String = ProteinType.OTHER.name,
    val carb: String = "",
    val sourceUrl: String = "",
    val lowFodmapWarning: String = "",
    val isCustom: Boolean = false,
    val ingredients: List<Ingredient> = emptyList()
)

@Keep
data class PlanDay(
    val day: String = DayKey.MON.name,
    val mealId: String = "",
    val servings: Int = 4,
    val cooked: Boolean = false,
    val whoIsOut: String = OutStatus.HOME.name,
    val reasonNote: String = ""
)

@Keep
data class InventoryItem(
    val id: String = "",
    val name: String = "",
    val qty: Double = 0.0,
    val unit: String = "",
    val stapleFlag: Boolean = false,
    val haveStaple: Boolean = true,
    val expiryDate: String = "" // ISO yyyy-MM-dd or empty
)

@Keep
data class ShoppingItem(
    val id: String = "",
    val name: String = "",
    val qty: Double = 1.0,
    val unit: String = "",
    val store: String = "Superstore",
    val section: String = "Non-perishable",
    val checked: Boolean = false,
    val isExtra: Boolean = false,
    val boughtQty: Double? = null,
    val sourceNote: String = ""
)

@Keep
data class PriceMatchDeal(
    val id: String = "",
    val itemName: String = "",
    val brandAndSize: String = "",
    val competitorStore: String = "",
    val priceText: String = "",
    val validNote: String = "",
    val shownAtCheckout: Boolean = false
)

@Keep
data class WeekHistory(
    val weekStart: String = "",
    val title: String = "",
    val energy: Int = 5,
    val days: List<PlanDaySummary> = emptyList()
)

@Keep
data class PlanDaySummary(
    val day: String = "",
    val mealId: String = "",
    val mealName: String = "",
    val servings: Int = 4,
    val cooked: Boolean = false,
    val whoIsOut: String = OutStatus.HOME.name
)

@Keep
data class ActionTodoItem(
    val id: String = "",
    val title: String = "",
    val note: String = "",
    val done: Boolean = false
)

@Keep
data class HouseholdInfo(
    val id: String = "",
    val ownerId: String = "",
    val name: String = "Our Kitchen",
    val inviteCode: String = "",
    val memberUids: List<String> = emptyList(),
    val energy: Int = 5,
    val weekStart: String = "",
    val stores: List<String> = emptyList(),
    val priceMatchStores: List<String> = emptyList(),
    val postalCode: String = ""
)

data class CalendarEventHint(
    val day: DayKey,
    val title: String,
    val startTimeText: String,
    val isAllDay: Boolean
)

data class MealExtractionResult(
    val name: String,
    val servings: Int,
    val photoUrl: String,
    val needsBeano: Boolean,
    val effort: String,
    val ingredients: List<Ingredient>,
    val lowFodmapWarning: String
)

data class SuggestedDayMeal(
    val day: DayKey,
    val mealId: String,
    val reason: String
)

sealed interface AiTaskState {
    data object Idle : AiTaskState
    data class Loading(val label: String) : AiTaskState
    data class Success(val message: String) : AiTaskState
    data class Error(val message: String) : AiTaskState
}
