package com.listeze.listeze.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StoreRow::class,
        AisleRow::class,
        ShoppingListRow::class,
        ShoppingItemRow::class
    ],
    version = 1,
    exportSchema = false
)
abstract class ListEzeDatabase : RoomDatabase() {
    abstract fun storeDao(): StoreDao
    abstract fun aisleDao(): AisleDao
    abstract fun listDao(): ShoppingListDao
    abstract fun itemDao(): ShoppingItemDao

    companion object {
        fun build(context: Context): ListEzeDatabase =
            Room.databaseBuilder(context, ListEzeDatabase::class.java, "list_eze.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
