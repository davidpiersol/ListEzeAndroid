package com.listeze.listeze.geofence

import com.listeze.listeze.domain.Store
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import java.util.UUID

object GeofenceEventBus {
    private val _pendingStoreChoices = MutableSharedFlow<List<Store>>(extraBufferCapacity = 8)
    val pendingStoreChoices = _pendingStoreChoices.asSharedFlow()

    private val _exitedStoreId = MutableSharedFlow<UUID?>(extraBufferCapacity = 8)
    val exitedStoreId = _exitedStoreId.asSharedFlow()

    fun emitEnterCandidates(stores: List<Store>) {
        _pendingStoreChoices.tryEmit(stores)
    }

    fun emitExit(storeId: UUID?) {
        _exitedStoreId.tryEmit(storeId)
    }
}
