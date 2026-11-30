package com.example.data.cache

import com.example.data.model.GeoPoint
import com.example.data.model.TravelPreferencesState
import kotlin.math.roundToLong

object CacheKeyNormalizer {
    const val PRECISION = 5 // ~1.1m at equator, absorbs GPS jitter without over-caching

    fun normalize(point: GeoPoint): Pair<Long, Long> {
        val latMicro = (point.latitude * 100_000.0).roundToLong()
        val lonMicro = (point.longitude * 100_000.0).roundToLong()
        return Pair(latMicro, lonMicro)
    }

    /**
     * Builds a human-readable string key combining normalized 5-dp origin/destination
     * coordinates, costing mode, and profile ID. Used for logging and string/hashed key scenarios.
     */
    fun buildStringKey(
        origin: GeoPoint,
        destination: GeoPoint,
        costingMode: String,
        profileId: String
    ): String {
        val (oLat, oLon) = normalize(origin)
        val (dLat, dLon) = normalize(destination)
        return "${oLat}_${oLon}:${dLat}_${dLon}:$costingMode:$profileId"
    }

    /**
     * Canonical cache variant for all inputs that can change route selection or its explanation.
     * Sorted enum IDs make the key independent of Set iteration order.
     */
    fun buildPreferenceFingerprint(
        costingMode: String,
        profileId: String,
        preferences: TravelPreferencesState
    ): String {
        val hasRouteContext = preferences.selectedProfileId != null ||
            preferences.selectedPurpose != null || preferences.selectedVehicle != null ||
            preferences.travellingWith.isNotEmpty() || preferences.assistanceRequirements.isNotEmpty() ||
            preferences.routePreferences.isNotEmpty() || preferences.unsupportedSelections.isNotEmpty()
        if (!hasRouteContext) return costingMode
        return buildList {
        add("costing=$costingMode")
        add("profile=$profileId")
        add("selectedProfile=${preferences.selectedProfileId.orEmpty()}")
        add("purpose=${preferences.selectedPurpose?.id.orEmpty()}")
        add("vehicle=${preferences.selectedVehicle?.id.orEmpty()}")
        preferences.travellingWith.map { it.id }.sorted().forEach { add("with=$it") }
        preferences.assistanceRequirements.map { it.id }.sorted().forEach { add("assistance=$it") }
        preferences.routePreferences.map { it.id }.sorted().forEach { add("route=$it") }
        preferences.unsupportedSelections.sorted().forEach { add("unsupported=$it") }
        }.joinToString("|")
    }

    /**
     * Compatibility alias for [buildStringKey].
     */
    fun buildKey(
        origin: GeoPoint,
        destination: GeoPoint,
        costingMode: String,
        profileId: String
    ): String = buildStringKey(origin, destination, costingMode, profileId)
}
