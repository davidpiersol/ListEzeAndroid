package com.listeze.listeze.domain

import java.util.Date
import java.util.UUID

data class ShoppingList(
    val id: UUID = UUID.randomUUID(),
    val name: String = "My List",
    val items: List<ShoppingItem> = emptyList(),
    val updatedAt: Date = Date(),
    val storeId: UUID? = null
)
