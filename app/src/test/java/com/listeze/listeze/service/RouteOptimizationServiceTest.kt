package com.listeze.listeze.service

import com.listeze.listeze.domain.Aisle
import com.listeze.listeze.domain.ShoppingItem
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.UUID

class RouteOptimizationServiceTest {
    private val sut = RouteOptimizationService()

    @Test
    fun buildRouteOrdersStopsByAisleOrderIndexAndAppendsUnassigned() {
        val produce = Aisle(UUID.randomUUID(), "Produce", 0)
        val dairy = Aisle(UUID.randomUUID(), "Dairy", 1)
        val freezer = Aisle(UUID.randomUUID(), "Frozen", 2)
        val items = listOf(
            ShoppingItem(name = "Ice Cream", aisleId = freezer.id),
            ShoppingItem(name = "Milk", aisleId = dairy.id),
            ShoppingItem(name = "Bananas", aisleId = produce.id),
            ShoppingItem(name = "Mystery item", aisleId = null)
        )
        val route = sut.buildRoute(items, listOf(freezer, dairy, produce))
        assertEquals(listOf("Produce", "Dairy", "Frozen", "Unassigned"), route.stops.map { it.title })
        assertEquals(4, route.totalItems)
    }

    @Test
    fun buildRouteDeduplicatesAislesIntoSingleStop() {
        val pantry = Aisle(UUID.randomUUID(), "Pantry", 3)
        val items = listOf(
            ShoppingItem(name = "Pasta", aisleId = pantry.id),
            ShoppingItem(name = "Olive oil", aisleId = pantry.id),
            ShoppingItem(name = "Rice", aisleId = pantry.id)
        )
        val route = sut.buildRoute(items, listOf(pantry))
        assertEquals(1, route.stops.size)
        assertEquals("Pantry", route.stops.first().title)
        assertEquals(3, route.stops.first().items.size)
    }
}
