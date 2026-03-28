package com.listeze.listeze.ui

import android.app.Application
import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.listeze.listeze.data.RoomShoppingListStore
import com.listeze.listeze.data.db.ListEzeDatabase
import com.listeze.listeze.service.RuleBasedCategorizationService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], manifest = Config.NONE, application = Application::class)
class ListEzeViewModelShoppingModeTest {

    private lateinit var db: ListEzeDatabase
    private val mainDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setupDb() {
        Dispatchers.setMain(mainDispatcher)
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(ctx, ListEzeDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
        if (::db.isInitialized) db.close()
    }

    @Test
    fun activateShoppingModeSetsRouteModeAndStore() = runBlocking {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val prefs = ctx.getSharedPreferences("vm_shop_mode", Context.MODE_PRIVATE)
        prefs.edit().clear().commit()
        val shoppingStore = RoomShoppingListStore(db, prefs)
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = ListEzeViewModel(app, shoppingStore, RuleBasedCategorizationService())

        val storeId = shoppingStore.createStore("Test Store")
        vm.refresh()
        delay(300)

        val testStore = vm.storesForDisplay.firstOrNull { it.id == storeId }
            ?: throw AssertionError("missing store after refresh")
        vm.activateShoppingMode(testStore)
        delay(300)

        assertEquals(storeId, vm.shoppingModeStoreId.value)
        assertEquals("Test Store", vm.shoppingModeStoreName)
        assertEquals(ShoppingListDisplayMode.OptimizedRoute, vm.preferredListDisplayMode.value)

        vm.deactivateShoppingMode()
        assertNull(vm.shoppingModeStoreId.value)
        assertNull(vm.shoppingModeStoreName)
    }
}
