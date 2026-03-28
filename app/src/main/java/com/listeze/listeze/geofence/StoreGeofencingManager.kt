package com.listeze.listeze.geofence

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingClient
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices
import com.listeze.listeze.domain.Store
import kotlin.math.max
import kotlin.math.min

class StoreGeofencingManager(private val context: Context) {

    private val client: GeofencingClient = LocationServices.getGeofencingClient(context)

    private val pendingIntent: PendingIntent by lazy {
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java).apply {
            action = ACTION_GEOFENCE
        }
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
        PendingIntent.getBroadcast(context, 0, intent, flags)
    }

    fun updateGeofences(stores: List<Store>) {
        StoreGeofenceRegistry.updateStores(stores)
        val withGeo = stores.filter { it.hasGeofence }
        val capped = withGeo.take(MAX_REGIONS)
        if (capped.isEmpty()) {
            client.removeGeofences(pendingIntent).addOnFailureListener { e ->
                Log.w(TAG, "removeGeofences", e)
            }
            return
        }

        val geofences = capped.map { store ->
            val lat = store.latitude!!
            val lon = store.longitude!!
            val r = max(80.0, min(store.geofenceRadiusMeters, 300.0)).toFloat()
            Geofence.Builder()
                .setRequestId(store.id.toString())
                .setCircularRegion(lat, lon, r)
                .setExpirationDuration(Geofence.NEVER_EXPIRE)
                .setTransitionTypes(
                    Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT
                )
                .build()
        }

        val request = GeofencingRequest.Builder()
            .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
            .addGeofences(geofences)
            .build()

        try {
            client.removeGeofences(pendingIntent).addOnCompleteListener {
                client.addGeofences(request, pendingIntent).addOnFailureListener { e ->
                    Log.w(TAG, "addGeofences", e)
                }
            }
        } catch (se: SecurityException) {
            Log.w(TAG, "Geofence permission missing", se)
        }
    }

    companion object {
        const val ACTION_GEOFENCE = "com.listeze.listeze.action.GEOFENCE_EVENT"
        private const val TAG = "ListEzeGeofence"
        private const val MAX_REGIONS = 20
    }
}
