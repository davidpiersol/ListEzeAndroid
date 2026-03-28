package com.listeze.listeze.data

import com.listeze.listeze.domain.AppState
import com.listeze.listeze.domain.SeedStoreDefinition
import com.listeze.listeze.domain.ShoppingItem
import java.util.UUID

interface ShoppingListStore {
    suspend fun loadState(): AppState
    suspend fun saveContext()

    suspend fun createList(named: String): UUID
    suspend fun renameList(id: UUID, to: String)
    suspend fun deleteList(id: UUID)

    suspend fun createStore(named: String): UUID
    suspend fun upsertSeedStores(seeds: List<SeedStoreDefinition>)
    suspend fun deleteStore(id: UUID)
    suspend fun setActiveStore(id: UUID?)

    suspend fun createAisle(storeId: UUID, name: String): UUID
    suspend fun renameAisle(id: UUID, storeId: UUID, to: String)
    suspend fun deleteAisle(id: UUID, storeId: UUID)
    suspend fun reorderAisles(storeId: UUID, orderedAisleIds: List<UUID>)

    suspend fun addItem(
        listId: UUID,
        name: String,
        quantity: Int,
        category: String?,
        categoryManualOverride: Boolean,
        aisleId: UUID?
    )

    suspend fun updateItem(listId: UUID, item: ShoppingItem)
    suspend fun deleteItems(listId: UUID, itemIds: Set<UUID>)
    suspend fun setItemCompleted(listId: UUID, itemId: UUID, isCompleted: Boolean)
}

sealed class StoreException(message: String) : Exception(message) {
    class ListNotFound(id: UUID) : StoreException("Could not find list ${id} in the database.")
    class StoreNotFound(id: UUID) : StoreException("Could not find store ${id} in the database.")
}
