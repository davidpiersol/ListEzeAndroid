package com.listeze.listeze.domain

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class ListSectionBuilderTest {

    @Test
    fun sectionsUseAisleOrderThenCategoryFallback() {
        val storeId = UUID.randomUUID()
        val produceAisle = Aisle(UUID.randomUUID(), "Produce", 0)
        val frozenAisle = Aisle(UUID.randomUUID(), "Frozen", 1)
        val store = Store(
            id = storeId,
            name = "Market",
            aisles = listOf(produceAisle, frozenAisle)
        )
        val list = ShoppingList(
            name = "Trip",
            items = listOf(
                ShoppingItem(name = "Apple", category = GroceryCategory.Produce.rawValue, aisleId = produceAisle.id),
                ShoppingItem(name = "Ice cream", category = GroceryCategory.Frozen.rawValue, aisleId = frozenAisle.id),
                ShoppingItem(name = "Milk", category = GroceryCategory.Dairy.rawValue, aisleId = null),
                ShoppingItem(name = "Rice", category = GroceryCategory.Pantry.rawValue, aisleId = null)
            )
        )
        val sections = ListSectionBuilder.sectionsForList(list, store)
        assertEquals(listOf("Produce", "Frozen", "Dairy", "Pantry"), sections.map { it.title })
    }
}
