package com.listeze.listeze.domain

import java.util.UUID

data class AppState(
    val lists: List<ShoppingList> = emptyList(),
    val stores: List<Store> = emptyList(),
    val selectedListId: UUID? = null,
    val activeStoreId: UUID? = null
) {
    val listsSortedForDisplay: List<ShoppingList>
        get() = lists.sortedByDescending { it.updatedAt.time }

    val storesSortedByName: List<Store>
        get() = stores.sortedBy { it.name.lowercase() }
}
