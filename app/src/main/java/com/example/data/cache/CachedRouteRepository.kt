package com.example.data.cache

import com.example.data.local.IndiaFormatters
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.RoutingProvider
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class CacheConfig(
    val ttlMillis: Long = 24 * 60 * 60 * 1000L,           // 24h
    val maxStaleMillis: Long = 7 * 24 * 60 * 60 * 1000L,  // 7d — hard floor
    val maxCachedRoutes: Int = 200,                       // cap for storage
    val schemaVersion: Int = 2
)

sealed class RouteResult {
    data class LiveNetwork(val routes: List<RouteAlternative>) : RouteResult()
    data class FreshCache(val routes: List<RouteAlternative>, val cachedAtMillis: Long) : RouteResult()
    data class StaleCache(val routes: List<RouteAlternative>, val cachedAtMillis: Long, val ageMillis: Long) : RouteResult()
    data class Error(val title: String, val reason: String) : RouteResult()
}

enum class RouteSource { LIVE_NETWORK, FRESH_CACHE, STALE_CACHE }

class CachedRouteRepository(
    private val dao: CachedRouteDao,
    private val routingProvider: RoutingProvider,
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val config: CacheConfig = CacheConfig()
) {
    private val routeListAdapter = moshi.adapter<List<RouteAlternative>>(
        Types.newParameterizedType(List::class.java, RouteAlternative::class.java)
    )

    suspend fun getRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        profileId: String,
        forceRefresh: Boolean = false,
        costingMode: String = "auto",
        localHazards: List<HazardReport> = emptyList()
    ): RouteResult {
        val now = clock()
        val normOrigin = CacheKeyNormalizer.normalize(origin)
        val normDest = CacheKeyNormalizer.normalize(destination)
        val oLat = normOrigin.first
        val oLon = normOrigin.second
        val dLat = normDest.first
        val dLon = normDest.second
        val cacheVariant = CacheKeyNormalizer.buildPreferenceFingerprint(costingMode, profileId, preferences)

        val entity = runCatching { dao.find(oLat, oLon, dLat, dLon, cacheVariant, profileId) }.getOrNull()

        if (!forceRefresh && entity != null) {
            if (entity.schemaVersion < config.schemaVersion) {
                // Mismatched schema -> delete only this specific row
                runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
            } else if (now < entity.expiresAtMillis) {
                val cachedRoutes = runCatching { routeListAdapter.fromJson(entity.routeJson) }.getOrNull()
                if (!cachedRoutes.isNullOrEmpty()) {
                    return RouteResult.FreshCache(applyCurrentHazards(cachedRoutes, localHazards), entity.cachedAtMillis)
                } else {
                    // Deserialization failure on valid schema -> delete only corrupt row
                    runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
                }
            }
        }

        // Network fetch attempt (cache miss, expired, schema mismatch, malformed, or forceRefresh)
        val networkResult = runCatching {
            routingProvider.findRoutes(origin, destination, preferences, localHazards)
        }.getOrNull()

        if (networkResult is RoutingResult.Success && networkResult.routes.isNotEmpty()) {
            val serializedJson = runCatching {
                routeListAdapter.toJson(networkResult.routes.map {
                    it.copy(nearbyHazards = emptyList(), roadConditionNote = "Community reports are loaded from current local data.")
                })
            }.getOrNull()
            if (!serializedJson.isNullOrBlank()) {
                val newEntity = CachedRouteEntity(
                    originLatKey = oLat,
                    originLonKey = oLon,
                    destLatKey = dLat,
                    destLonKey = dLon,
                    costingMode = cacheVariant,
                    profileId = profileId,
                    routeJson = serializedJson,
                    schemaVersion = config.schemaVersion,
                    cachedAtMillis = now,
                    expiresAtMillis = now + config.ttlMillis
                )
                runCatching {
                    dao.upsert(newEntity)
                    val currentCount = dao.count()
                    if (currentCount > config.maxCachedRoutes) {
                        dao.evictOldest(currentCount - config.maxCachedRoutes)
                    }
                }
            }
            return RouteResult.LiveNetwork(applyCurrentHazards(networkResult.routes, localHazards))
        }

        // Stale fallback (reached when network fetch fails or is unavailable)
        if (entity != null) {
            val age = now - entity.cachedAtMillis
            if (age <= config.maxStaleMillis) {
                val cachedRoutes = runCatching { routeListAdapter.fromJson(entity.routeJson) }.getOrNull()
                if (!cachedRoutes.isNullOrEmpty()) {
                    return RouteResult.StaleCache(applyCurrentHazards(cachedRoutes, localHazards), entity.cachedAtMillis, age)
                }
            }
            // Older than maxStale or deserialization failed -> delete only this stale row
            runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
        }

        return RouteResult.Error("Offline", "No route available offline. Connect to plan this route.")
    }
    private fun applyCurrentHazards(
        routes: List<RouteAlternative>,
        reports: List<HazardReport>
    ): List<RouteAlternative> = routes.map { route ->
        val nearby = reports.filter { report ->
            val lat = report.latitude
            val lon = report.longitude
            lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                latitude = lat,
                longitude = lon,
                polyline = route.geometry,
                thresholdKm = 2.0
            )
        }
        route.copy(
            nearbyHazards = nearby,
            roadConditionNote = if (nearby.isEmpty()) {
                "No locally saved community reports detected within 2 km; absence of reports is not evidence of road safety."
            } else {
                "${nearby.size} locally saved community report(s) within 2 km; reports are unverified."
            },
            preferenceCaveats = (route.preferenceCaveats + "Community reports are unverified and may be incomplete.").distinct()
        )
    }

}
