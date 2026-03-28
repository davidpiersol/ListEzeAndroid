package com.listeze.listeze.domain

import androidx.compose.ui.graphics.Color

enum class GroceryCategory(val rawValue: String) {
    Produce("Produce"),
    Dairy("Dairy"),
    Meat("Meat"),
    Bakery("Bakery"),
    Frozen("Frozen"),
    Pantry("Pantry"),
    Beverages("Beverages"),
    Household("Household"),
    Other("Other");

    companion object {
        val displayOrder: List<GroceryCategory> = listOf(
            Produce, Dairy, Meat, Bakery, Frozen, Pantry, Beverages, Household, Other
        )

        fun resolved(raw: String?): GroceryCategory {
            val t = raw?.trim().orEmpty()
            if (t.isEmpty()) return Other
            return entries.find { it.rawValue == t } ?: Other
        }
    }

    val displayName: String get() = rawValue

    val symbolName: String
        get() = when (this) {
            Produce -> "leaf"
            Dairy -> "water_drop"
            Meat -> "set_meal"
            Bakery -> "cake"
            Frozen -> "ac_unit"
            Pantry -> "kitchen"
            Beverages -> "local_cafe"
            Household -> "home"
            Other -> "grid_view"
        }

    val tint: Color
        get() = when (this) {
            Produce -> Color(0xFF2E7D32)
            Dairy -> Color(0xFF00838F)
            Meat -> Color(0xFFC62828)
            Bakery -> Color(0xFFEF6C00)
            Frozen -> Color(0xFF1565C0)
            Pantry -> Color(0xFF6D4C41)
            Beverages -> Color(0xFF6A1B9A)
            Household -> Color(0xFF3949AB)
            Other -> Color(0xFF757575)
        }
}

sealed class CategorySelectionMode {
    data object Automatic : CategorySelectionMode()
    data class Manual(val category: GroceryCategory) : CategorySelectionMode()
}
