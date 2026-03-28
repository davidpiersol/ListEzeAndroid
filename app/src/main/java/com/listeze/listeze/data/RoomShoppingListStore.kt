package com.listeze.listeze.data

import android.content.Context
import android.content.SharedPreferences
import com.listeze.listeze.data.db.AisleRow
import com.listeze.listeze.data.db.ListEzeDatabase
import com.listeze.listeze.data.db.ShoppingItemRow
import com.listeze.listeze.data.db.ShoppingListRow
import com.listeze.listeze.data.db.StoreRow
import com.listeze.listeze.domain.Aisle
import com.listeze.listeze.domain.AppState
import com.listeze.listeze.domain.SeedStoreDefinition
import com.listeze.listeze.domain.ShoppingItem
import com.listeze.listeze.domain.ShoppingList
import com.listeze.listeze.domain.Store
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Date
import java.util.UUID

class RoomShoppingListStore(
    private val db: ListEzeDatabase,
    private val prefs: SharedPreferences
) : ShoppingListStore {

    private val storeDao get() = db.storeDao()
    private val aisleDao get() = db.aisleDao()
    private val listDao get() = db.listDao()
    private val itemDao get() = db.itemDao()

    companion object {
        private const val PREFS_NAME = "com.listeze.listeze.prefs"
        private const val ACTIVE_STORE_KEY = "com.listeze.activeStoreId"
        private const val LEGACY_ACTIVE_KEY = "com.smartcart.activeStoreId"

        fun from(context: Context): RoomShoppingListStore {
            val db = ListEzeDatabase.build(context.applicationContext)
            val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            return RoomShoppingListStore(db, prefs)
        }
    }

    override suspend fun saveContext() {
        // Room commits per operation; no-op for API parity with Core Data.
    }

    override suspend fun loadState(): AppState = withContext(Dispatchers.IO) {
        val storeRows = storeDao.allStores()
        val stores = storeRows.mapNotNull { mapStore(it) }
        val listRows = listDao.allLists()
        val domainLists = listRows.map { row ->
            val itemRows = itemDao.itemsForList(row.id)
            ShoppingList(
                id = UUID.fromString(row.id),
                name = row.name,
                items = itemRows.mapNotNull { mapItemRow(it) },
                updatedAt = Date(row.updatedAt),
                storeId = row.storeId?.let { UUID.fromString(it) }
            )
        }
        val activeId = resolvedActiveStoreId(stores)
        AppState(
            lists = domainLists,
            stores = stores,
            selectedListId = domainLists.firstOrNull()?.id,
            activeStoreId = activeId
        )
    }

    override suspend fun createList(named: String): UUID = withContext(Dispatchers.IO) {
        val trimmed = named.trim()
        val finalName = if (trimmed.isEmpty()) "New List" else trimmed
        val id = UUID.randomUUID()
        val activeStoreId = currentActiveStoreId()
        val storeIdStr = activeStoreId?.takeIf { sid ->
            storeDao.storeById(sid.toString()) != null
        }?.toString()
        val now = System.currentTimeMillis()
        listDao.insertList(
            ShoppingListRow(
                id = id.toString(),
                name = finalName,
                updatedAt = now,
                storeId = storeIdStr
            )
        )
        id
    }

    override suspend fun renameList(id: UUID, to: String) = withContext(Dispatchers.IO) {
        val trimmed = to.trim()
        if (trimmed.isEmpty()) return@withContext
        val row = listDao.listById(id.toString()) ?: return@withContext
        listDao.updateList(row.copy(name = trimmed, updatedAt = System.currentTimeMillis()))
    }

    override suspend fun deleteList(id: UUID) = withContext(Dispatchers.IO) {
        listDao.deleteList(id.toString())
    }

    override suspend fun createStore(named: String): UUID = withContext(Dispatchers.IO) {
        val trimmed = named.trim()
        val finalName = if (trimmed.isEmpty()) "Store" else trimmed
        val id = UUID.randomUUID()
        storeDao.insertStore(
            StoreRow(
                id = id.toString(),
                name = finalName,
                isDefault = false,
                latitude = null,
                longitude = null,
                geofenceRadiusMeters = 150.0
            )
        )
        if (currentActiveStoreId() == null) {
            setActiveStore(id)
        }
        id
    }

    override suspend fun upsertSeedStores(seeds: List<SeedStoreDefinition>) = withContext(Dispatchers.IO) {
        if (seeds.isEmpty()) return@withContext
        val existing = storeDao.allStores()
        val byName = existing.associateBy { it.name.trim().lowercase() }.toMutableMap()
        var firstCreatedId: UUID? = null
        for (seed in seeds) {
            val key = seed.name.lowercase()
            val found = byName[key]
            if (found != null) {
                storeDao.updateStore(
                    found.copy(
                        latitude = seed.latitude,
                        longitude = seed.longitude,
                        geofenceRadiusMeters = seed.radiusMeters,
                        name = seed.name
                    )
                )
            } else {
                val id = UUID.randomUUID()
                val row = StoreRow(
                    id = id.toString(),
                    name = seed.name,
                    isDefault = false,
                    latitude = seed.latitude,
                    longitude = seed.longitude,
                    geofenceRadiusMeters = seed.radiusMeters
                )
                storeDao.insertStore(row)
                byName[key] = row
                if (firstCreatedId == null) firstCreatedId = id
            }
        }
        if (currentActiveStoreId() == null && firstCreatedId != null) {
            setActiveStore(firstCreatedId)
        }
    }

    override suspend fun deleteStore(id: UUID) = withContext(Dispatchers.IO) {
        val sid = id.toString()
        val deletedWasActive = currentActiveStoreId() == id
        storeDao.deleteStore(sid)
        if (deletedWasActive) {
            val replacement = storeDao.allStores().firstOrNull()?.id?.let(UUID::fromString)
            setActiveStore(replacement)
        }
    }

    override suspend fun setActiveStore(id: UUID?) = withContext(Dispatchers.IO) {
        if (id != null) {
            if (storeDao.storeById(id.toString()) == null) {
                throw StoreException.StoreNotFound(id)
            }
            prefs.edit()
                .putString(ACTIVE_STORE_KEY, id.toString())
                .remove(LEGACY_ACTIVE_KEY)
                .apply()
        } else {
            prefs.edit()
                .remove(ACTIVE_STORE_KEY)
                .remove(LEGACY_ACTIVE_KEY)
                .apply()
        }
        updateDefaultStoreFlag(id)
    }

    override suspend fun createAisle(storeId: UUID, name: String): UUID = withContext(Dispatchers.IO) {
        val sid = storeId.toString()
        if (storeDao.storeById(sid) == null) throw StoreException.StoreNotFound(storeId)
        val trimmed = name.trim()
        val finalName = if (trimmed.isEmpty()) "Aisle" else trimmed
        val existing = aisleDao.aislesForStore(sid)
        val next = existing.maxOfOrNull { it.orderIndex } ?: -1
        val id = UUID.randomUUID()
        aisleDao.insertAisle(
            AisleRow(
                id = id.toString(),
                storeId = sid,
                name = finalName,
                orderIndex = next + 1
            )
        )
        id
    }

    override suspend fun renameAisle(id: UUID, storeId: UUID, to: String) = withContext(Dispatchers.IO) {
        val trimmed = to.trim()
        if (trimmed.isEmpty()) return@withContext
        val row = aisleDao.aisle(id.toString(), storeId.toString()) ?: return@withContext
        aisleDao.updateAisle(row.copy(name = trimmed))
    }

    override suspend fun deleteAisle(id: UUID, storeId: UUID) = withContext(Dispatchers.IO) {
        val store = storeDao.storeById(storeId.toString()) ?: return@withContext
        if (aisleDao.aisle(id.toString(), storeId.toString()) == null) return@withContext
        aisleDao.deleteAisle(id.toString())
        normalizeAisleOrder(storeId.toString())
    }

    override suspend fun reorderAisles(storeId: UUID, orderedAisleIds: List<UUID>) =
        withContext(Dispatchers.IO) {
            val sid = storeId.toString()
            if (storeDao.storeById(sid) == null) throw StoreException.StoreNotFound(storeId)
            val aisles = aisleDao.aislesForStore(sid).sortedWith(
                compareBy<AisleRow> { it.orderIndex }.thenBy { it.name }
            )
            val lookup = aisles.associateBy { it.id }
            orderedAisleIds.forEachIndexed { idx, uuid ->
                lookup[uuid.toString()]?.let { row ->
                    aisleDao.setOrder(row.id, idx)
                }
            }
            var next = orderedAisleIds.size
            for (a in aisles) {
                if (orderedAisleIds.none { it.toString() == a.id }) {
                    aisleDao.setOrder(a.id, next)
                    next++
                }
            }
        }

    override suspend fun addItem(
        listId: UUID,
        name: String,
        quantity: Int,
        category: String?,
        categoryManualOverride: Boolean,
        aisleId: UUID?
    ) = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return@withContext
        if (listDao.listById(listId.toString()) == null) {
            throw StoreException.ListNotFound(listId)
        }
        val q = quantity.coerceIn(1, 99)
        val mo = ShoppingItemRow(
            id = UUID.randomUUID().toString(),
            listId = listId.toString(),
            name = trimmed,
            category = category,
            categoryManualOverride = categoryManualOverride,
            aisleId = aisleId?.toString()?.takeIf { resolveAisleRow(it) != null },
            quantity = q,
            isCompleted = false,
            createdAt = System.currentTimeMillis()
        )
        itemDao.insertItem(mo)
        bumpListUpdated(listId.toString())
    }

    override suspend fun updateItem(listId: UUID, item: ShoppingItem) = withContext(Dispatchers.IO) {
        val row = itemDao.item(listId.toString(), item.id.toString()) ?: return@withContext
        val aisleStr = item.aisleId?.toString()?.takeIf { resolveAisleRow(it) != null }
        itemDao.updateItem(
            row.copy(
                name = item.name.trim(),
                quantity = item.quantity.coerceIn(1, 99),
                category = item.category,
                categoryManualOverride = item.categoryManualOverride,
                aisleId = aisleStr,
                isCompleted = item.isCompleted
            )
        )
        bumpListUpdated(listId.toString())
    }

    override suspend fun deleteItems(listId: UUID, itemIds: Set<UUID>) = withContext(Dispatchers.IO) {
        val lid = listId.toString()
        if (listDao.listById(lid) == null) return@withContext
        for (iid in itemIds) {
            itemDao.deleteItem(lid, iid.toString())
        }
        bumpListUpdated(lid)
    }

    override suspend fun setItemCompleted(listId: UUID, itemId: UUID, isCompleted: Boolean) =
        withContext(Dispatchers.IO) {
            val row = itemDao.item(listId.toString(), itemId.toString()) ?: return@withContext
            itemDao.updateItem(row.copy(isCompleted = isCompleted))
            bumpListUpdated(listId.toString())
        }

    private suspend fun bumpListUpdated(listId: String) {
        val row = listDao.listById(listId) ?: return
        listDao.updateList(row.copy(updatedAt = System.currentTimeMillis()))
    }

    private suspend fun resolveAisleRow(aisleId: String): AisleRow? =
        aisleDao.allAisles().firstOrNull { it.id == aisleId }

    private suspend fun normalizeAisleOrder(storeId: String) {
        val sorted = aisleDao.aislesForStore(storeId).sortedWith(
            compareBy<AisleRow> { it.orderIndex }.thenBy { it.name }
        )
        sorted.forEachIndexed { idx, a ->
            aisleDao.setOrder(a.id, idx)
        }
    }

    private suspend fun updateDefaultStoreFlag(activeStoreId: UUID?) {
        storeDao.clearDefaultFlags()
        if (activeStoreId != null) {
            storeDao.setDefault(activeStoreId.toString())
        }
    }

    private fun currentActiveStoreId(): UUID? {
        prefs.getString(ACTIVE_STORE_KEY, null)?.let { UUID.fromString(it) }?.let { return it }
        val legacy = prefs.getString(LEGACY_ACTIVE_KEY, null) ?: return null
        val id = runCatching { UUID.fromString(legacy) }.getOrNull() ?: return null
        prefs.edit().putString(ACTIVE_STORE_KEY, legacy).remove(LEGACY_ACTIVE_KEY).apply()
        return id
    }

    private fun resolvedActiveStoreId(stores: List<Store>): UUID? {
        val configured = currentActiveStoreId()
        if (configured != null && stores.any { it.id == configured }) return configured
        return stores.firstOrNull { it.isDefault }?.id ?: stores.firstOrNull()?.id
    }

    private suspend fun mapStore(row: StoreRow): Store? {
        val aisles = aisleDao.aislesForStore(row.id).mapNotNull { mapAisle(it) }
        val radius = if (row.geofenceRadiusMeters > 0) row.geofenceRadiusMeters else 150.0
        return Store(
            id = UUID.fromString(row.id),
            name = row.name,
            isDefault = row.isDefault,
            latitude = row.latitude,
            longitude = row.longitude,
            geofenceRadiusMeters = radius,
            aisles = aisles
        )
    }

    private fun mapAisle(row: AisleRow): Aisle? =
        Aisle(
            id = UUID.fromString(row.id),
            name = row.name,
            orderIndex = row.orderIndex
        )

    private fun mapItemRow(row: ShoppingItemRow): ShoppingItem? =
        ShoppingItem(
            id = UUID.fromString(row.id),
            name = row.name,
            category = row.category,
            categoryManualOverride = row.categoryManualOverride,
            aisleId = row.aisleId?.let { UUID.fromString(it) },
            quantity = maxOf(1, row.quantity),
            isCompleted = row.isCompleted,
            createdAt = Date(row.createdAt)
        )
}
