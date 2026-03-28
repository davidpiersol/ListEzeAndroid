package com.listeze.listeze.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "stores")
data class StoreRow(
    @PrimaryKey val id: String,
    val name: String,
    val isDefault: Boolean,
    val latitude: Double?,
    val longitude: Double?,
    val geofenceRadiusMeters: Double
)

@Entity(
    tableName = "aisles",
    foreignKeys = [
        ForeignKey(
            entity = StoreRow::class,
            parentColumns = ["id"],
            childColumns = ["storeId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("storeId")]
)
data class AisleRow(
    @PrimaryKey val id: String,
    val storeId: String,
    val name: String,
    val orderIndex: Int
)

@Entity(
    tableName = "shopping_lists",
    foreignKeys = [
        ForeignKey(
            entity = StoreRow::class,
            parentColumns = ["id"],
            childColumns = ["storeId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("storeId")]
)
data class ShoppingListRow(
    @PrimaryKey val id: String,
    val name: String,
    val updatedAt: Long,
    val storeId: String?
)

@Entity(
    tableName = "shopping_items",
    foreignKeys = [
        ForeignKey(
            entity = ShoppingListRow::class,
            parentColumns = ["id"],
            childColumns = ["listId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = AisleRow::class,
            parentColumns = ["id"],
            childColumns = ["aisleId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("listId"), Index("aisleId")]
)
data class ShoppingItemRow(
    @PrimaryKey val id: String,
    val listId: String,
    val name: String,
    val category: String?,
    val categoryManualOverride: Boolean,
    val aisleId: String?,
    val quantity: Int,
    val isCompleted: Boolean,
    val createdAt: Long
)
