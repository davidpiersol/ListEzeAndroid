package com.listeze.listeze.data

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.listeze.listeze.data.db.ListEzeDatabase
import com.listeze.listeze.domain.GroceryCategory
import com.listeze.listeze.domain.SeedStoreDefinition
import com.listeze.listeze.domain.StoreSeedCatalog
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = Application::class)
class RoomShoppingListStoreTest {

    private lateinit var db: ListEzeDatabase
    private lateinit var store: RoomShoppingListStore

    @Before
    fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ListEzeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        val prefs = ctx.getSharedPreferences("room_test_prefs", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        store = RoomShoppingListStore(db, prefs)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun createListThenAddItemAppearsInLoadState() = runBlocking {
        val listId = store.createList("Groceries")
        store.addItem(
            listId = listId,
            name = "Milk",
            quantity = 2,
            category = GroceryCategory.Dairy.rawValue,
            categoryManualOverride = false,
            aisleId = null
        )
        val state = store.loadState()
        val list = state.lists.firstOrNull { it.id == listId }
        assertNotNull(list)
        assertEquals(1, list!!.items.size)
        assertEquals("Milk", list.items.first().name)
        assertEquals(2, list.items.first().quantity)
        assertEquals(GroceryCategory.Dairy.rawValue, list.items.first().category)
        assertFalse(list.items.first().categoryManualOverride)
        assertFalse(list.items.first().isCompleted)
    }

    @Test
    fun addItemToSecondListDoesNotMix() = runBlocking {
        val a = store.createList("A")
        val b = store.createList("B")
        store.addItem(a, "Eggs", 1, GroceryCategory.Dairy.rawValue, false, null)
        store.addItem(b, "Soap", 1, GroceryCategory.Household.rawValue, true, null)
        val state = store.loadState()
        val listA = state.lists.firstOrNull { it.id == a }
        val listB = state.lists.firstOrNull { it.id == b }
        assertEquals(1, listA?.items?.size)
        assertEquals(1, listB?.items?.size)
        assertEquals("Eggs", listA?.items?.first()?.name)
        assertEquals("Soap", listB?.items?.first()?.name)
        assertTrue(listB?.items?.first()?.categoryManualOverride == true)
    }

    @Test
    fun manualCategoryPersistsThroughUpdate() = runBlocking {
        val listId = store.createList("L")
        store.addItem(listId, "Thing", 1, GroceryCategory.Frozen.rawValue, true, null)
        var item = store.loadState().lists.first { it.id == listId }.items.first()
        item = item.copy(name = "Renamed", categoryManualOverride = true)
        store.updateItem(listId, item)
        val loaded = store.loadState().lists.first { it.id == listId }.items.first()
        assertEquals("Renamed", loaded.name)
        assertEquals(GroceryCategory.Frozen.rawValue, loaded.category)
        assertTrue(loaded.categoryManualOverride)
    }

    @Test
    fun storeAisleAssignmentPersists() = runBlocking {
        val listId = store.createList("Route")
        val storeId = store.createStore("Target")
        store.createAisle(storeId, "Produce")
        val freezerId = store.createAisle(storeId, "Frozen")
        store.setActiveStore(storeId)
        store.addItem(
            listId,
            "Ice cream",
            1,
            GroceryCategory.Frozen.rawValue,
            false,
            freezerId
        )
        val state = store.loadState()
        assertEquals(storeId, state.activeStoreId)
        val loadedStore = state.stores.firstOrNull { it.id == storeId }
        assertEquals(listOf("Produce", "Frozen"), loadedStore?.aislesByOrder?.map { it.name })
        val item = state.lists.first { it.id == listId }.items.first()
        assertEquals(freezerId, item.aisleId)
    }

    @Test
    fun reorderAislesPersists() = runBlocking {
        val storeId = store.createStore("Target")
        val a = store.createAisle(storeId, "A")
        val b = store.createAisle(storeId, "B")
        val c = store.createAisle(storeId, "C")
        store.reorderAisles(storeId, listOf(c, a, b))
        val state = store.loadState()
        val names = state.stores.first { it.id == storeId }.aislesByOrder.map { it.name }
        assertEquals(listOf("C", "A", "B"), names)
    }

    @Test
    fun seedStoresInsertedWithGeofenceData() = runBlocking {
        store.upsertSeedStores(StoreSeedCatalog.albuquerqueMVP)
        val state = store.loadState()
        assertTrue(state.stores.size >= StoreSeedCatalog.albuquerqueMVP.size)
        val walmart = state.stores.firstOrNull { it.name == "Walmart Supercenter" }
        assertNotNull(walmart)
        assertNotNull(walmart!!.latitude)
        assertNotNull(walmart.longitude)
        assertTrue(walmart.geofenceRadiusMeters > 0)
    }

    @Test
    fun seedStoresUpsertUpdatesInsteadOfDuplicatingByName() = runBlocking {
        store.upsertSeedStores(
            listOf(SeedStoreDefinition("Target", 35.0, -106.0, 140.0))
        )
        store.upsertSeedStores(
            listOf(SeedStoreDefinition("Target", 35.5, -106.5, 180.0))
        )
        val state = store.loadState()
        val matches = state.stores.filter { it.name == "Target" }
        assertEquals(1, matches.size)
        val m = matches.first()
        assertEquals(35.5, m.latitude!!, 0.0001)
        assertEquals(-106.5, m.longitude!!, 0.0001)
        assertEquals(180.0, m.geofenceRadiusMeters, 0.001)
    }
}
