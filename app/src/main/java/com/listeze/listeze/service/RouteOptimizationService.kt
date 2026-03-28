package com.listeze.listeze.service

import com.listeze.listeze.domain.Aisle
import com.listeze.listeze.domain.ShoppingItem
import java.util.UUID

fun interface RouteOptimizing {
    fun buildRoute(items: List<ShoppingItem>, aisles: List<Aisle>): OptimizedRoute
}

data class OptimizedRoute(val stops: List<RouteStop>) {
    data class RouteStop(
        val kind: Kind,
        val items: List<ShoppingItem>,
        val orderIndex: Int
    ) {
        sealed class Kind {
            data class AisleStop(val aisle: Aisle) : Kind()
            data object Unassigned : Kind()
        }

        val id: String
            get() = when (val k = kind) {
                is Kind.AisleStop -> "aisle-${k.aisle.id}"
                is Kind.Unassigned -> "unassigned"
            }

        val title: String
            get() = when (val k = kind) {
                is Kind.AisleStop -> k.aisle.name
                is Kind.Unassigned -> "Unassigned"
            }

        val isUnassigned: Boolean
            get() = kind is Kind.Unassigned
    }

    val totalItems: Int get() = stops.sumOf { it.items.size }
    val completedItems: Int get() = stops.sumOf { s -> s.items.count { it.isCompleted } }
}

class RouteOptimizationService : RouteOptimizing {

    override fun buildRoute(items: List<ShoppingItem>, aisles: List<Aisle>): OptimizedRoute {
        if (items.isEmpty()) return OptimizedRoute(emptyList())

        val aisleById = aisles.associateBy { it.id }
        val sortedAisles = aisles.sortedWith(
            compareBy<Aisle> { it.orderIndex }
                .thenBy { it.name.lowercase() }
        )

        val itemBucketsByAisle = mutableMapOf<UUID, MutableList<ShoppingItem>>()
        val unassigned = mutableListOf<ShoppingItem>()

        for (item in items) {
            val aid = item.aisleId
            if (aid != null && aisleById.containsKey(aid)) {
                itemBucketsByAisle.getOrPut(aid) { mutableListOf() }.add(item)
            } else {
                unassigned.add(item)
            }
        }

        val stops = mutableListOf<OptimizedRoute.RouteStop>()
        for (aisle in sortedAisles) {
            val aisleItems = itemBucketsByAisle[aisle.id] ?: continue
            if (aisleItems.isEmpty()) continue
            aisleItems.sortWith(itemSort)
            stops.add(
                OptimizedRoute.RouteStop(
                    kind = OptimizedRoute.RouteStop.Kind.AisleStop(aisle),
                    items = aisleItems.toList(),
                    orderIndex = aisle.orderIndex
                )
            )
        }

        if (unassigned.isNotEmpty()) {
            unassigned.sortWith(itemSort)
            stops.add(
                OptimizedRoute.RouteStop(
                    kind = OptimizedRoute.RouteStop.Kind.Unassigned,
                    items = unassigned.toList(),
                    orderIndex = Int.MAX_VALUE
                )
            )
        }

        return OptimizedRoute(stops)
    }

    private val itemSort: Comparator<ShoppingItem> = Comparator { lhs, rhs ->
        when {
            lhs.isCompleted != rhs.isCompleted -> if (!lhs.isCompleted) -1 else 1
            else -> lhs.createdAt.compareTo(rhs.createdAt)
        }
    }
}
