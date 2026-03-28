package com.listeze.listeze.domain

import java.util.Date
import java.util.UUID

data class ShoppingItem(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val category: String? = null,
    val categoryManualOverride: Boolean = false,
    val aisleId: UUID? = null,
    val quantity: Int = 1,
    val isCompleted: Boolean = false,
    val createdAt: Date = Date()
) {
    init {
        require(quantity >= 1) { "quantity must be >= 1" }
    }
}
