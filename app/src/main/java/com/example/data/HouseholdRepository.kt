package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.ActionTodoItem
import com.example.model.DayKey
import com.example.model.HouseholdInfo
import com.example.model.Ingredient
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.model.OutStatus
import com.example.model.PlanDay
import com.example.model.PlanDaySummary
import com.example.model.PriceMatchDeal
import com.example.model.ShoppingItem
import com.example.model.WeekHistory
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

data class PlanDocSnapshot(
    val days: List<PlanDay> = emptyList(),
    val weekStart: String = SeedData.currentMondayIso(),
    val energy: Int = 5,
    val lastEnergyPromptWeek: String = ""
)

class HouseholdRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to sync.")
    }

    /** Ensures the signed-in user has a profile and a live household document with seed data. */
    suspend fun ensureHousehold(): Result<HouseholdInfo> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val userRef = db.collection("users").document(uid)
        return try {
            val userSnap = userRef.get().await()
            val existingHhId = userSnap.getString("householdId")
            if (!existingHhId.isNullOrBlank()) {
                val hhSnap = db.collection("households").document(existingHhId).get().await()
                if (hhSnap.exists()) {
                    return Result.success(parseHousehold(hhSnap))
                }
            }

            // Create brand new household with seed meals & default chicken salad on Sunday
            val hhId = "hh_${UUID.randomUUID().toString().replace("-", "").take(16)}"
            val inviteCode = SeedData.generateInviteCode()
            val weekStart = SeedData.currentMondayIso()
            val hhRef = db.collection("households").document(hhId)
            val inviteRef = db.collection("invites").document(inviteCode)

            val hhPayload = mapOf(
                "ownerId" to uid,
                "name" to "Our Kitchen",
                "inviteCode" to inviteCode,
                "memberUids" to listOf(uid),
                "energy" to 6,
                "weekStart" to weekStart,
                "stores" to SeedData.DEFAULT_STORES,
                "priceMatchStores" to SeedData.DEFAULT_PRICE_MATCH_STORES,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            hhRef.set(hhPayload).await()

            inviteRef.set(
                mapOf(
                    "ownerId" to uid,
                    "householdId" to hhId,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val currentUser = auth.currentUser
            val profilePayload = mapOf(
                "userId" to uid,
                "displayName" to (currentUser?.displayName ?: ""),
                "email" to (currentUser?.email ?: ""),
                "householdId" to hhId,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            userRef.set(profilePayload).await()

            // Seed initial docs cleanly with all recipes from handoff doc
            saveMeals(hhId, SeedData.SEED_MEALS + SpreadsheetMeals.ALL)
            saveInventory(hhId, SeedData.SEED_STAPLES)
            savePlan(
                hhId,
                listOf(
                    PlanDay(
                        day = DayKey.SUN.name,
                        mealId = "s1",
                        servings = 4,
                        cooked = false,
                        whoIsOut = OutStatus.HOME.name,
                        reasonNote = "Sunday default"
                    )
                ),
                weekStart = weekStart,
                energy = 6,
                lastEnergyPromptWeek = ""
            )
            saveShoppingExtras(hhId, emptyList())
            savePriceMatchDeals(hhId, emptyList())
            saveHistory(hhId, emptyList())
            saveTodos(hhId, emptyList())

            Result.success(
                HouseholdInfo(
                    id = hhId,
                    ownerId = uid,
                    name = "Our Kitchen",
                    inviteCode = inviteCode,
                    memberUids = listOf(uid),
                    energy = 6,
                    weekStart = weekStart,
                    stores = SeedData.DEFAULT_STORES,
                    priceMatchStores = SeedData.DEFAULT_PRICE_MATCH_STORES
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun joinHouseholdByCode(rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        if (code.length !in 4..16 || !code.matches(Regex("^[A-Z0-9_\\-]+$"))) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character invite code."))
        }
        return try {
            val uid = requireUserId()
            val inviteSnap = db.collection("invites").document(code).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("Invite code not found. Check spelling and try again."))
            }
            val targetHhId = inviteSnap.getString("householdId")
                ?: return Result.failure(IllegalStateException("Invite record is missing household ID."))

            val hhRef = db.collection("households").document(targetHhId)
            hhRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "lastJoinCode" to code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("users").document(uid).update(
                mapOf(
                    "householdId" to targetHhId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(targetHhId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "invites/$code")
            Result.failure(e)
        }
    }

    fun observeHousehold(householdId: String): Flow<HouseholdInfo> = flow {
        val uid = requireUserId()
        val path = "households/$householdId"
        emitAll(
            db.collection("households").document(householdId)
                .snapshots()
                .map { snap -> parseHousehold(snap) }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observeMeals(householdId: String): Flow<List<Meal>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/meals"
        emitAll(
            dataDoc(householdId, "meals").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: return@map SeedData.SEED_MEALS
                    val parsed = raw.mapNotNull { parseMeal(it as? Map<*, *>) }
                    if (parsed.isEmpty()) SeedData.SEED_MEALS else parsed
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observePlan(householdId: String): Flow<PlanDocSnapshot> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/plan"
        emitAll(
            dataDoc(householdId, "plan").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    PlanDocSnapshot(
                        days = raw.mapNotNull { parsePlanDay(it as? Map<*, *>) },
                        weekStart = snap.getString("weekStart") ?: SeedData.currentMondayIso(),
                        energy = (snap.get("energy") as? Number)?.toInt() ?: 5,
                        lastEnergyPromptWeek = snap.getString("lastEnergyPromptWeek") ?: ""
                    )
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observeInventory(householdId: String): Flow<List<InventoryItem>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/inventory"
        emitAll(
            dataDoc(householdId, "inventory").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    raw.mapNotNull { parseInventoryItem(it as? Map<*, *>) }
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observeShoppingExtras(householdId: String): Flow<List<ShoppingItem>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/shopping"
        emitAll(
            dataDoc(householdId, "shopping").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    raw.mapNotNull { parseShoppingItem(it as? Map<*, *>) }
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observePriceMatchDeals(householdId: String): Flow<List<PriceMatchDeal>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/priceMatch"
        emitAll(
            dataDoc(householdId, "priceMatch").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    raw.mapNotNull { parseDeal(it as? Map<*, *>) }
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    fun observeHistory(householdId: String): Flow<List<WeekHistory>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/history"
        emitAll(
            dataDoc(householdId, "history").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    raw.mapNotNull { parseHistory(it as? Map<*, *>) }
                        .sortedByDescending { it.weekStart }
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    suspend fun saveMeals(householdId: String, meals: List<Meal>): Result<Unit> =
        writeDataDoc(householdId, "meals", meals.take(250).map { mealToMap(it) })

    suspend fun savePlan(
        householdId: String,
        days: List<PlanDay>,
        weekStart: String,
        energy: Int,
        lastEnergyPromptWeek: String
    ): Result<Unit> = writeDataDoc(
        householdId = householdId,
        docId = "plan",
        items = days.take(7).map { planDayToMap(it) },
        extra = mapOf(
            "weekStart" to weekStart,
            "energy" to energy.coerceIn(0, 10),
            "lastEnergyPromptWeek" to lastEnergyPromptWeek
        )
    )

    suspend fun saveInventory(householdId: String, items: List<InventoryItem>): Result<Unit> =
        writeDataDoc(householdId, "inventory", items.take(250).map { inventoryToMap(it) })

    suspend fun saveShoppingExtras(householdId: String, items: List<ShoppingItem>): Result<Unit> =
        writeDataDoc(householdId, "shopping", items.take(250).map { shoppingToMap(it) })

    suspend fun savePriceMatchDeals(householdId: String, deals: List<PriceMatchDeal>): Result<Unit> =
        writeDataDoc(householdId, "priceMatch", deals.take(250).map { dealToMap(it) })

    fun observeTodos(householdId: String): Flow<List<ActionTodoItem>> = flow {
        val uid = requireUserId()
        val path = "households/$householdId/data/todos"
        emitAll(
            dataDoc(householdId, "todos").snapshots()
                .map { snap ->
                    val raw = snap.get("items") as? List<*> ?: emptyList<Any>()
                    raw.mapNotNull { parseTodo(it as? Map<*, *>) }
                }
                .catch { error -> logFlowError(error, uid, path); throw error }
        )
    }

    suspend fun saveHistory(householdId: String, weeks: List<WeekHistory>): Result<Unit> =
        writeDataDoc(householdId, "history", weeks.take(100).map { historyToMap(it) })

    suspend fun saveTodos(householdId: String, todos: List<ActionTodoItem>): Result<Unit> =
        writeDataDoc(householdId, "todos", todos.take(250).map { todoToMap(it) })

    suspend fun updatePriceMatchStores(householdId: String, stores: List<String>): Result<Unit> {
        val path = "households/$householdId"
        return try {
            requireUserId()
            db.collection("households").document(householdId).update(
                mapOf(
                    "priceMatchStores" to stores.filter { it.isNotBlank() }.take(30),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePostalCode(householdId: String, postalCode: String): Result<Unit> {
        val path = "households/$householdId"
        return try {
            requireUserId()
            val normalized = postalCode.trim().uppercase().replace(" ", "").take(10)
            db.collection("households").document(householdId).update(
                mapOf(
                    "postalCode" to normalized,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun dataDoc(householdId: String, docId: String) =
        db.collection("households").document(householdId).collection("data").document(docId)

    private suspend fun writeDataDoc(
        householdId: String,
        docId: String,
        items: List<Map<String, Any?>>,
        extra: Map<String, Any?> = emptyMap()
    ): Result<Unit> {
        val path = "households/$householdId/data/$docId"
        return try {
            val uid = requireUserId()
            val payload = buildMap<String, Any> {
                put("updatedBy", uid)
                put("updatedAt", FieldValue.serverTimestamp())
                put("items", items.map { it.filterValues { v -> v != null } })
                extra.forEach { (k, v) -> if (v != null) put(k, v) }
            }
            dataDoc(householdId, docId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logFlowError(error: Throwable, uid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
        }
    }

    private fun parseHousehold(snap: DocumentSnapshot): HouseholdInfo {
        val members = (snap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val stores = (snap.get("stores") as? List<*>)?.mapNotNull { it as? String } ?: SeedData.DEFAULT_STORES
        val pmStores = (snap.get("priceMatchStores") as? List<*>)?.mapNotNull { it as? String }
            ?: SeedData.DEFAULT_PRICE_MATCH_STORES
        return HouseholdInfo(
            id = snap.id,
            ownerId = snap.getString("ownerId") ?: "",
            name = snap.getString("name") ?: "Our Kitchen",
            inviteCode = snap.getString("inviteCode") ?: "",
            memberUids = members,
            energy = (snap.get("energy") as? Number)?.toInt() ?: 5,
            weekStart = snap.getString("weekStart") ?: SeedData.currentMondayIso(),
            stores = stores,
            priceMatchStores = pmStores,
            postalCode = snap.getString("postalCode") ?: ""
        )
    }

    private fun mealToMap(m: Meal): Map<String, Any?> = mapOf(
        "id" to m.id,
        "name" to m.name.take(120),
        "photoUrl" to m.photoUrl.take(500),
        "drawableKey" to m.drawableKey,
        "needsBeano" to m.needsBeano,
        "defaultServings" to m.defaultServings.coerceIn(1, 12),
        "effort" to m.effort,
        "protein" to m.protein,
        "carb" to m.carb,
        "sourceUrl" to m.sourceUrl.take(500),
        "lowFodmapWarning" to m.lowFodmapWarning.take(240),
        "isCustom" to m.isCustom,
        "ingredients" to m.ingredients.take(60).map { ing ->
            mapOf(
                "name" to ing.name.take(80),
                "qty" to ing.qty,
                "unit" to ing.unit.take(24),
                "isStaple" to ing.isStaple
            ).filterValues { it != null }
        }
    )

    private fun parseMeal(raw: Map<*, *>?): Meal? {
        if (raw == null) return null
        val id = raw["id"] as? String ?: return null
        val name = raw["name"] as? String ?: return null
        val ings = (raw["ingredients"] as? List<*>)?.mapNotNull { entry ->
            val map = entry as? Map<*, *> ?: return@mapNotNull null
            val ingName = map["name"] as? String ?: return@mapNotNull null
            Ingredient(
                name = ingName,
                qty = (map["qty"] as? Number)?.toDouble(),
                unit = map["unit"] as? String ?: "",
                isStaple = map["isStaple"] as? Boolean ?: false
            )
        } ?: emptyList()
        return Meal(
            id = id,
            name = name,
            photoUrl = raw["photoUrl"] as? String ?: "",
            drawableKey = raw["drawableKey"] as? String ?: "",
            needsBeano = raw["needsBeano"] as? Boolean ?: false,
            defaultServings = (raw["defaultServings"] as? Number)?.toInt() ?: 4,
            effort = raw["effort"] as? String ?: "NORMAL",
            protein = raw["protein"] as? String ?: "OTHER",
            carb = raw["carb"] as? String ?: "",
            sourceUrl = raw["sourceUrl"] as? String ?: "",
            lowFodmapWarning = raw["lowFodmapWarning"] as? String ?: "",
            isCustom = raw["isCustom"] as? Boolean ?: false,
            ingredients = ings
        )
    }

    private fun planDayToMap(p: PlanDay): Map<String, Any?> = mapOf(
        "day" to p.day,
        "mealId" to p.mealId,
        "servings" to p.servings.coerceIn(0, 12),
        "cooked" to p.cooked,
        "whoIsOut" to p.whoIsOut,
        "reasonNote" to p.reasonNote.take(160)
    )

    private fun parsePlanDay(raw: Map<*, *>?): PlanDay? {
        if (raw == null) return null
        val day = raw["day"] as? String ?: return null
        return PlanDay(
            day = day,
            mealId = raw["mealId"] as? String ?: "",
            servings = (raw["servings"] as? Number)?.toInt() ?: 4,
            cooked = raw["cooked"] as? Boolean ?: false,
            whoIsOut = raw["whoIsOut"] as? String ?: OutStatus.HOME.name,
            reasonNote = raw["reasonNote"] as? String ?: ""
        )
    }

    private fun inventoryToMap(item: InventoryItem): Map<String, Any?> = mapOf(
        "id" to item.id,
        "name" to item.name.take(80),
        "qty" to item.qty,
        "unit" to item.unit.take(24),
        "stapleFlag" to item.stapleFlag,
        "haveStaple" to item.haveStaple,
        "expiryDate" to item.expiryDate.take(20)
    )

    private fun parseInventoryItem(raw: Map<*, *>?): InventoryItem? {
        if (raw == null) return null
        val name = raw["name"] as? String ?: return null
        return InventoryItem(
            id = raw["id"] as? String ?: UUID.randomUUID().toString(),
            name = name,
            qty = (raw["qty"] as? Number)?.toDouble() ?: 0.0,
            unit = raw["unit"] as? String ?: "",
            stapleFlag = raw["stapleFlag"] as? Boolean ?: false,
            haveStaple = raw["haveStaple"] as? Boolean ?: true,
            expiryDate = raw["expiryDate"] as? String ?: ""
        )
    }

    private fun shoppingToMap(item: ShoppingItem): Map<String, Any?> = mapOf(
        "id" to item.id,
        "name" to item.name.take(80),
        "qty" to item.qty,
        "unit" to item.unit.take(24),
        "store" to item.store.take(40),
        "section" to item.section.take(30),
        "checked" to item.checked,
        "isExtra" to item.isExtra,
        "boughtQty" to item.boughtQty,
        "sourceNote" to item.sourceNote.take(80)
    )

    private fun parseShoppingItem(raw: Map<*, *>?): ShoppingItem? {
        if (raw == null) return null
        val name = raw["name"] as? String ?: return null
        return ShoppingItem(
            id = raw["id"] as? String ?: UUID.randomUUID().toString(),
            name = name,
            qty = (raw["qty"] as? Number)?.toDouble() ?: 1.0,
            unit = raw["unit"] as? String ?: "",
            store = raw["store"] as? String ?: "Superstore",
            section = raw["section"] as? String ?: "Non-perishable",
            checked = raw["checked"] as? Boolean ?: false,
            isExtra = raw["isExtra"] as? Boolean ?: true,
            boughtQty = (raw["boughtQty"] as? Number)?.toDouble(),
            sourceNote = raw["sourceNote"] as? String ?: ""
        )
    }

    private fun dealToMap(deal: PriceMatchDeal): Map<String, Any?> = mapOf(
        "id" to deal.id,
        "itemName" to deal.itemName.take(80),
        "brandAndSize" to deal.brandAndSize.take(80),
        "competitorStore" to deal.competitorStore.take(40),
        "priceText" to deal.priceText.take(30),
        "validNote" to deal.validNote.take(60),
        "shownAtCheckout" to deal.shownAtCheckout
    )

    private fun parseDeal(raw: Map<*, *>?): PriceMatchDeal? {
        if (raw == null) return null
        val itemName = raw["itemName"] as? String ?: return null
        return PriceMatchDeal(
            id = raw["id"] as? String ?: UUID.randomUUID().toString(),
            itemName = itemName,
            brandAndSize = raw["brandAndSize"] as? String ?: "",
            competitorStore = raw["competitorStore"] as? String ?: "",
            priceText = raw["priceText"] as? String ?: "",
            validNote = raw["validNote"] as? String ?: "",
            shownAtCheckout = raw["shownAtCheckout"] as? Boolean ?: false
        )
    }

    private fun historyToMap(w: WeekHistory): Map<String, Any?> = mapOf(
        "weekStart" to w.weekStart,
        "title" to w.title.take(60),
        "energy" to w.energy.coerceIn(0, 10),
        "days" to w.days.map { d ->
            mapOf(
                "day" to d.day,
                "mealId" to d.mealId,
                "mealName" to d.mealName.take(120),
                "servings" to d.servings,
                "cooked" to d.cooked,
                "whoIsOut" to d.whoIsOut
            )
        }
    )

    private fun parseHistory(raw: Map<*, *>?): WeekHistory? {
        if (raw == null) return null
        val start = raw["weekStart"] as? String ?: return null
        val days = (raw["days"] as? List<*>)?.mapNotNull { entry ->
            val m = entry as? Map<*, *> ?: return@mapNotNull null
            PlanDaySummary(
                day = m["day"] as? String ?: "",
                mealId = m["mealId"] as? String ?: "",
                mealName = m["mealName"] as? String ?: "",
                servings = (m["servings"] as? Number)?.toInt() ?: 4,
                cooked = m["cooked"] as? Boolean ?: false,
                whoIsOut = m["whoIsOut"] as? String ?: OutStatus.HOME.name
            )
        } ?: emptyList()
        return WeekHistory(
            weekStart = start,
            title = raw["title"] as? String ?: SeedData.formatWeekTitle(start),
            energy = (raw["energy"] as? Number)?.toInt() ?: 5,
            days = days
        )
    }

    private fun todoToMap(t: ActionTodoItem): Map<String, Any?> = mapOf(
        "id" to t.id,
        "title" to t.title.take(140),
        "note" to t.note.take(240),
        "done" to t.done
    )

    private fun parseTodo(raw: Map<*, *>?): ActionTodoItem? {
        if (raw == null) return null
        val title = raw["title"] as? String ?: return null
        return ActionTodoItem(
            id = raw["id"] as? String ?: UUID.randomUUID().toString(),
            title = title,
            note = raw["note"] as? String ?: "",
            done = raw["done"] as? Boolean ?: false
        )
    }
}
