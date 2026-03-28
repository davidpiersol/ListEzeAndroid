package com.listeze.listeze.domain

import java.util.UUID

data class ListDisplaySection(
    val kind: Kind,
    val title: String,
    val items: List<ShoppingItem>,
    val sortKey: Int
) {
    sealed class Kind {
        data class AisleSection(val id: UUID) : Kind()
        data class CategorySection(val category: GroceryCategory) : Kind()
    }

    val id: String
        get() = when (val k = kind) {
            is Kind.AisleSection -> "aisle-${k.id}"
            is Kind.CategorySection -> "cat-${k.category.rawValue}"
        }
}

object ListSectionBuilder {
    fun sectionsForList(list: ShoppingList, activeStore: Store?): List<ListDisplaySection> {
        val aisleById = (activeStore?.aisles ?: emptyList()).associateBy { it.id }

        val sortedItems = list.items.sortedWith(
            compareBy<ShoppingItem> { item ->
                item.aisleId?.let { aisleById[it]?.orderIndex } ?: Int.MAX_VALUE
            }
                .thenBy { item ->
                    val cat = GroceryCategory.resolved(item.category)
                    GroceryCategory.displayOrder.indexOf(cat).takeIf { it >= 0 } ?: Int.MAX_VALUE
                }
                .thenBy { it.isCompleted }
                .thenBy { it.createdAt.time }
        )

        val aisleBuckets = mutableMapOf<UUID, MutableList<ShoppingItem>>()
        val categoryBuckets = mutableMapOf<GroceryCategory, MutableList<ShoppingItem>>()
        for (item in sortedItems) {
            val aid = item.aisleId
            if (aid != null && aisleById.containsKey(aid)) {
                aisleBuckets.getOrPut(aid) { mutableListOf() }.add(item)
            } else {
                val cat = GroceryCategory.resolved(item.category)
                categoryBuckets.getOrPut(cat) { mutableListOf() }.add(item)
            }
        }

        val sections = mutableListOf<ListDisplaySection>()
        activeStore?.aislesByOrder?.forEach { aisle ->
            val bucket = aisleBuckets[aisle.id] ?: return@forEach
            if (bucket.isEmpty()) return@forEach
            sections.add(
                ListDisplaySection(
                    kind = ListDisplaySection.Kind.AisleSection(aisle.id),
                    title = aisle.name,
                    items = bucket,
                    sortKey = aisle.orderIndex
                )
            )
        }
        for (cat in GroceryCategory.displayOrder) {
            val bucket = categoryBuckets[cat] ?: continue
            if (bucket.isEmpty()) continue
            sections.add(
                ListDisplaySection(
                    kind = ListDisplaySection.Kind.CategorySection(cat),
                    title = cat.displayName,
                    items = bucket,
                    sortKey = 10_000 + GroceryCategory.displayOrder.indexOf(cat)
                )
            )
        }
        return sections.sortedBy { it.sortKey }
    }
}
