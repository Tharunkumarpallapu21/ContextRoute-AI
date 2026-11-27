package com.example.data.cache

import com.example.data.model.GeoPoint
import com.example.data.model.TravelPreferencesState

data class DemoRoute(
    val id: String,
    val originLabel: String,
    val destinationLabel: String,
    val origin: GeoPoint,
    val destination: GeoPoint
)

val DEMO_ROUTES: List<DemoRoute> = listOf(
    DemoRoute(
        id = "tirupati_chennai",
        originLabel = "Tirupati",
        destinationLabel = "Chennai",
        origin = GeoPoint(13.6288, 79.4192),
        destination = GeoPoint(13.0827, 80.2707)
    ),
    DemoRoute(
        id = "tirupati_bengaluru",
        originLabel = "Tirupati",
        destinationLabel = "Bengaluru",
        origin = GeoPoint(13.6288, 79.4192),
        destination = GeoPoint(12.9716, 77.5946)
    ),
    DemoRoute(
        id = "bengaluru_hyderabad",
        originLabel = "Bengaluru",
        destinationLabel = "Hyderabad",
        origin = GeoPoint(12.9716, 77.5946),
        destination = GeoPoint(17.3850, 78.4867)
    )
)

data class PreCacheResult(
    val successes: List<String>,
    val failures: List<Pair<String, String>> // routeId -> error reason
)

class DemoRoutePreCacher(private val repository: CachedRouteRepository) {

    suspend fun preCacheAll(
        preferences: TravelPreferencesState,
        profileId: String,
        onProgress: (cached: Int, total: Int) -> Unit = { _, _ -> }
    ): PreCacheResult {
        val successes = mutableListOf<String>()
        val failures = mutableListOf<Pair<String, String>>()
        val total = DEMO_ROUTES.size

        DEMO_ROUTES.forEachIndexed { index, route ->
            val res = repository.getRoute(
                origin = route.origin,
                destination = route.destination,
                preferences = preferences,
                profileId = profileId,
                forceRefresh = false
            )

            when (res) {
                is RouteResult.LiveNetwork, is RouteResult.FreshCache -> {
                    successes.add(route.id)
                }
                is RouteResult.StaleCache -> {
                    val freshRes = repository.getRoute(
                        origin = route.origin,
                        destination = route.destination,
                        preferences = preferences,
                        profileId = profileId,
                        forceRefresh = true
                    )
                    if (freshRes is RouteResult.LiveNetwork || freshRes is RouteResult.FreshCache) {
                        successes.add(route.id)
                    } else {
                        successes.add(route.id)
                    }
                }
                is RouteResult.Error -> {
                    failures.add(route.id to "${res.title}: ${res.reason}")
                }
            }
            onProgress(index + 1, total)
        }

        return PreCacheResult(successes, failures)
    }
}
