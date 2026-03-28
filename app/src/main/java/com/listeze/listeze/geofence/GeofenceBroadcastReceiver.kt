package com.listeze.listeze.geofence

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import java.util.UUID

class GeofenceBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val event = GeofencingEvent.fromIntent(intent) ?: return
        if (event.hasError()) return

        val transition = event.geofenceTransition
        val ids = event.triggeringGeofences?.mapNotNull { it.requestId } ?: return

        when (transition) {
            Geofence.GEOFENCE_TRANSITION_ENTER -> {
                val stores = StoreGeofenceRegistry.storesSnapshot()
                val matched = ids.mapNotNull { rid ->
                    runCatching { UUID.fromString(rid) }.getOrNull()
                }.mapNotNull { id -> stores.firstOrNull { it.id == id } }
                if (matched.isNotEmpty()) {
                    GeofenceEventBus.emitEnterCandidates(matched.sortedBy { it.name.lowercase() })
                }
            }
            Geofence.GEOFENCE_TRANSITION_EXIT -> {
                val first = ids.firstOrNull()?.let { runCatching { UUID.fromString(it) }.getOrNull() }
                GeofenceEventBus.emitExit(first)
            }
        }
    }
}
