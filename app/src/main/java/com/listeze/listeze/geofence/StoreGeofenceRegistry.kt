package com.listeze.listeze.geofence

import com.listeze.listeze.domain.Store
import java.util.concurrent.atomic.AtomicReference

object StoreGeofenceRegistry {
    private val snapshot = AtomicReference<List<Store>>(emptyList())

    fun updateStores(stores: List<Store>) {
        snapshot.set(stores)
    }

    fun storesSnapshot(): List<Store> = snapshot.get()
}
