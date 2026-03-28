package com.listeze.listeze.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update

@Dao
interface StoreDao {
    @Query("SELECT * FROM stores")
    suspend fun allStores(): List<StoreRow>

    @Query("SELECT * FROM stores WHERE id = :id LIMIT 1")
    suspend fun storeById(id: String): StoreRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStore(row: StoreRow)

    @Update
    suspend fun updateStore(row: StoreRow)

    @Query("DELETE FROM stores WHERE id = :id")
    suspend fun deleteStore(id: String)

    @Query("UPDATE stores SET isDefault = 0")
    suspend fun clearDefaultFlags()

    @Query("UPDATE stores SET isDefault = 1 WHERE id = :id")
    suspend fun setDefault(id: String)
}

@Dao
interface AisleDao {
    @Query("SELECT * FROM aisles WHERE storeId = :storeId")
    suspend fun aislesForStore(storeId: String): List<AisleRow>

    @Query("SELECT * FROM aisles")
    suspend fun allAisles(): List<AisleRow>

    @Query("SELECT * FROM aisles WHERE id = :id AND storeId = :storeId LIMIT 1")
    suspend fun aisle(id: String, storeId: String): AisleRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAisle(row: AisleRow)

    @Update
    suspend fun updateAisle(row: AisleRow)

    @Query("DELETE FROM aisles WHERE id = :id")
    suspend fun deleteAisle(id: String)

    @Query("UPDATE aisles SET orderIndex = :ord WHERE id = :id")
    suspend fun setOrder(id: String, ord: Int)
}

@Dao
interface ShoppingListDao {
    @Query("SELECT * FROM shopping_lists ORDER BY updatedAt DESC")
    suspend fun allLists(): List<ShoppingListRow>

    @Query("SELECT * FROM shopping_lists WHERE id = :id LIMIT 1")
    suspend fun listById(id: String): ShoppingListRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertList(row: ShoppingListRow)

    @Update
    suspend fun updateList(row: ShoppingListRow)

    @Query("DELETE FROM shopping_lists WHERE id = :id")
    suspend fun deleteList(id: String)

    @Query("SELECT COUNT(*) FROM shopping_lists")
    suspend fun countLists(): Int
}

@Dao
interface ShoppingItemDao {
    @Query("SELECT * FROM shopping_items WHERE listId = :listId")
    suspend fun itemsForList(listId: String): List<ShoppingItemRow>

    @Query("SELECT * FROM shopping_items")
    suspend fun allItems(): List<ShoppingItemRow>

    @Query(
        "SELECT * FROM shopping_items WHERE listId = :listId AND id = :itemId LIMIT 1"
    )
    suspend fun item(listId: String, itemId: String): ShoppingItemRow?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(row: ShoppingItemRow)

    @Update
    suspend fun updateItem(row: ShoppingItemRow)

    @Query("DELETE FROM shopping_items WHERE id = :id AND listId = :listId")
    suspend fun deleteItem(listId: String, id: String)
}
