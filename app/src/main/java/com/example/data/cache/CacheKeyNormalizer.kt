package com.example.data.cache

import com.example.data.model.GeoPoint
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
     * Compatibility alias for [buildStringKey].
     */
    fun buildKey(
        origin: GeoPoint,
        destination: GeoPoint,
        costingMode: String,
        profileId: String
    ): String = buildStringKey(origin, destination, costingMode, profileId)
}
