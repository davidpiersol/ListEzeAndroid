package com.listeze.listeze.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.listeze.listeze.data.RoomShoppingListStore
import com.listeze.listeze.data.ShoppingListStore
import com.listeze.listeze.domain.AppState
import com.listeze.listeze.domain.CategorySelectionMode
import com.listeze.listeze.domain.GroceryCategory
import com.listeze.listeze.domain.ListDisplaySection
import com.listeze.listeze.domain.ListSectionBuilder
import com.listeze.listeze.domain.ShoppingItem
import com.listeze.listeze.domain.ShoppingList
import com.listeze.listeze.domain.Store
import com.listeze.listeze.domain.StoreSeedCatalog
import com.listeze.listeze.service.ItemCategorizing
import com.listeze.listeze.service.OptimizedRoute
import com.listeze.listeze.service.RouteOptimizing
import com.listeze.listeze.service.RouteOptimizationService
import com.listeze.listeze.service.RuleBasedCategorizationService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.UUID

enum class ShoppingListDisplayMode {
    Standard,
    OptimizedRoute
}

class ListEzeViewModel(
    application: Application,
    private val store: ShoppingListStore = RoomShoppingListStore.from(application),
    val categorization: ItemCategorizing = RuleBasedCategorizationService(),
    private val routeOptimizer: RouteOptimizing = RouteOptimizationService()
) : AndroidViewModel(application) {

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    private val _lastErrorMessage = MutableStateFlow<String?>(null)
    val lastErrorMessage: StateFlow<String?> = _lastErrorMessage.asStateFlow()

    private val _preferredListDisplayMode = MutableStateFlow(ShoppingListDisplayMode.Standard)
    val preferredListDisplayMode: StateFlow<ShoppingListDisplayMode> = _preferredListDisplayMode.asStateFlow()

    private val _shoppingModeStoreId = MutableStateFlow<UUID?>(null)
    val shoppingModeStoreId: StateFlow<UUID?> = _shoppingModeStoreId.asStateFlow()

    private var routeCache: MutableMap<UUID, OptimizedRoute> = mutableMapOf()

    init {
        viewModelScope.launch { runCatching { loadAndApplyState() } }
    }

    val listsForHome: List<ShoppingList>
        get() = _state.value.listsSortedForDisplay

    val storesForDisplay: List<Store>
        get() = _state.value.storesSortedByName

    val activeStore: Store?
        get() {
            val id = _state.value.activeStoreId ?: return null
            return _state.value.stores.firstOrNull { it.id == id }
        }

    fun list(id: UUID): ShoppingList? = _state.value.lists.firstOrNull { it.id == id }

    fun runInitialHydration() {
        viewModelScope.launch {
            try {
                val st = store.loadState()
                if (st.lists.isEmpty()) {
                    store.createList("My List")
                }
                store.upsertSeedStores(StoreSeedCatalog.albuquerqueMVP)
                loadAndApplyState()
            } catch (e: Exception) {
                _lastErrorMessage.value = e.message
            }
        }
    }

    fun createList(named: String, onCreated: (UUID) -> Unit = {}) {
        viewModelScope.launch {
            try {
                val id = store.createList(named)
                loadAndApplyState()
                onCreated(id)
            } catch (e: Exception) {
                _lastErrorMessage.value = e.message
            }
        }
    }

    fun renameList(id: UUID, to: String) {
        perform { store.renameList(id, to) }
    }

    fun deleteListsAt(indices: List<Int>) {
        val ordered = listsForHome
        perform {
            indices.sortedDescending().forEach { idx ->
                if (idx in ordered.indices) store.deleteList(ordered[idx].id)
            }
        }
    }

    fun deleteList(id: UUID) {
        perform { store.deleteList(id) }
    }

    fun createStore(named: String) {
        perform {
            val id = store.createStore(named)
            store.setActiveStore(id)
        }
    }

    fun deleteStoresAt(indices: List<Int>) {
        val stores = storesForDisplay
        perform {
            indices.sortedDescending().forEach { idx ->
                if (idx in stores.indices) store.deleteStore(stores[idx].id)
            }
        }
    }

    fun setActiveStore(id: UUID?) {
        perform { store.setActiveStore(id) }
    }

    fun activateShoppingMode(forStore: Store) {
        viewModelScope.launch {
            try {
                store.setActiveStore(forStore.id)
                _preferredListDisplayMode.value = ShoppingListDisplayMode.OptimizedRoute
                _shoppingModeStoreId.value = forStore.id
                loadAndApplyState()
            } catch (e: Exception) {
                _lastErrorMessage.value = e.message
            }
        }
    }

    fun deactivateShoppingMode() {
        _shoppingModeStoreId.value = null
    }

    fun onGeofenceExit(storeId: UUID?) {
        if (storeId != null && storeId == _shoppingModeStoreId.value) {
            deactivateShoppingMode()
        }
    }

    val shoppingModeStoreName: String?
        get() {
            val id = _shoppingModeStoreId.value ?: return null
            return _state.value.stores.firstOrNull { it.id == id }?.name
        }

    fun setPreferredDisplayMode(mode: ShoppingListDisplayMode) {
        _preferredListDisplayMode.value = mode
    }

    fun clearError() {
        _lastErrorMessage.value = null
    }

    fun createAisle(storeId: UUID, name: String) {
        perform { store.createAisle(storeId, name) }
    }

    fun renameAisle(storeId: UUID, aisleId: UUID, to: String) {
        perform { store.renameAisle(aisleId, storeId, to) }
    }

    fun deleteAislesAt(indices: List<Int>, storeId: UUID) {
        val storeModel = _state.value.stores.firstOrNull { it.id == storeId } ?: return
        val ordered = storeModel.aislesByOrder
        perform {
            indices.sortedDescending().forEach { idx ->
                if (idx in ordered.indices) {
                    store.deleteAisle(ordered[idx].id, storeId)
                }
            }
        }
    }

    fun moveAisle(storeId: UUID, fromIndex: Int, toIndex: Int) {
        val storeModel = _state.value.stores.firstOrNull { it.id == storeId } ?: return
        val ordered = storeModel.aislesByOrder.toMutableList()
        if (fromIndex !in ordered.indices || toIndex !in ordered.indices) return
        val item = ordered.removeAt(fromIndex)
        ordered.add(toIndex, item)
        val ids = ordered.map { it.id }
        perform { store.reorderAisles(storeId, ids) }
    }

    fun addItem(
        listId: UUID,
        name: String,
        quantity: Int,
        categoryMode: CategorySelectionMode,
        aisleId: UUID?
    ) {
        val category: String?
        val manual: Boolean
        when (categoryMode) {
            is CategorySelectionMode.Automatic -> {
                category = categorization.suggestedCategory(name).rawValue
                manual = false
            }
            is CategorySelectionMode.Manual -> {
                category = categoryMode.category.rawValue
                manual = true
            }
        }
        perform {
            store.addItem(listId, name, quantity, category, manual, aisleId)
        }
    }

    fun deleteItemsAt(indices: List<Int>, fromItems: List<ShoppingItem>, listId: UUID) {
        val ids = indices.mapNotNull { idx -> fromItems.getOrNull(idx)?.id }.toSet()
        perform { store.deleteItems(listId, ids) }
    }

    fun deleteShoppingItem(listId: UUID, itemId: UUID) {
        perform { store.deleteItems(listId, setOf(itemId)) }
    }

    fun toggleCompleted(listId: UUID, item: ShoppingItem) {
        perform {
            store.setItemCompleted(listId, item.id, !item.isCompleted)
        }
    }

    fun updateItem(listId: UUID, item: ShoppingItem) {
        perform { store.updateItem(listId, item) }
    }

    fun sectionsForList(list: ShoppingList): List<ListDisplaySection> =
        ListSectionBuilder.sectionsForList(list, activeStore)

    fun suggestedAisleId(category: GroceryCategory, store: Store?): UUID? {
        if (store == null) return null
        val target = category.displayName.lowercase()
        return store.aislesByOrder.firstOrNull { aisle ->
            val name = aisle.name.lowercase()
            name.contains(target) || target.contains(name)
        }?.id
    }

    fun optimizedRouteFor(list: ShoppingList): OptimizedRoute {
        routeCache[list.id]?.let { return it }
        val route = routeOptimizer.buildRoute(list.items, activeStore?.aislesByOrder ?: emptyList())
        routeCache[list.id] = route
        return route
    }

    fun refresh() {
        viewModelScope.launch {
            try {
                loadAndApplyState()
            } catch (e: Exception) {
                _lastErrorMessage.value = e.message
            }
        }
    }

    private suspend fun loadAndApplyState() {
        val newState = store.loadState()
        _state.value = newState
        val sm = _shoppingModeStoreId.value
        if (sm != null && newState.stores.none { it.id == sm }) {
            _shoppingModeStoreId.value = null
        }
        routeCache = mutableMapOf()
    }

    private fun perform(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                loadAndApplyState()
            } catch (e: Exception) {
                _lastErrorMessage.value = e.message
            }
        }
    }
}
