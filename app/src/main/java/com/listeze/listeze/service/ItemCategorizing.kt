package com.listeze.listeze.service

import com.listeze.listeze.domain.GroceryCategory

fun interface ItemCategorizing {
    fun suggestedCategory(itemName: String): GroceryCategory
}
