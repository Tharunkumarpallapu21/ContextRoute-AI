package com.example.data.cache

import com.example.data.local.IndiaFormatters
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.provider.RoutingProvider
import com.example.data.provider.RouteRankingEngine
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CancellationException

data class CacheConfig(
    val ttlMillis: Long = 24 * 60 * 60 * 1000L,           // 24h
    val maxStaleMillis: Long = 7 * 24 * 60 * 60 * 1000L,  // 7d — hard floor
    val maxCachedRoutes: Int = 200,                       // cap for storage
    val schemaVersion: Int = 2
)

sealed class RouteResult {
    data class LiveNetwork(
        val routes: List<RouteAlternative>,
        val providerName: String,
        val profileUsed: String?
    ) : RouteResult()
    data class FreshCache(val routes: List<RouteAlternative>, val cachedAtMillis: Long) : RouteResult()
    data class StaleCache(val routes: List<RouteAlternative>, val cachedAtMillis: Long, val ageMillis: Long) : RouteResult()
    data class Error(val title: String, val reason: String) : RouteResult()
}

enum class RouteSource { LIVE_NETWORK, FRESH_CACHE, STALE_CACHE }

class CachedRouteRepository(
    private val dao: CachedRouteDao,
    @Volatile private var routingProvider: RoutingProvider,
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val config: CacheConfig = CacheConfig()
) {
    private val routeListAdapter = moshi.adapter<List<RouteAlternative>>(
        Types.newParameterizedType(List::class.java, RouteAlternative::class.java)
    )

    /** Keep the cached repository aligned when the user changes routing providers. */
    fun updateRoutingProvider(provider: RoutingProvider) {
        routingProvider = provider
    }

    suspend fun getRoute(
        origin: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        profileId: String,
        forceRefresh: Boolean = false,
        costingMode: String = "valhalla",
        localHazards: List<HazardReport> = emptyList(),
        communityFeedMessage: String? = null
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

        // A forced refresh invalidates the local TTL so a failed refresh cannot
        // leave this row eligible for a later 'fresh cache' result.
        if (forceRefresh && entity != null && entity.expiresAtMillis > now) {
            runCatching { dao.upsert(entity.copy(expiresAtMillis = now)) }.onFailure {
                runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
            }
        }

        if (!forceRefresh && entity != null) {
            if (entity.schemaVersion < config.schemaVersion) {
                // Mismatched schema -> delete only this specific row
                runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
            } else if (now < entity.expiresAtMillis) {
                val cachedRoutes = runCatching { routeListAdapter.fromJson(entity.routeJson) }.getOrNull()
                if (!cachedRoutes.isNullOrEmpty()) {
                    // This is an on-device TTL cache, not a fresh provider response.
                    // RoutePlannerViewModel exposes it as 'Local Cache'; server-side
                    // cache freshness is separately keyed by Valhalla + graph version.
                    return RouteResult.FreshCache(
                        RouteRankingEngine.annotateVerifiedObstructions(
                            applyCurrentHazards(cachedRoutes, localHazards, communityFeedMessage)
                        ),
                        entity.cachedAtMillis
                    )
                } else {
                    // Deserialization failure on valid schema -> delete only corrupt row
                    runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
                }
            }
        }

        // Network fetch attempt (cache miss, expired, schema mismatch, malformed, or forceRefresh)
        val networkResult = try {
            routingProvider.findRoutes(origin, destination, preferences, localHazards, forceRefresh)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            RoutingResult.Unavailable(
                title = "Routing provider unavailable",
                reason = error.message ?: "The selected routing provider could not complete the request."
            )
        }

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
            return RouteResult.LiveNetwork(
                routes = RouteRankingEngine.annotateVerifiedObstructions(
                    applyCurrentHazards(networkResult.routes, localHazards, communityFeedMessage)
                ),
                providerName = networkResult.providerName,
                profileUsed = networkResult.profileUsed
            )
        }

        // Stale fallback is useful for ordinary offline planning, but a forced
        // refresh must report failure rather than silently display the old route.
        if (!forceRefresh && entity != null) {
            val age = now - entity.cachedAtMillis
            if (age <= config.maxStaleMillis) {
                val cachedRoutes = runCatching { routeListAdapter.fromJson(entity.routeJson) }.getOrNull()
                if (!cachedRoutes.isNullOrEmpty()) {
                    return RouteResult.StaleCache(
                        RouteRankingEngine.annotateVerifiedObstructions(
                            applyCurrentHazards(cachedRoutes, localHazards, communityFeedMessage)
                        ),
                        entity.cachedAtMillis,
                        age
                    )
                }
            }
            // Older than maxStale or deserialization failed -> delete only this stale row
            runCatching { dao.deleteOne(oLat, oLon, dLat, dLon, cacheVariant, profileId) }
        }

        val providerError = networkResult as? RoutingResult.Unavailable
        return RouteResult.Error(
            title = providerError?.title ?: "Offline",
            reason = providerError?.reason ?: "No route available offline. Connect to plan this route."
        )
    }
    private fun applyCurrentHazards(
        routes: List<RouteAlternative>,
        reports: List<HazardReport>,
        communityFeedMessage: String?
    ): List<RouteAlternative> = routes.map { route ->
        val nearby = reports.filter { report ->
            val lat = report.latitude
            val lon = report.longitude
            lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                latitude = lat,
                longitude = lon,
                polyline = route.geometry,
                thresholdKm = 0.5
            )
        }
        val platformVerified = nearby.count { it.verificationStatus.equals("verified", ignoreCase = true) }
        val awaitingReview = nearby.count { !it.verificationStatus.equals("verified", ignoreCase = true) }
        val localOrUnverifiedNote = if (nearby.isEmpty()) {
            "No active community reports were found within 500 m of this route; absence of reports is not evidence of road safety."
        } else {
            "$platformVerified platform-verified and $awaitingReview other community report(s) are within 500 m of this route. Platform verification is not official road-authority confirmation."
        }
        val note = listOfNotNull(localOrUnverifiedNote, communityFeedMessage)
            .filter { it.isNotBlank() }
            .distinct()
            .joinToString(" ")

        route.copy(
            nearbyHazards = nearby,
            roadConditionNote = note,
            preferenceCaveats = (
                route.preferenceCaveats +
                    "Community hazard reports may be stale or incomplete; platform verification is not official road-authority confirmation."
                ).distinct()
        )
    }

}
