package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.example.model.DayKey
import com.example.model.Ingredient
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.model.MealExtractionResult
import com.example.model.OutStatus
import com.example.model.PlanDay
import com.example.model.PriceMatchDeal
import com.example.model.SuggestedDayMeal
import com.example.model.WeekHistory
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

private const val TAG = "GeminiAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class FetchedRecipePage(
    val textSnippet: String,
    val imageUrl: String
)

class GeminiAiRepository {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    // --- Structured JSON Schemas (Schema.obj per Kotlin SDK) ---
    private val recipeSchema = Schema.obj(
        properties = mapOf(
            "name" to Schema.string(description = "Recipe title"),
            "servings" to Schema.integer(description = "Servings stated in recipe, or 4 if omitted"),
            "needsBeano" to Schema.boolean(description = "True if recipe contains beans, chickpeas, lentils, or chili"),
            "effort" to Schema.enumeration(listOf("EASY", "NORMAL"), description = "EASY if under 30 min or one-pan/low effort"),
            "ingredients" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Clean ingredient name without quantity"),
                        "qty" to Schema.double(description = "Numeric amount ONLY if explicitly stated in source, else null", nullable = true),
                        "unit" to Schema.string(description = "Unit ONLY if explicitly stated (cup, tbsp, g, lb, each, etc), else empty string")
                    ),
                    optionalProperties = listOf("qty", "unit")
                )
            )
        ),
        optionalProperties = listOf("servings", "needsBeano", "effort")
    )

    private val weekSuggestSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "day" to Schema.enumeration(listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")),
                        "mealId" to Schema.string(description = "Exact meal id from provided catalog"),
                        "reason" to Schema.string(description = "Short friendly reason under 8 words")
                    )
                )
            )
        )
    )

    private val flyerDealsSchema = Schema.obj(
        properties = mapOf(
            "deals" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "itemName" to Schema.string(description = "Exact matching item from shopping list"),
                        "brandAndSize" to Schema.string(description = "Exact brand, size, and weight from flyer"),
                        "competitorStore" to Schema.string(description = "Store name from accepted list"),
                        "priceText" to Schema.string(description = "Sale price e.g. $2.99"),
                        "validNote" to Schema.string(description = "Optional limit or flyer note")
                    ),
                    optionalProperties = listOf("validNote")
                )
            )
        )
    )

    private fun createJsonModel(modelName: String, level: ThinkingLevel, schema: Schema, maxTokens: Int): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = schema
                maxOutputTokens = maxTokens
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        )

    private val primaryRecipeModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, recipeSchema, 4096) }
    private val fallbackRecipeModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, recipeSchema, 4096) }

    private val primarySuggestModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, weekSuggestSchema, 4096) }
    private val fallbackSuggestModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, weekSuggestSchema, 4096) }

    private val primaryFlyerModel by lazy { createJsonModel("gemini-4-hydrogen", ThinkingLevel.LOW, flyerDealsSchema, 4096) }
    private val fallbackFlyerModel by lazy { createJsonModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, flyerDealsSchema, 4096) }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun fetchRecipePage(url: String): FetchedRecipePage = withContext(Dispatchers.IO) {
        val cleanUrl = url.trim()
        if (!cleanUrl.startsWith("http://") && !cleanUrl.startsWith("https://")) {
            return@withContext FetchedRecipePage("", "")
        }
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .header("User-Agent", "Mozilla/5.0 (Android) MealPlanner/1.0")
                .build()
            httpClient.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext FetchedRecipePage("", "")
                val html = resp.body?.string().orEmpty().take(180_000)
                val ogImage = Regex(
                    """<meta[^>]+property=["']og:image["'][^>]+content=["']([^"']+)["']""",
                    RegexOption.IGNORE_CASE
                ).find(html)?.groupValues?.getOrNull(1)
                    ?: Regex(
                        """<meta[^>]+content=["']([^"']+)["'][^>]+property=["']og:image["']""",
                        RegexOption.IGNORE_CASE
                    ).find(html)?.groupValues?.getOrNull(1)
                    ?: ""
                val stripped = html
                    .replace(Regex("<script[^>]*>.*?</script>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
                    .replace(Regex("<style[^>]*>.*?</style>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)), " ")
                    .replace(Regex("<[^>]+>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .trim()
                    .take(12_000)
                FetchedRecipePage(stripped, ogImage)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Could not fetch recipe URL: ${e.message}")
            FetchedRecipePage("", "")
        }
    }

    suspend fun extractRecipe(
        rawText: String,
        fetchedPage: FetchedRecipePage?,
        recipePhotoBitmap: Bitmap?
    ): MealExtractionResult {
        val promptContent = content {
            text(
                """
                Extract the recipe title, servings, effort, and exact ingredients from the provided text and/or printed recipe photo.
                CRITICAL RULES:
                - NEVER invent ingredient quantities or units that are not explicitly present in the text or photo. Use null for qty and "" for unit if missing.
                - Mark needsBeano = true if it uses beans, chickpeas, lentils, or chili.
                - Mark effort = EASY for quick/simple/low-effort meals (under ~30 min or minimal steps), else NORMAL.
                """.trimIndent()
            )
            if (!fetchedPage?.textSnippet.isNullOrBlank()) {
                text("\nWeb page text:\n${fetchedPage!!.textSnippet}")
            }
            if (rawText.isNotBlank()) {
                text("\nUser pasted text/link:\n$rawText")
            }
            if (recipePhotoBitmap != null) {
                image(recipePhotoBitmap)
            }
        }

        val jsonText = runWithFallback(primaryRecipeModel, fallbackRecipeModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonText)
        val name = obj.optString("name").trim().ifBlank { "Untitled Recipe" }
        val servings = obj.optInt("servings", 4).coerceIn(1, 12)
        val needsBeano = obj.optBoolean("needsBeano", false)
        val effort = obj.optString("effort", "NORMAL").uppercase().let { if (it == "EASY") "EASY" else "NORMAL" }
        val ingArray = obj.optJSONArray("ingredients")
        val ingredients = buildList {
            if (ingArray != null) {
                for (i in 0 until ingArray.length()) {
                    val item = ingArray.optJSONObject(i) ?: continue
                    val ingName = item.optString("name").trim()
                    if (ingName.isBlank()) continue
                    val qty = if (item.isNull("qty")) null else item.optDouble("qty").takeIf { !it.isNaN() && it > 0.0 }
                    val unit = if (item.isNull("unit")) "" else item.optString("unit").trim()
                    add(
                        Ingredient(
                            name = ingName,
                            qty = qty,
                            unit = unit,
                            isStaple = SeedData.isLikelyStaple(ingName)
                        )
                    )
                }
            }
        }
        val garlicWarn = SeedData.detectGarlicWarning(ingredients)
        return MealExtractionResult(
            name = name,
            servings = servings,
            photoUrl = fetchedPage?.imageUrl.orEmpty(),
            needsBeano = needsBeano || ingredients.any {
                val l = it.name.lowercase()
                "bean" in l || "chickpea" in l || "lentil" in l
            },
            effort = effort,
            ingredients = ingredients,
            lowFodmapWarning = garlicWarn
        )
    }

    suspend fun suggestWeekPlan(
        emptyDays: List<DayKey>,
        existingPlan: List<PlanDay>,
        meals: List<Meal>,
        energy: Int,
        history: List<WeekHistory>,
        expiringItems: List<InventoryItem>
    ): List<SuggestedDayMeal> {
        if (emptyDays.isEmpty() || meals.isEmpty()) return emptyList()
        val catalog = meals.joinToString("\n") { m ->
            "- id=${m.id} | name=${m.name} | protein=${m.protein} | carb=${m.carb} | effort=${m.effort}"
        }
        val occupied = existingPlan.filter { it.mealId.isNotBlank() }.joinToString("; ") { p ->
            val mName = meals.firstOrNull { it.id == p.mealId }?.name ?: p.mealId
            "${p.day}: $mName (${p.whoIsOut})"
        }.ifBlank { "none" }
        val expiring = expiringItems.joinToString(", ") { "${it.name} (exp ${it.expiryDate})" }.ifBlank { "none" }
        val pastSummary = history.take(6).joinToString(" | ") { w ->
            "${w.title}: " + w.days.joinToString(", ") { "${it.day}=${it.mealName}" }
        }.ifBlank { "none yet" }
        val oneOut = existingPlan.filter {
            it.whoIsOut == OutStatus.ME_OUT.name || it.whoIsOut == OutStatus.SPOUSE_OUT.name
        }.joinToString(", ") { it.day }.ifBlank { "none" }

        val prompt = """
            Suggest EXACTLY ONE meal for each of these empty days: ${emptyDays.joinToString(", ") { it.shortLabel }}.
            Choose ONLY meal IDs from the catalog below. Never repeat the same meal in this week.
            Rules:
            1. Sunday dinner is ALWAYS chicken salad (id=s1 if Sun is empty).
            2. Wednesday MUST be EASY / low effort.
            3. Alternate proteins (chicken, beef, steak, ground chicken, pork, salmon) and carbs (rice, pasta, orzo, quinoa, potato) so neighbouring days don't repeat main items unless justified (explain briefly in reason).
            4. User energy this week is $energy/10 (lower energy -> prefer EASY meals).
            5. Prioritize meals that use these expiring pantry items: $expiring.
            6. Already planned days this week: $occupied. One person eating out on: $oneOut.
            7. Learned habits: ${SeedData.HABITS_SUMMARY}
            8. Past saved weeks: $pastSummary
            Catalog:
            $catalog
        """.trimIndent()

        val jsonText = runWithFallback(primarySuggestModel, fallbackSuggestModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("suggestions") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val entry = arr.optJSONObject(i) ?: continue
                val day = DayKey.fromName(entry.optString("day")) ?: continue
                val mealId = entry.optString("mealId").trim()
                val reason = entry.optString("reason").trim()
                if (day in emptyDays && meals.any { it.id == mealId }) {
                    add(SuggestedDayMeal(day, mealId, reason))
                }
            }
        }
    }

    suspend fun parseFlyerDeals(
        flyerText: String,
        shoppingItemNames: List<String>,
        eligibleStores: List<String>
    ): List<PriceMatchDeal> {
        if (flyerText.isBlank() || shoppingItemNames.isEmpty()) return emptyList()
        val prompt = """
            Match flyer deals ONLY against items on this week's shopping list below, and ONLY from the accepted Superstore price-match stores below.
            Include exact brand, size, and weight so the cashier can verify the price match at checkout. Do not invent prices or items.
            Shopping list items: ${shoppingItemNames.joinToString(", ")}
            Accepted stores: ${eligibleStores.joinToString(", ")}
            Flyer text pasted by user:
            $flyerText
        """.trimIndent()

        val jsonText = runWithFallback(primaryFlyerModel, fallbackFlyerModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("deals") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val d = arr.optJSONObject(i) ?: continue
                val itemName = d.optString("itemName").trim()
                val store = d.optString("competitorStore").trim()
                val price = d.optString("priceText").trim()
                if (itemName.isBlank() || price.isBlank()) continue
                add(
                    PriceMatchDeal(
                        id = UUID.randomUUID().toString(),
                        itemName = itemName,
                        brandAndSize = d.optString("brandAndSize").trim(),
                        competitorStore = store,
                        priceText = price,
                        validNote = d.optString("validNote").trim(),
                        shownAtCheckout = false
                    )
                )
            }
        }
    }

    suspend fun matchFlyerCandidates(
        candidates: List<RawFlyerCandidate>,
        shoppingItemNames: List<String>,
        eligibleStores: List<String>
    ): List<PriceMatchDeal> {
        if (candidates.isEmpty() || shoppingItemNames.isEmpty()) return emptyList()
        val listingText = candidates.take(80).joinToString("\n") { c ->
            "- LIST_ITEM: ${c.shoppingItem} | STORE: ${c.merchantName} | FLYER_TITLE: ${c.flyerTitle} | PRICE: ${c.prePriceText} ${c.priceText} | ${c.validUntil}".trim()
        }
        val prompt = """
            Review these REAL live Canadian flyer items fetched for this week's shopping list.
            Keep ONLY genuine matches for the exact ingredient/grocery item (skip false matches like chips/candy/pet food/prepared frozen snacks when the list item is a fresh ingredient or staple).
            Pick the best/lowest price per shopping item (up to 2 deals per item if clearly different sizes/brands).
            Copy the EXACT price, store, and flyer product title/brand/size as brandAndSize so the cashier can verify at Superstore checkout. NEVER invent prices or brands.
            Accepted stores: ${eligibleStores.joinToString(", ")}
            Candidates:
            $listingText
        """.trimIndent()

        val jsonText = runWithFallback(primaryFlyerModel, fallbackFlyerModel) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }

        val obj = JSONObject(jsonText)
        val arr = obj.optJSONArray("deals") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val d = arr.optJSONObject(i) ?: continue
                val itemName = d.optString("itemName").trim()
                val store = d.optString("competitorStore").trim()
                val price = d.optString("priceText").trim()
                if (itemName.isBlank() || price.isBlank()) continue
                add(
                    PriceMatchDeal(
                        id = UUID.randomUUID().toString(),
                        itemName = itemName,
                        brandAndSize = d.optString("brandAndSize").trim(),
                        competitorStore = store,
                        priceText = price,
                        validNote = d.optString("validNote").trim(),
                        shownAtCheckout = false
                    )
                )
            }
        }
    }
}
