package com.example.data.cache

import androidx.room.Entity

@Entity(
    tableName = "cached_routes",
    primaryKeys = ["originLatKey", "originLonKey", "destLatKey", "destLonKey", "costingMode", "profileId"]
)
data class CachedRouteEntity(
    val originLatKey: Long,        // normalized origin lat x 100_000
    val originLonKey: Long,        // normalized origin lon x 100_000
    val destLatKey: Long,          // normalized dest lat x 100_000
    val destLonKey: Long,          // normalized dest lon x 100_000
    val costingMode: String,       // "auto", "pedestrian", etc.
    val profileId: String,
    // routeJson stores List<RouteAlternative> — the domain model, not the wire format.
    // This keeps the cache provider-agnostic: switching from Valhalla to OSRM or
    // Ferrostar does not require a cache schema change. schemaVersion is bumped when
    // RouteAlternative/RouteStep fields change.
    val routeJson: String,
    val schemaVersion: Int = 1,
    val cachedAtMillis: Long,
    val expiresAtMillis: Long
)
