package com.example.data

import com.example.model.DayKey
import com.example.model.Ingredient
import com.example.model.InventoryItem
import com.example.model.Meal
import com.example.model.ProteinType
import java.util.Calendar
import java.util.Locale

object SeedData {
    // Superstore walking order directly from handoff spec
    val SUPERSTORE_AISLES = listOf(
        "Produce",
        "Bakery",
        "Non-perishable",
        "Garden",
        "Fridge",
        "Beer Store",
        "Freezer",
        "Pharmacy"
    )

    val DEFAULT_STORES = listOf(
        "Superstore",
        "Shoppers Drug Mart",
        "Walmart",
        "Dollarama",
        "Canadian Tire",
        "Garden centre"
    )

    // Editable list from handoff doc (2024 Facebook post — user can edit/verify)
    val DEFAULT_PRICE_MATCH_STORES = listOf(
        "Food Basics",
        "FreshCo",
        "No Frills",
        "Shoppers Drug Mart",
        "Sobeys",
        "Walmart",
        "Zehrs",
        "Metro",
        "Giant Tiger",
        "Costco"
    )

    val QUICK_USUALS = listOf(
        "Coffee cream",
        "Sparkling water",
        "Eggs",
        "Milk",
        "Sour cream",
        "Hummus",
        "Big yogurt",
        "Grape tomatoes",
        "Cucumber",
        "Lettuce",
        "Bell peppers",
        "Lemon",
        "Mini potatoes",
        "Ground beef",
        "Chicken breast"
    )

    val COMMON_PANTRY_ITEMS: List<Triple<String, Double, String>> = listOf(
        Triple("Chicken breast", 2.0, "lb"),
        Triple("Ground beef", 1.0, "lb"),
        Triple("Eggs", 12.0, "each"),
        Triple("Milk", 1.0, "carton"),
        Triple("Rice", 1.0, "bag"),
        Triple("Pasta", 1.0, "box"),
        Triple("Quinoa", 1.0, "bag"),
        Triple("Cheese", 1.0, "block"),
        Triple("Greek yogurt", 1.0, "tub"),
        Triple("Canned beans", 2.0, "can"),
        Triple("Butter", 1.0, "block"),
        Triple("Sour cream", 1.0, "tub")
    )

    val DEFAULT_STAPLE_NAMES = listOf(
        "Garlic-infused oil",
        "Olive oil",
        "Whole wheat flour",
        "All-purpose flour",
        "7 spices",
        "Soy sauce",
        "Sweet chilli sauce",
        "Teriyaki sauce",
        "Salt",
        "Black pepper",
        "Cumin",
        "Chilli powder",
        "Baking powder",
        "Cinnamon",
        "Sesame oil",
        "Balsamic vinegar"
    )

    // Habits read from struck-through meals in Food List.docx
    val DAY_HABITS: Map<DayKey, List<String>> = mapOf(
        DayKey.SUN to listOf("salad; chicken"),
        DayKey.MON to listOf("salad; chicken", "butternut", "salad"),
        DayKey.TUE to listOf("salad; chicken", "butter chicken", "pasta; ground beef", "7 spices", "chipotle"),
        DayKey.WED to listOf("7 spices", "chipotle", "shake n bake", "pasta; ground beef", "butter chicken"),
        DayKey.THU to listOf("chipotle", "7 spices", "butter chicken", "quesadilla", "shake n bake"),
        DayKey.FRI to listOf("grilled cheese", "blt"),
        DayKey.SAT to listOf("chipotle", "grilled cheese", "blt")
    )

    const val HABITS_SUMMARY =
        "Sun: always chicken salad. Mon: chicken salad, butternut squash pasta. Tue: chicken salad, butter chicken, ground beef pasta, 7 spice ground beef, chipotle bowl. Wed (low effort!): 7 spice ground beef, chipotle bowl, shake n bake chicken, pasta. Thu: chipotle bowl, 7 spice, butter chicken, quesadilla. Fri: grilled cheese, BLT, often eating out. Sat: chipotle bowl, grilled cheese, BLT."

    // Curated starter meals from Appendix A/B (explicitly excluding "Serving size modifier" bleach test entries)
    val SEED_MEALS: List<Meal> = listOf(
        buildSeed("s0", "Rice; Ground beef with 7 spices", listOf("Rice", "Ground beef", "7 spices", "Cucumber", "Salt"), drawableKey = "bowl", effort = "EASY"),
        buildSeed("s1", "Chicken salad", listOf("Lettuce", "Grape tomatoes", "Radish", "Bell peppers", "Carrots", "Salad dressing", "Cucumber", "Pecan", "Goat cheese", "Seeds", "Chicken"), drawableKey = "salad", effort = "EASY"),
        buildSeed(
            "s2",
            "BLT",
            listOf("Bread", "Mayonnaise", "Tomato", "Lettuce", "Bacon"),
            effort = "EASY"
        ).copy(
            defaultServings = 1,
            ingredients = listOf(
                Ingredient("Bread", 2.0, "slices", isStaple = false),
                Ingredient("Mayonnaise", 1.0, "tbsp", isStaple = false),
                Ingredient("Tomato", 2.0, "slices", isStaple = false),
                Ingredient("Lettuce", 2.0, "slices", isStaple = false),
                Ingredient("Bacon", 4.0, "slices", isStaple = false)
            )
        ),
        buildSeed("s3", "Salmon; Wild rice, veges", listOf("Wild rice", "Salmon", "Bell pepper", "Asparagus", "Grape tomatoes"), drawableKey = "bowl", effort = "NORMAL"),
        buildSeed("s4", "Rice; Thai style, teriyaki, pork", listOf("Rice", "Pork", "Teriyaki sauce", "Sesame seed", "Corn", "Bell peppers", "Sweet chilli sauce", "Chilli flakes", "Ginger"), drawableKey = "bowl", effort = "NORMAL"),
        buildSeed("s5", "Butter chicken; rice, peppers, zucchini", listOf("Butter chicken sauce", "Bell peppers", "Zucchini", "Rice", "Chicken"), drawableKey = "bowl", effort = "EASY"),
        buildSeed("s6", "Grilled cheese", listOf("Bread", "Butter", "Cheese"), effort = "EASY"),
        buildSeed("s7", "Quinoa; chickpeas, carrots, cumin yogurt", listOf("Quinoa", "Cumin", "Greek yogurt", "Chickpeas", "Carrots", "Lime", "Broth", "Parsley", "Black pepper", "Chilli powder"), drawableKey = "bowl", needsBeano = true, effort = "NORMAL"),
        buildSeed("s8", "Potato; Chicken, broccoli", listOf("Potato", "Chicken", "Broccoli", "Parmesan cheese"), effort = "NORMAL"),
        buildSeed("s9", "Pasta; Pork, rosee sauce", listOf("Pork", "Pasta", "Red pasta sauce", "Alfredo sauce", "Bell peppers", "Zucchini", "Italiano seasoning", "Salt"), drawableKey = "pasta", effort = "NORMAL"),
        buildSeed("s10", "Burger; homemade ground beef and salad", listOf("Burger bun", "Ground beef", "Cheese", "Tomato", "Lettuce", "Mayonnaise", "Pickle", "Grape tomatoes", "Radish", "Bell peppers", "Carrots", "Salad dressing", "Cucumber", "Egg"), effort = "NORMAL"),
        buildSeed("s11", "Wrap; egg", listOf("Wraps", "Egg", "Mayonnaise", "Salt", "Pepper", "Lettuce"), effort = "EASY"),
        buildSeed("s12", "Sandwich; chicken, bacon, avo", listOf("Sandwich bread", "Bacon", "Chicken", "Mayonnaise", "Lettuce", "Tomato", "Sandwich sauce"), effort = "EASY"),
        buildSeed(
            "s13",
            "Pancakes; cottage cheese and yogurt",
            listOf("Greek yogurt", "Egg whites", "Cottage cheese", "Baking powder", "Sugar", "Salt", "Cinnamon"),
            effort = "NORMAL"
        ).copy(
            defaultServings = 8,
            ingredients = listOf(
                Ingredient("Greek yogurt", 1000.0, "ml", isStaple = false),
                Ingredient("Egg whites", 1000.0, "ml", isStaple = false),
                Ingredient("Cottage cheese", 1000.0, "ml", isStaple = false),
                Ingredient("Baking powder", 1.0, "tbsp", isStaple = true),
                Ingredient("Sugar", 1.0, "tbsp", isStaple = true),
                Ingredient("Salt", 1.0, "tbsp", isStaple = true),
                Ingredient("Cinnamon", 1.0, "tbsp", isStaple = true)
            )
        ),
        buildSeed("s14", "Beans; Chilli, veges, diced tomato", listOf("Beans", "Diced tomato"), needsBeano = true, effort = "EASY"),
        buildSeed("s15", "Salad; Halloumi, peach, egg", listOf("Lettuce", "Grape tomatoes", "Radish", "Bell peppers", "Carrots", "Salad dressing", "Cucumber", "Pecan", "Goat cheese", "Seeds", "Halloumi", "Peach", "Egg"), drawableKey = "salad", effort = "EASY"),
        buildSeed("s16", "Chipotle bowl; rice, chicken, beans", listOf("Rice", "Chicken thighs", "Beans"), drawableKey = "bowl", needsBeano = true, effort = "EASY"),
        buildSeed("s17", "Pasta; ground beef", listOf("Pasta", "Ground beef"), drawableKey = "pasta", effort = "EASY"),
        buildSeed("s18", "Quesadilla; chicken breast and cheese", listOf("Chicken breast", "Cheese", "Wraps"), effort = "EASY"),
        buildSeed("s19", "Shake n Bake; chicken breast, rice, zucchini", listOf("Chicken", "Shake n Bake", "Rice", "Zucchini"), effort = "EASY"),
        buildSeed("s20", "Korean bowl; rice and ground chicken", listOf("Rice", "Ground chicken"), drawableKey = "bowl", effort = "EASY"),
        buildSeed("s21", "Egg salad sandwich", listOf("Egg", "Sandwich bread", "Mayonnaise"), effort = "EASY"),
        buildSeed("s22", "Pasta; butternut squash, chicken, goat cheese", listOf("Pasta", "Butternut squash", "Chicken", "Goat cheese"), drawableKey = "pasta", effort = "NORMAL")
    )

    val SEED_STAPLES: List<InventoryItem> = DEFAULT_STAPLE_NAMES.mapIndexed { idx, name ->
        InventoryItem(
            id = "st_$idx",
            name = name,
            qty = 0.0,
            unit = "",
            stapleFlag = true,
            haveStaple = true
        )
    }

    private fun buildSeed(
        id: String,
        name: String,
        ingNames: List<String>,
        drawableKey: String = "",
        needsBeano: Boolean = false,
        effort: String = "NORMAL"
    ): Meal {
        val ingredients = ingNames.map { n ->
            Ingredient(name = n, qty = null, unit = "", isStaple = isLikelyStaple(n))
        }
        val detectedProtein = detectProtein(name, ingNames)
        val detectedCarb = detectCarb(name, ingNames)
        val autoBeano = needsBeano || ingNames.any {
            val l = it.lowercase(Locale.ROOT)
            "bean" in l || "chickpea" in l || "lentil" in l
        }
        return Meal(
            id = id,
            name = name,
            drawableKey = drawableKey,
            needsBeano = autoBeano,
            defaultServings = 4,
            effort = effort,
            protein = detectedProtein.name,
            carb = detectedCarb,
            isCustom = false,
            ingredients = ingredients
        )
    }

    fun normalizeKey(name: String): String {
        val cleaned = name.trim().lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9 ]"), "")
            .replace(Regex("\\s+"), " ")
        return when {
            cleaned.endsWith("ies") && cleaned.length > 4 -> cleaned.dropLast(3) + "y"
            cleaned.endsWith("oes") && cleaned.length > 4 -> cleaned.dropLast(2)
            cleaned.endsWith("s") && !cleaned.endsWith("ss") && !cleaned.endsWith("us") && cleaned.length > 3 -> cleaned.dropLast(1)
            else -> cleaned
        }
    }

    fun detectProtein(name: String, ingredients: List<String>): ProteinType {
        val text = (name + " " + ingredients.joinToString(" ")).lowercase(Locale.ROOT)
        return when {
            "salmon" in text || "fish" in text || "tuna" in text -> ProteinType.FISH
            "ground chicken" in text || "chicken" in text -> ProteinType.CHICKEN
            "beef" in text || "steak" in text || "kafta" in text -> ProteinType.BEEF
            "pork" in text || "bacon" in text -> ProteinType.PORK
            else -> ProteinType.OTHER
        }
    }

    fun detectCarb(name: String, ingredients: List<String>): String {
        val text = (name + " " + ingredients.joinToString(" ")).lowercase(Locale.ROOT)
        return listOf("orzo", "quinoa", "pasta", "rice", "potato", "wrap", "bread", "bun").firstOrNull { it in text } ?: ""
    }

    fun isLikelyStaple(name: String): Boolean {
        val n = name.lowercase(Locale.ROOT)
        val keys = listOf(
            "oil", "flour", "spice", "salt", "pepper", "cumin", "chilli powder", "chili powder",
            "chilli flake", "chili flake", "baking powder", "cinnamon", "vinegar", "soy sauce",
            "teriyaki sauce", "sweet chilli sauce", "seasoning", "sugar", "maple syrup"
        )
        return keys.any { it in n } && !n.contains("bell pepper") && !n.contains("pepperoni")
    }

    fun detectGarlicWarning(ingredients: List<Ingredient>): String {
        val bad = ingredients.map { it.name }.filter { raw ->
            val l = raw.lowercase(Locale.ROOT)
            "garlic" in l && "infused" !in l && "garlic oil" !in l && "garlic-infused" !in l
        }
        return if (bad.isNotEmpty()) {
            "Low FODMAP check: contains ${bad.joinToString(", ")}. Swap for garlic-infused oil?"
        } else {
            ""
        }
    }

    fun classifyAisle(name: String): String {
        val n = name.lowercase(Locale.ROOT)
        fun hasAny(words: List<String>) = words.any { it in n }
        return when {
            hasAny(listOf("frozen")) -> "Freezer"
            hasAny(listOf("bread", "wrap", "bun", "bagel", "baguette", "khoubz", "tortilla")) && !hasAny(listOf("crumb")) -> "Bakery"
            hasAny(listOf("ibuprofen", "band-aid", "bandaid", "cough", "allergy", "gravol", "gas-x", "nasal", "ear oil", "beano", "razor", "shampoo", "deodorant", "toothpaste")) -> "Pharmacy"
            hasAny(listOf("beer", "smirnoff", "wine")) -> "Beer Store"
            hasAny(listOf("perlite", "peat", "potting", "grass seed", "compost", "soil")) -> "Garden"
            hasAny(listOf("lettuce", "cucumber", "lemon", "lime", "basil", "potato", "pepper", "tomato", "carrot", "radish", "zucchini", "asparagus", "broccoli", "ginger", "parsley", "peach", "avocado", "squash", "kale", "spinach", "blueberr", "raspberr", "kiwi", "apple", "pear", "banana", "bok choy", "pineapple")) && !hasAny(listOf("sauce", "powder", "paste")) -> "Produce"
            hasAny(listOf("cheese", "yogurt", "cream", "milk", "egg", "bacon", "chicken", "beef", "pork", "salmon", "halloumi", "hummus", "butter", "mayonnaise", "steak")) -> "Fridge"
            else -> "Non-perishable"
        }
    }

    fun currentMondayIso(): String {
        val cal = Calendar.getInstance()
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        val offsetToMonday = when (dow) {
            Calendar.SUNDAY -> -6
            else -> Calendar.MONDAY - dow
        }
        cal.add(Calendar.DAY_OF_YEAR, offsetToMonday)
        return String.format(
            Locale.ROOT,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun todayDayKey(): DayKey {
        return when (Calendar.getInstance().get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> DayKey.MON
            Calendar.TUESDAY -> DayKey.TUE
            Calendar.WEDNESDAY -> DayKey.WED
            Calendar.THURSDAY -> DayKey.THU
            Calendar.FRIDAY -> DayKey.FRI
            Calendar.SATURDAY -> DayKey.SAT
            else -> DayKey.SUN
        }
    }

    fun formatWeekTitle(weekStartIso: String): String {
        val parts = weekStartIso.split("-")
        if (parts.size != 3) return "Week of $weekStartIso"
        val cal = Calendar.getInstance()
        cal.set(parts[0].toIntOrNull() ?: 2026, (parts[1].toIntOrNull() ?: 1) - 1, parts[2].toIntOrNull() ?: 1)
        val month = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.US) ?: ""
        return "Week of $month ${cal.get(Calendar.DAY_OF_MONTH)}, ${cal.get(Calendar.YEAR)}"
    }

    fun daysUntilIso(dateIso: String): Int? {
        val parts = dateIso.trim().split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val target = Calendar.getInstance().apply {
            set(y, m - 1, d, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val today = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffMs = target.timeInMillis - today.timeInMillis
        return (diffMs / (1000L * 60 * 60 * 24)).toInt()
    }

    fun generateInviteCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars.random() }.joinToString("")
    }

    fun parseKeepText(raw: String): List<String> {
        return raw.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .filterNot { it.startsWith("#") } // skip section headings
            .filterNot { line -> line.contains("~~") } // skip struck-through already bought items
            .map { line ->
                line.removePrefix("- [ ]")
                    .removePrefix("[ ]")
                    .removePrefix("☐")
                    .removePrefix("-")
                    .removePrefix("•")
                    .removePrefix("*")
                    .trim()
            }
            .filter { it.length in 2..80 }
            .distinctBy { normalizeKey(it) }
    }
}
