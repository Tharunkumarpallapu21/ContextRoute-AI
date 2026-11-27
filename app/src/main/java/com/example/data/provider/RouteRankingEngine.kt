package com.example.data.provider

import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPreferencesState

/**
 * Deterministic route ordering based only on fields actually returned by the routing provider.
 * No composite "AI safety score" is calculated. Unknown evidence never becomes a safety benefit.
 */
object RouteRankingEngine {

    fun rank(
        candidates: List<RouteAlternative>,
        preferences: TravelPreferencesState,
        providerAppliedPreferences: Set<RoutePreferenceOption> = emptySet()
    ): List<RouteAlternative> {
        if (candidates.isEmpty()) return emptyList()

        // OSRM/Valhalla may return duplicate geometry; keep only genuinely distinct paths.
        val distinctCandidates = candidates.distinctBy { route ->
            if (route.geometry.isEmpty()) {
                "empty:${route.distanceKm}:${route.durationMinutes}"
            } else {
                route.geometry.map { point ->
                    (point.latitude * 100_000.0).toLong() to (point.longitude * 100_000.0).toLong()
                }
            }
        }
        val indexed = distinctCandidates.withIndex()
        val preserveProviderOrder = providerAppliedPreferences.isNotEmpty()
        val ranked = if (preserveProviderOrder) {
            indexed.sortedBy { it.index }
        } else if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences) {
            indexed.sortedWith(
                compareBy<IndexedValue<RouteAlternative>> { it.value.highwayNames.distinct().size }
                    .thenBy { it.value.durationMinutes }
                    .thenBy { it.value.distanceKm }
                    .thenBy { it.index }
            )
        } else {
            indexed.sortedWith(
                compareBy<IndexedValue<RouteAlternative>> { it.value.durationMinutes }
                    .thenBy { it.value.distanceKm }
                    .thenBy { it.index }
            )
        }

        val caveats = buildList {
            if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences) {
                if (RoutePreferenceOption.AVOID_HIGHWAYS in providerAppliedPreferences) {
                    add("Provider costing was configured to reduce highway use; it cannot guarantee a highway-free route.")
                } else {
                    add("Highway comparison uses only road references identified in provider steps; missing references do not prove a road is not a highway.")
                }
            }
            if (RoutePreferenceOption.AVOID_HEAVY_TRAFFIC in preferences.routePreferences) {
                add("No live traffic feed is configured; traffic avoidance did not affect route order.")
            }
            if (RoutePreferenceOption.AVOID_TOLLS in preferences.routePreferences) {
                if (RoutePreferenceOption.AVOID_TOLLS in providerAppliedPreferences) {
                    add("Provider costing was configured to prefer roads without mapped tolls; incomplete OSM toll tags mean this is not guaranteed.")
                } else {
                    add("Toll data is unavailable; toll avoidance did not affect route order.")
                }
            }
            if (RoutePreferenceOption.BETTER_ROAD_QUALITY in preferences.routePreferences) {
                add("Verified road-surface data is unavailable; road-quality preference did not affect route order.")
            }
            if (RoutePreferenceOption.ACCESSIBILITY_SUPPORT in preferences.routePreferences) {
                add("Verified accessibility audit data is unavailable; accessibility preference did not affect route order.")
            }
            if (RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS in preferences.routePreferences) {
                add("Community reports are unverified context only and are not used as a safety score.")
            }
            preferences.selectedPurpose?.let {
                add("Trip purpose (${it.label}) is recorded, but verified purpose-specific route facilities are unavailable and did not affect ranking.")
            }
            if (preferences.travellingWith.isNotEmpty()) {
                add("Traveler composition is recorded, but verified family/senior/group facility data is unavailable and did not affect ranking.")
            }
            if (preferences.assistanceRequirements.isNotEmpty()) {
                add("Assistance requirements are recorded, but route-level accessibility audit data is unavailable and did not affect ranking.")
            }
            if (preferences.selectedVehicle != null && preferences.selectedVehicle != com.example.data.model.VehicleType.CAR) {
                add("The current backend route profile is generic driving; vehicle-specific restrictions for ${preferences.selectedVehicle.label} are not applied.")
            }
            addAll(preferences.unsupportedSelections)
        }

        val rankingExplanation = if (preserveProviderOrder) {
            "Ranking order: provider order preserved because selected route preferences were applied during provider costing."
        } else if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences) {
            "Ranking order: fewer identified highway references first, then provider-estimated ETA."
        } else {
            "Ranking order: provider-estimated ETA first, then distance."
        }

        return ranked.map { indexedRoute ->
            indexedRoute.value.copy(
                suitabilityReasons = (indexedRoute.value.suitabilityReasons + rankingExplanation).distinct(),
                preferenceCaveats = (indexedRoute.value.preferenceCaveats + caveats).distinct()
            )
        }
    }
}
