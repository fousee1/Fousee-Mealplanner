package com.example.data

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "FlyerSearchRepo"
private val CANADIAN_POSTAL_REGEX = Regex("^[A-Z]\\d[A-Z]\\d[A-Z]\\d$")

data class RawFlyerCandidate(
    val shoppingItem: String,
    val flyerTitle: String,
    val merchantName: String,
    val priceText: String,
    val validUntil: String,
    val prePriceText: String
)

data class FlyerSearchBatchResult(
    val candidates: List<RawFlyerCandidate>,
    val itemsSearched: Int,
    val failedRequests: Int,
    val errorSummary: String? = null
)

class FlyerSearchRepository {

    private val client = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    fun normalizePostalCode(raw: String): String =
        raw.trim().uppercase(Locale.ROOT).replace(Regex("[^A-Z0-9]"), "")

    fun isValidCanadianPostalCode(raw: String): Boolean =
        CANADIAN_POSTAL_REGEX.matches(normalizePostalCode(raw))

    /**
     * Queries Flipp/Reebee's public web flyer search endpoint for each unchecked item
     * on this week's shopping list, filtering strictly to the user's accepted stores.
     */
    suspend fun searchFlyersForList(
        rawPostalCode: String,
        shoppingItems: List<String>,
        acceptedStores: List<String>
    ): FlyerSearchBatchResult = withContext(Dispatchers.IO) {
        val postal = normalizePostalCode(rawPostalCode)
        if (!CANADIAN_POSTAL_REGEX.matches(postal)) {
            return@withContext FlyerSearchBatchResult(
                candidates = emptyList(),
                itemsSearched = 0,
                failedRequests = 0,
                errorSummary = "Enter a valid Canadian postal code (e.g. M5V 2T6)."
            )
        }
        val cleanItems = shoppingItems
            .map { it.trim() }
            .filter { it.length >= 2 }
            .distinctBy { SeedData.normalizeKey(it) }
            .take(25)

        if (cleanItems.isEmpty()) {
            return@withContext FlyerSearchBatchResult(
                candidates = emptyList(),
                itemsSearched = 0,
                failedRequests = 0,
                errorSummary = "No items on this week's shopping list yet."
            )
        }

        val normalizedAccepted = acceptedStores
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val semaphore = Semaphore(4)
        var failedCount = 0
        var firstError: String? = null

        val allCandidates = coroutineScope {
            cleanItems.map { item ->
                async {
                    semaphore.withPermit {
                        try {
                            fetchCandidatesForItem(postal, item, normalizedAccepted)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (e: Exception) {
                            Log.w(TAG, "Flyer lookup failed for '$item': ${e.message}")
                            synchronized(this@withContext) {
                                failedCount++
                                if (firstError == null) {
                                    firstError = e.localizedMessage ?: "Flyer service unreachable."
                                }
                            }
                            emptyList()
                        }
                    }
                }
            }.awaitAll().flatten()
        }

        val err = if (failedCount == cleanItems.size && firstError != null) {
            "Could not reach Flipp/Reebee flyer search: $firstError"
        } else null

        FlyerSearchBatchResult(
            candidates = allCandidates,
            itemsSearched = cleanItems.size,
            failedRequests = failedCount,
            errorSummary = err
        )
    }

    private fun fetchCandidatesForItem(
        postalCode: String,
        shoppingItem: String,
        acceptedStores: List<String>
    ): List<RawFlyerCandidate> {
        val encodedQuery = URLEncoder.encode(shoppingItem, StandardCharsets.UTF_8.name())
        val url = "https://backflipp.wishabi.com/flipp/items/search?postal_code=$postalCode&q=$encodedQuery&locale=en"
        val request = Request.Builder()
            .url(url)
            .header("Accept", "application/json")
            .header("User-Agent", "Mozilla/5.0 (Android) MealPlanner/1.0")
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IllegalStateException("HTTP ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            if (body.isBlank()) return emptyList()
            val root = JSONObject(body)
            val items = root.optJSONArray("items") ?: return emptyList()

            val results = mutableListOf<RawFlyerCandidate>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val merchant = obj.optString("merchant_name").trim()
                    .ifBlank { obj.optString("merchant").trim() }
                if (merchant.isBlank()) continue
                val matchedStore = matchAcceptedStore(merchant, acceptedStores) ?: continue

                val title = obj.optString("name").trim()
                if (title.isBlank()) continue

                val priceRaw = when {
                    !obj.isNull("current_price") -> {
                        val num = obj.optDouble("current_price")
                        if (!num.isNaN() && num > 0.0) {
                            String.format(Locale.US, "$%.2f", num)
                        } else {
                            obj.optString("current_price").trim()
                        }
                    }
                    else -> ""
                }
                if (priceRaw.isBlank()) continue

                val prePrice = if (obj.isNull("pre_price_text")) "" else obj.optString("pre_price_text").trim()
                val validTo = if (obj.isNull("valid_to")) "" else formatShortDate(obj.optString("valid_to"))
                results.add(
                    RawFlyerCandidate(
                        shoppingItem = shoppingItem,
                        flyerTitle = title.take(120),
                        merchantName = matchedStore,
                        priceText = priceRaw,
                        validUntil = validTo,
                        prePriceText = prePrice.take(24)
                    )
                )
            }

            // Keep top 5 cheapest/relevant per item so Gemini context stays compact
            return results
                .sortedBy { extractNumericPrice(it.priceText) }
                .distinctBy { "${it.merchantName.lowercase()}|${it.flyerTitle.lowercase()}" }
                .take(5)
        }
    }

    private fun matchAcceptedStore(merchantName: String, acceptedStores: List<String>): String? {
        val m = merchantName.lowercase(Locale.ROOT)
        // Skip Superstore itself — we're matching competitors AT Superstore
        if ("superstore" in m) return null
        return acceptedStores.firstOrNull { store ->
            val s = store.lowercase(Locale.ROOT)
            when {
                s == "shoppers drug mart" -> "shoppers" in m
                s == "no frills" -> "no frills" in m || "nofrills" in m
                s == "food basics" -> "food basics" in m
                s == "giant tiger" -> "giant tiger" in m
                else -> s in m || m in s
            }
        }
    }

    private fun extractNumericPrice(priceText: String): Double {
        val cleaned = priceText.replace(Regex("[^0-9.]"), "")
        return cleaned.toDoubleOrNull() ?: 9999.0
    }

    private fun formatShortDate(iso: String): String {
        val datePart = iso.substringBefore("T").trim()
        val parts = datePart.split("-")
        if (parts.size != 3) return ""
        val months = listOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        val m = parts[1].toIntOrNull() ?: return ""
        val d = parts[2].toIntOrNull() ?: return ""
        return if (m in 1..12) "Until ${months[m]} $d" else ""
    }
}
