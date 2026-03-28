package com.listeze.listeze.domain

import java.util.UUID

data class Store(
    val id: UUID = UUID.randomUUID(),
    val name: String,
    val isDefault: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val geofenceRadiusMeters: Double = 150.0,
    val aisles: List<Aisle> = emptyList()
) {
    val aislesByOrder: List<Aisle>
        get() = aisles.sortedWith(
            compareBy<Aisle> { it.orderIndex }
                .thenBy { it.name.lowercase() }
        )

    val hasGeofence: Boolean
        get() = latitude != null && longitude != null
}
