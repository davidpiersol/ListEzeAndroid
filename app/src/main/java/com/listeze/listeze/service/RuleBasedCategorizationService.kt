package com.listeze.listeze.service

import com.listeze.listeze.domain.GroceryCategory

/**
 * Port of iOS `RuleBasedCategorizationService` — same phrase priority, rule order, and keyword sets.
 */
class RuleBasedCategorizationService : ItemCategorizing {

    override fun suggestedCategory(itemName: String): GroceryCategory {
        val normalized = normalize(itemName)
        if (normalized.isEmpty()) return GroceryCategory.Other

        for ((phrase, category) in priorityPhrasesLongestFirst) {
            if (normalized.contains(phrase)) return category
        }

        for (category in ruleEvaluationOrder) {
            if (category == GroceryCategory.Other) continue
            val keywords = keywordRules[category] ?: continue
            if (keywords.any { matchesKeyword(normalized, it) }) return category
        }

        produceWordHintsMatch(normalized)?.let { return it }

        return GroceryCategory.Other
    }

    private fun matchesKeyword(normalized: String, keyword: String): Boolean {
        if (keyword.isEmpty()) return false
        return if (keyword.length <= 3) wholeWordMatch(normalized, keyword)
        else normalized.contains(keyword)
    }

    private fun wholeWordMatch(normalized: String, word: String): Boolean {
        val parts = normalized.split(Regex("[^a-zA-Z0-9]+")).filter { it.isNotEmpty() }
        return parts.any { it.equals(word, ignoreCase = true) }
    }

    private fun normalize(name: String): String =
        name.lowercase().trim()

    private fun produceWordHintsMatch(normalized: String): GroceryCategory? {
        for (h in produceHints) {
            if (h.contains(" ")) {
                if (normalized.contains(h)) return GroceryCategory.Produce
            } else if (wholeWordMatch(normalized, h)) {
                return GroceryCategory.Produce
            }
        }
        return null
    }

    companion object {
        private val ruleEvaluationOrder: List<GroceryCategory> = listOf(
            GroceryCategory.Produce,
            GroceryCategory.Frozen,
            GroceryCategory.Dairy,
            GroceryCategory.Meat,
            GroceryCategory.Bakery,
            GroceryCategory.Pantry,
            GroceryCategory.Beverages,
            GroceryCategory.Household
        )

        private val priorityPhrasesLongestFirst: List<Pair<String, GroceryCategory>> = listOf(
            "frozen whipped topping" to GroceryCategory.Frozen,
            "ice cream" to GroceryCategory.Frozen,
            "icecream" to GroceryCategory.Frozen,
            "frozen yogurt" to GroceryCategory.Frozen,
            "frozen yoghurt" to GroceryCategory.Frozen,
            "frozen pizza" to GroceryCategory.Frozen,
            "frozen meal" to GroceryCategory.Frozen,
            "frozen vegetables" to GroceryCategory.Frozen,
            "frozen veg" to GroceryCategory.Frozen,
            "frozen fruit" to GroceryCategory.Frozen,
            "frozen berries" to GroceryCategory.Frozen,
            "tv dinner" to GroceryCategory.Frozen,
            "frozen dinner" to GroceryCategory.Frozen,
            "gelato" to GroceryCategory.Frozen,
            "sorbet" to GroceryCategory.Frozen,
            "popsicle" to GroceryCategory.Frozen,
            "ice pop" to GroceryCategory.Frozen,
            "ice lolly" to GroceryCategory.Frozen,
            "frozen waffle" to GroceryCategory.Frozen,
            "frozen fries" to GroceryCategory.Frozen,
            "frozen chips" to GroceryCategory.Frozen,
            "perogies" to GroceryCategory.Frozen,
            "perogy" to GroceryCategory.Frozen,
            "frozen burrito" to GroceryCategory.Frozen,
            "sour cream" to GroceryCategory.Dairy,
            "heavy cream" to GroceryCategory.Dairy,
            "whipping cream" to GroceryCategory.Dairy,
            "double cream" to GroceryCategory.Dairy,
            "clotted cream" to GroceryCategory.Dairy,
            "cream cheese" to GroceryCategory.Dairy,
            "creamer" to GroceryCategory.Dairy,
            "coffee creamer" to GroceryCategory.Dairy,
            "half and half" to GroceryCategory.Dairy,
            "buttermilk" to GroceryCategory.Dairy
        ).sortedByDescending { it.first.length }

        private val produceHints: List<String> = listOf(
            "cherries", "cherry", "strawberries", "strawberry", "raspberries", "raspberry",
            "blueberries", "blueberry", "blackberries", "blackberry", "cranberries", "cranberry",
            "currants", "currant", "gooseberries", "gooseberry", "kiwi", "kiwis",
            "apricots", "apricot", "nectarines", "nectarine", "plums", "plum", "figs", "fig",
            "dates", "date", "pomegranate", "pomegranates", "clementines", "clementine",
            "tangerines", "tangerine", "mandarins", "mandarin", "grapefruit", "grapefruits",
            "cantaloupe", "honeydew", "papaya", "papayas", "dragonfruit", "passion fruit",
            "plantains", "plantain", "rhubarb", "kale", "chard", "arugula", "rocket",
            "bok choy", "scallions", "shallots", "leeks", "radishes", "radish", "turnips", "beets",
            "jicama", "edamame", "snap peas", "snow peas", "green beans", "brussels sprouts"
        )

        private val keywordRules: Map<GroceryCategory, List<String>> = mapOf(
            GroceryCategory.Produce to listOf(
                "apple", "banana", "bananas", "orange", "oranges", "berry", "berries", "grape", "grapes",
                "lettuce", "spinach", "kale", "carrot", "carrots", "onion", "onions", "tomato", "tomatoes",
                "potato", "potatoes", "broccoli", "pepper", "peppers", "bell pepper", "cucumber", "cucumbers",
                "avocado", "avocados", "mushroom", "mushrooms", "lime", "limes", "lemon", "lemons",
                "melon", "watermelon", "pineapple", "pineapples", "mango", "mangoes", "pear", "pears",
                "peach", "peaches", "plum", "plums", "cherry", "cherries",
                "salad", "herb", "herbs", "cilantro", "parsley", "basil", "garlic", "ginger",
                "zucchini", "squash", "corn", "celery", "asparagus", "cabbage", "cauliflower",
                "fruit", "vegetable", "vegetables", "greens", "organic greens",
                "apples", "clementine", "mandarin", "grapefruit"
            ),
            GroceryCategory.Frozen to listOf(
                "frozen", "freezer", "gelato", "sorbet", "popsicle",
                "waffle", "waffles", "fries", "french fries", "hash browns", "tater tots",
                "pizza", "burrito", "burritos", "spring roll", "egg roll", "dumpling", "dumplings",
                "perogy", "perogies", "frozen peas", "frozen corn"
            ),
            GroceryCategory.Dairy to listOf(
                "milk", "cheese", "yogurt", "yoghurt", "butter", "cottage", "ricotta",
                "mozzarella", "cheddar", "parmesan", "feta", "kefir",
                "egg", "eggs", "half and half"
            ),
            GroceryCategory.Meat to listOf(
                "chicken", "beef", "pork", "turkey", "lamb", "steak", "bacon", "sausage", "ham",
                "salmon", "tuna", "fish", "cod", "tilapia", "shrimp", "seafood", "scallop", "scallops",
                "ground beef", "ribs", "wing", "wings", "drumstick", "cutlet", "prosciutto",
                "hot dog", "bratwurst", "chorizo", "pepperoni"
            ),
            GroceryCategory.Bakery to listOf(
                "bread", "bagel", "bagels", "muffin", "muffins", "croissant", "croissants", "roll", "rolls",
                "bun", "buns", "cake", "donut", "doughnut", "donuts", "pastry", "pastries",
                "tortilla", "tortillas", "pita", "naan", "biscuit", "biscuits", "sourdough", "baguette",
                "cupcake", "brownie", "brownies", "cookie", "cookies", "pie", "pies"
            ),
            GroceryCategory.Pantry to listOf(
                "rice", "pasta", "noodle", "noodles", "cereal", "oat", "oats", "flour", "sugar", "salt", "spice",
                "spices", "oil", "olive oil", "vinegar", "sauce", "soup", "broth", "stock", "bean", "beans",
                "lentil", "lentils", "can ", " canned", "honey", "jam", "jelly", "peanut butter",
                "cracker", "crackers", "chip", "chips", "snack", "nuts", "almond", "walnut",
                "quinoa", "couscous", "barley"
            ),
            GroceryCategory.Beverages to listOf(
                "water", "juice", "soda", "pop", "cola", "coffee", "tea", "beer", "wine", "kombucha",
                "energy drink", "sparkling", "smoothie", "lemonade", "iced tea", "sports drink",
                "seltzer", "tonic", "mixer"
            ),
            GroceryCategory.Household to listOf(
                "soap", "detergent", "paper towel", "tissue", "toilet paper", "trash bag", "trash bags",
                "cleaner", "sponge", "bleach", "battery", "batteries", "light bulb", "foil", "wrap",
                "ziploc", "plastic bag", "garbage", "lysol", "disinfectant"
            )
        )
    }
}
