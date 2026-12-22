package com.example.data

import com.example.model.Ingredient
import com.example.model.Meal

/**
 * Additional meals parsed from the "Meals" tab of the user's Meal Planning spreadsheet
 * (lines 1241–1350 of the handoff doc). Explicitly excludes:
 * - Placeholder/eating-out rows (1.NONE, KD/YD Eating out, Fairlife drink)
 * - Side-column dropdown spillover cells
 * - "Serving size modifier" sheet (contains bleach test entries)
 * - Exact duplicates of the 23 starter meals already in SeedData.SEED_MEALS
 *
 * All ingredient quantities are left null so the app never invents amounts.
 */
object SpreadsheetMeals {
    private val SALAD_BASE = listOf(
        "Lettuce", "Grape tomatoes", "Radish", "Bell peppers",
        "Carrots", "Salad dressing", "Cucumber", "Pecan", "Goat cheese", "Seeds"
    )
    private val BURGER_BASE = listOf(
        "Burger bun", "Cheese", "Tomato", "Lettuce", "Mayonnaise", "Pickle"
    )
    private val SALAD_SIDE = listOf(
        "Grape tomatoes", "Radish", "Bell peppers", "Carrots", "Salad dressing", "Cucumber"
    )

    private fun entry(
        id: String,
        name: String,
        ingredients: List<String>,
        drawableKey: String = "",
        needsBeano: Boolean = false,
        effort: String = "NORMAL"
    ): Meal {
        val cleanIngs = ingredients.distinctBy { SeedData.normalizeKey(it) }.map { n ->
            Ingredient(name = n, qty = null, unit = "", isStaple = SeedData.isLikelyStaple(n))
        }
        val autoBeano = needsBeano || ingredients.any {
            val l = it.lowercase()
            "bean" in l || "chickpea" in l || "lentil" in l
        }
        return Meal(
            id = id,
            name = name,
            drawableKey = drawableKey,
            needsBeano = autoBeano,
            defaultServings = 4,
            effort = effort,
            protein = SeedData.detectProtein(name, ingredients).name,
            carb = SeedData.detectCarb(name, ingredients),
            isCustom = false,
            ingredients = cleanIngs
        )
    }

    val ALL: List<Meal> = listOf(
        // Bowls & Breakfast
        entry("xm01", "Bowl; Thai style, rice, pork, peppers & zucchini", listOf("Ground pork", "Bell peppers", "Zucchini", "Sesame seeds", "Teriyaki sauce", "Chilli flakes", "White rice"), "bowl", effort = "NORMAL"),
        entry("xm02", "Breakfast; eggs, hashbrown, peppers, guac, goat cheese", listOf("Egg", "Avocado", "Lime", "Hash brown", "Goat cheese", "Bell peppers", "Cucumber", "Cherry tomatoes"), effort = "EASY"),
        entry("xm03", "Breakfast; egg wrap", listOf("Egg", "Wraps"), effort = "EASY"),

        // Burgers
        entry("xm04", "Burger; breaded chicken and fries", BURGER_BASE + listOf("Breaded chicken burger", "Fries"), effort = "EASY"),
        entry("xm05", "Burger; breaded chicken and salad", BURGER_BASE + listOf("Breaded chicken burger") + SALAD_SIDE, "salad", effort = "EASY"),
        entry("xm06", "Burger; homemade ground chicken and fries", BURGER_BASE + listOf("Ground chicken", "Fries"), effort = "NORMAL"),
        entry("xm07", "Burger; homemade ground chicken and salad", BURGER_BASE + listOf("Ground chicken") + SALAD_SIDE, "salad", effort = "NORMAL"),
        entry("xm08", "Burger; homemade ground turkey and fries", BURGER_BASE + listOf("Ground turkey", "Fries"), effort = "NORMAL"),
        entry("xm09", "Burger; homemade ground turkey and salad", BURGER_BASE + listOf("Ground turkey") + SALAD_SIDE, "salad", effort = "NORMAL"),
        entry("xm10", "Burger; homemade ground beef and fries", BURGER_BASE + listOf("Ground beef", "Fries"), effort = "NORMAL"),
        entry("xm11", "Burger; frozen beef and fries", BURGER_BASE + listOf("Frozen beef burger", "Fries"), effort = "EASY"),
        entry("xm12", "Burger; frozen beef and salad", BURGER_BASE + listOf("Frozen beef burger") + SALAD_SIDE, "salad", effort = "EASY"),
        entry("xm13", "Burger; veggie burger and fries", BURGER_BASE + listOf("Veggie burger", "Fries"), effort = "EASY"),
        entry("xm14", "Burger; veggie burger and salad", BURGER_BASE + listOf("Veggie burger") + SALAD_SIDE, "salad", effort = "EASY"),

        // Misc Mains
        entry("xm15", "Butternut squash; chicken, zucchini, bell pepper", listOf("Butternut squash", "Chicken", "Zucchini", "Bell peppers"), "bowl", effort = "NORMAL"),
        entry("xm16", "Carrots with tahini and pork", listOf("Carrots", "Tahini", "Pork", "Lime"), effort = "NORMAL"),

        // Chipotle Bowls & Wraps
        entry("xm17", "Chipotle bowl; rice, pork loin, beans, veggies", listOf("Rice", "Pork loin", "Beans", "Bell peppers"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xm18", "Chipotle bowl; rice, cubed beef, beans", listOf("Rice", "Cubed beef", "Beans"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xm19", "Chipotle bowl; rice, ground beef, beans", listOf("Rice", "Ground beef", "Beans"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xm20", "Chipotle wrap; ground beef, beans", listOf("Wraps", "Ground beef", "Beans"), needsBeano = true, effort = "EASY"),

        // Quick / Breakfast
        entry("xm21", "Deli wrap", listOf("Wraps", "Deli meat", "Cheese", "Lettuce"), effort = "EASY"),
        entry("xm22", "Eggs and salad", listOf("Egg") + SALAD_SIDE, "salad", effort = "EASY"),
        entry("xm23", "Lentils and rice", listOf("Lentils", "Rice"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xm24", "Pancakes; Kodiak", listOf("Kodiak pancake mix", "Milk", "Egg"), effort = "EASY"),
        entry("xm25", "Waffles", listOf("Waffle mix", "Maple syrup"), effort = "EASY"),

        // Pasta
        entry("xm26", "Pasta; chicken, red basil sauce", listOf("Pasta", "Chicken", "Red pasta sauce", "Basil"), "pasta", effort = "EASY"),
        entry("xm27", "Pasta; chicken, rosée sauce", listOf("Pasta", "Chicken", "Red pasta sauce", "Alfredo sauce"), "pasta", effort = "EASY"),
        entry("xm28", "Pasta; chicken, white sauce", listOf("Pasta", "Chicken", "Alfredo sauce"), "pasta", effort = "EASY"),
        entry("xm29", "Pasta; chicken, white sauce, peas, feta", listOf("Pasta", "Chicken", "Alfredo sauce", "Peas", "Feta cheese"), "pasta", effort = "NORMAL"),
        entry("xm30", "Pasta; beef meatballs & homemade tomato sauce", listOf("Pasta", "Beef meatballs", "Tomato sauce"), "pasta", effort = "NORMAL"),
        entry("xm31", "Pasta; pork sausage, veggies", listOf("Pasta", "Pork sausage", "Bell peppers", "Zucchini"), "pasta", effort = "EASY"),
        entry("xm32", "Pasta; beef meatballs", listOf("Pasta", "Beef meatballs", "Red pasta sauce"), "pasta", effort = "EASY"),
        entry("xm33", "Udon noodles; ground beef, ginger, teriyaki, peppers", listOf("Udon noodles", "Ground beef", "Ginger", "Teriyaki sauce", "Bell peppers"), "pasta", effort = "NORMAL"),
        entry("xm34", "Udon noodles; BBQ chicken, ginger, teriyaki, peppers", listOf("Udon noodles", "Chicken", "Ginger", "Teriyaki sauce", "Bell peppers"), "pasta", effort = "NORMAL"),
        entry("xm35", "Pasta; goat cheese, chicken", listOf("Pasta", "Goat cheese", "Chicken"), "pasta", effort = "EASY"),
        entry("xm36", "Pasta; cottage cheese", listOf("Pasta", "Cottage cheese"), "pasta", effort = "EASY"),

        // Pizza
        entry("xm37", "Pizza; Panago", listOf("Pizza"), effort = "EASY"),
        entry("xm38", "Pizza; flatbread", listOf("Flatbread", "Tomato sauce", "Cheese"), effort = "EASY"),

        // Potatoes
        entry("xm39", "Potato; basil pesto chicken and zucchini", listOf("Potato", "Basil pesto", "Chicken", "Zucchini"), effort = "NORMAL"),
        entry("xm40", "Potato; chicken, zucchini, carrots, parsnips", listOf("Potato", "Chicken", "Zucchini", "Carrots", "Parsnips"), effort = "NORMAL"),
        entry("xm41", "Potato; mashed, Shake n Bake chicken with veggies", listOf("Potato", "Chicken", "Shake n Bake", "Broccoli"), effort = "NORMAL"),
        entry("xm42", "Potato; creamy mustard, chicken breast", listOf("Potato", "Chicken breast", "Mustard", "Cream"), effort = "NORMAL"),
        entry("xm43", "Potato; pork and broccoli/peppers", listOf("Potato", "Pork", "Broccoli", "Bell peppers"), effort = "NORMAL"),
        entry("xm44", "Potato; mashed, chicken thigh, string beans", listOf("Potato", "Chicken thighs", "String beans"), effort = "NORMAL"),
        entry("xm45", "Potato; mashed, pork, veggies", listOf("Potato", "Pork", "Carrots", "Broccoli"), effort = "NORMAL"),
        entry("xm46", "Potato; baby, Shake n Bake pork with veggies", listOf("Mini potatoes", "Pork", "Shake n Bake", "Zucchini"), effort = "EASY"),
        entry("xm47", "Potato; baby roasted, beef steak, corn, bell peppers", listOf("Mini potatoes", "Beef steak", "Corn", "Bell peppers"), effort = "NORMAL"),

        // Quinoa
        entry("xm48", "Quinoa; zucchini, halloumi, peppers, chicken", listOf("Quinoa", "Zucchini", "Halloumi", "Bell peppers", "Chicken"), "bowl", effort = "NORMAL"),
        entry("xm49", "Quinoa; chicken Shake n Bake with veggies", listOf("Quinoa", "Chicken", "Shake n Bake", "Zucchini"), "bowl", effort = "EASY"),
        entry("xm50", "Quinoa or couscous; beef meatballs with veggies", listOf("Quinoa", "Beef meatballs", "Bell peppers", "Zucchini"), "bowl", effort = "NORMAL"),

        // Rice
        entry("xm51", "Rice; bean chilli", listOf("Rice", "Beans", "Diced tomato"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xm52", "Rice; chicken thigh, garlic-infused rice, string beans", listOf("Rice", "Chicken thighs", "Garlic-infused oil", "String beans"), "bowl", effort = "NORMAL"),
        entry("xm53", "Rice; chicken, broccoli", listOf("Rice", "Chicken", "Broccoli"), "bowl", effort = "EASY"),
        entry("xm54", "Rice; chicken, zucchini, carrots, parsnips", listOf("Rice", "Chicken", "Zucchini", "Carrots", "Parsnips"), "bowl", effort = "NORMAL"),
        entry("xm55", "Wild rice; chicken, asparagus", listOf("Wild rice", "Chicken", "Asparagus"), "bowl", effort = "NORMAL"),
        entry("xm56", "Rice; ground beef, zucchini, ginger, snap peas, bell pepper", listOf("Rice", "Ground beef", "Zucchini", "Ginger", "Snap peas", "Bell peppers"), "bowl", effort = "NORMAL"),
        entry("xm57", "Rice; ground beef, cucumber, ginger, green onion", listOf("Rice", "Ground beef", "Cucumber", "Ginger", "Green onion"), "bowl", effort = "EASY"),
        entry("xm58", "Rice; cubed beef with veggies", listOf("Rice", "Cubed beef", "Bell peppers", "Zucchini"), "bowl", effort = "NORMAL"),
        entry("xm59", "Rice; pork and zucchini/peppers (sumac & mint)", listOf("Rice", "Pork", "Zucchini", "Bell peppers", "Sumac", "Mint"), "bowl", effort = "NORMAL"),
        entry("xm60", "Rice; Thai style, lemongrass, chicken thighs", listOf("Rice", "Chicken thighs", "Lemongrass"), "bowl", effort = "NORMAL"),
        entry("xm61", "Rice; kousa with ground beef", listOf("Rice", "Zucchini", "Ground beef", "Diced tomato"), "bowl", effort = "NORMAL"),
        entry("xm62", "Rice; ground beef with 7 spices, stuffed peppers", listOf("Rice", "Ground beef", "7 spices", "Bell peppers"), "bowl", effort = "NORMAL"),
        entry("xm63", "Rice; pork carrot slaw", listOf("Rice", "Pork", "Carrots"), "bowl", effort = "EASY"),

        // Salads
        entry("xm64", "Salad; peameal bacon and rice", SALAD_BASE + listOf("Peameal bacon", "Rice"), "salad", effort = "EASY"),
        entry("xm65", "Salad; black bean, quinoa, tabbouleh", SALAD_BASE + listOf("Black beans", "Quinoa", "Parsley", "Tomato"), "salad", needsBeano = true, effort = "NORMAL"),
        entry("xm66", "Salad; quinoa, rotisserie chicken", listOf("Lettuce", "Cucumber", "Grape tomatoes", "Quinoa", "Rotisserie chicken"), "salad", effort = "EASY"),
        entry("xm67", "Salad; rotisserie chicken", SALAD_BASE + listOf("Rotisserie chicken"), "salad", effort = "EASY"),
        entry("xm68", "Salad; pork", SALAD_BASE + listOf("Pork"), "salad", effort = "EASY"),
        entry("xm69", "Salad; cubed beef", SALAD_BASE + listOf("Cubed beef"), "salad", effort = "EASY"),
        entry("xm70", "Salad; kafta (beef)", SALAD_BASE + listOf("Kafta beef"), "salad", effort = "NORMAL"),
        entry("xm71", "Salad; rice, egg", SALAD_BASE + listOf("Egg", "Rice"), "salad", effort = "EASY"),
        entry("xm72", "Salad; rice, chicken", SALAD_BASE + listOf("Rice", "Chicken"), "salad", effort = "EASY"),
        entry("xm73", "Salad; chicken, pasta, tomato, cucumber, feta (pom zaatar)", listOf("Chicken", "Pasta", "Grape tomatoes", "Cucumber", "Feta cheese", "Salad dressing"), "salad", effort = "EASY"),

        // Sandwiches, Wraps, Tacos, Squash & Sweet Potato
        entry("xm74", "Sandwich; bacon and eggs", listOf("Sandwich bread", "Bacon", "Egg", "Mayonnaise", "Lettuce", "Tomato"), effort = "EASY"),
        entry("xm75", "Sausage; pork with bun", listOf("Pork sausage", "Burger bun"), effort = "EASY"),
        entry("xm76", "Shepherd's pie; ground beef, mashed potatoes", listOf("Ground beef", "Potato"), effort = "NORMAL"),
        entry("xm77", "Spaghetti squash; chicken, marinara sauce, cheese", listOf("Spaghetti squash", "Chicken", "Red pasta sauce", "Cheese"), effort = "NORMAL"),
        entry("xm78", "Spaghetti squash; ground beef, marinara sauce, cheese", listOf("Spaghetti squash", "Ground beef", "Red pasta sauce", "Cheese"), effort = "NORMAL"),
        entry("xm79", "Sweet potato; spiced ground beef, salsa and lime", listOf("Sweet potato", "Ground beef", "Salsa", "Lime"), "bowl", effort = "NORMAL"),
        entry("xm80", "Taco; ground beef", listOf("Wraps", "Ground beef", "Cheese", "Lettuce", "Tomato", "Salsa"), effort = "EASY"),
        entry("xm81", "Taco; ground chicken", listOf("Wraps", "Ground chicken", "Cheese", "Lettuce", "Tomato", "Salsa"), effort = "EASY"),
        entry("xm82", "Taco; ground turkey", listOf("Wraps", "Ground turkey", "Cheese", "Lettuce", "Tomato", "Salsa"), effort = "EASY"),
        entry("xm83", "Toast and egg", listOf("Bread", "Egg"), effort = "EASY"),
        entry("xm84", "Wrap; kafta and hummus", listOf("Wraps", "Kafta beef", "Hummus"), effort = "EASY"),
        entry("xm85", "Wrap; chicken and veggies", listOf("Wraps", "Chicken", "Lettuce", "Bell peppers", "Cucumber"), effort = "EASY"),
        entry("xm86", "Wrap; pork and hummus", listOf("Wraps", "Pork", "Hummus"), effort = "EASY"),
        entry("xm87", "Wrap; rotisserie chicken", listOf("Wraps", "Rotisserie chicken", "Lettuce"), effort = "EASY"),
        entry("xm88", "Yogurt with chia & granola", listOf("Greek yogurt", "Chia seeds", "Granola"), effort = "EASY"),

        // Additional real meals found in weekly plan history sheets (deduplicated)
        entry("xh01", "Vermicelli rice; shish tawook chicken, broccoli", listOf("Rice", "Chicken", "Broccoli"), "bowl", effort = "NORMAL"),
        entry("xh02", "Orange chicken with couscous", listOf("Chicken", "Couscous"), "bowl", effort = "NORMAL"),
        entry("xh03", "Chicken stir fry with asparagus", listOf("Chicken", "Asparagus", "Bell peppers"), "bowl", effort = "EASY"),
        entry("xh04", "Butternut squash; pork, roasted veggies", listOf("Butternut squash", "Pork", "Zucchini", "Carrots"), effort = "NORMAL"),
        entry("xh05", "Spaghetti squash; ground beef meatballs, frozen peas", listOf("Spaghetti squash", "Beef meatballs", "Frozen peas"), effort = "NORMAL"),
        entry("xh06", "Wild rice; Shake n Bake pork, broccoli", listOf("Wild rice", "Pork", "Shake n Bake", "Broccoli"), "bowl", effort = "EASY"),
        entry("xh07", "Rice; teriyaki chicken, asparagus", listOf("Rice", "Chicken", "Teriyaki sauce", "Asparagus"), "bowl", effort = "EASY"),
        entry("xh08", "Brown rice; pork and broccoli", listOf("Brown rice", "Pork", "Broccoli"), "bowl", effort = "EASY"),
        entry("xh09", "Rice; ground turkey with 7 spices", listOf("Rice", "Ground turkey", "7 spices", "Cucumber", "Salt"), "bowl", effort = "EASY"),
        entry("xh10", "Ground beef meatloaf with mashed potato", listOf("Ground beef", "Potato"), effort = "NORMAL"),
        entry("xh11", "Tandoori chicken breast with rice", listOf("Chicken breast", "Rice"), "bowl", effort = "NORMAL"),
        entry("xh12", "Ground pork with bulgur", listOf("Ground pork", "Bulgur"), "bowl", effort = "NORMAL"),
        entry("xh13", "Pasta; Brussels sprouts and bacon", listOf("Pasta", "Brussels sprouts", "Bacon"), "pasta", effort = "NORMAL"),
        entry("xh14", "Pasta; ground turkey", listOf("Pasta", "Ground turkey"), "pasta", effort = "EASY"),
        entry("xh15", "Ground turkey taco", listOf("Wraps", "Ground turkey", "Cheese", "Lettuce", "Tomato", "Salsa"), effort = "EASY"),
        entry("xh16", "Lasagna", listOf("Pasta", "Ground beef", "Red pasta sauce", "Cheese"), "pasta", effort = "NORMAL"),
        entry("xh17", "Homemade pizza", listOf("Pizza dough", "Tomato sauce", "Cheese"), effort = "NORMAL"),
        entry("xh18", "Chicken baguette sandwich", listOf("Baguette", "Chicken", "Lettuce", "Tomato", "Mayonnaise"), effort = "EASY"),
        entry("xh19", "Chipotle bowl; lentils", listOf("Rice", "Lentils", "Beans"), "bowl", needsBeano = true, effort = "EASY"),
        entry("xh20", "Shake n Bake pork and salad", listOf("Pork", "Shake n Bake") + SALAD_SIDE, "salad", effort = "EASY")
    )

    /** Exact servings & ingredient amounts from Sheet: Recipes (lines 2488–2501). */
    val EXACT_RECIPE_UPDATES: Map<String, Pair<Int, List<Ingredient>>> = mapOf(
        "s2" to (1 to listOf(
            Ingredient("Bread", 2.0, "slices", isStaple = false),
            Ingredient("Mayonnaise", 1.0, "tbsp", isStaple = false),
            Ingredient("Tomato", 2.0, "slices", isStaple = false),
            Ingredient("Lettuce", 2.0, "slices", isStaple = false),
            Ingredient("Bacon", 4.0, "slices", isStaple = false)
        )),
        "s13" to (8 to listOf(
            Ingredient("Greek yogurt", 1000.0, "ml", isStaple = false),
            Ingredient("Egg whites", 1000.0, "ml", isStaple = false),
            Ingredient("Cottage cheese", 1000.0, "ml", isStaple = false),
            Ingredient("Baking powder", 1.0, "tbsp", isStaple = true),
            Ingredient("Sugar", 1.0, "tbsp", isStaple = true),
            Ingredient("Salt", 1.0, "tbsp", isStaple = true),
            Ingredient("Cinnamon", 1.0, "tbsp", isStaple = true)
        ))
    )
}
