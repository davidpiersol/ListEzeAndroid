package com.listeze.listeze.ui

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.listeze.listeze.data.RoomShoppingListStore
import com.listeze.listeze.data.ShoppingListStore

class ListEzeViewModelFactory(
    private val application: Application,
    private val store: ShoppingListStore? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ListEzeViewModel::class.java)) {
            val s = store ?: RoomShoppingListStore.from(application)
            return ListEzeViewModel(application, s) as T
        }
        throw IllegalArgumentException("Unknown ViewModel $modelClass")
    }
}
