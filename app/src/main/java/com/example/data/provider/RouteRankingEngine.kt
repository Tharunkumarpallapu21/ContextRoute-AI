package com.example.data.provider

import com.example.data.model.HazardCategory
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPreferencesState

/**
 * Deterministic route ordering based only on fields actually returned by the routing provider.
 * No composite "AI safety score" is calculated. Unknown evidence never becomes a safety benefit.
 */
object RouteRankingEngine {

    /**
     * A small, evidence-gated ordering adjustment. Only active reports explicitly
     * marked "verified" by the platform and describing a physical obstruction
     * can affect order. Pending/unverified reports are display-only.
     */
    fun prioritizeVerifiedObstructions(
        routes: List<RouteAlternative>
    ): List<RouteAlternative> {
        if (routes.size < 2) return routes
        val obstructionTypes = setOf(
            HazardCategory.ROAD_BLOCKAGE,
            HazardCategory.ROAD_CONSTRUCTION,
            HazardCategory.WATERLOGGING,
            HazardCategory.FALLEN_TREE,
            HazardCategory.LANE_CLOSURE,
            HazardCategory.ACCIDENT_OBSTRUCTION,
            HazardCategory.OBJECT_ON_ROAD
        )
        fun count(route: RouteAlternative): Int = route.nearbyHazards
            .asSequence()
            .filter { it.verificationStatus.equals("verified", ignoreCase = true) }
            .filter { it.feedFreshness.equals("live", ignoreCase = true) || it.feedFreshness.equals("recently_refreshed", ignoreCase = true) }
            .filter { it.expiresAtMillis == null || it.expiresAtMillis > System.currentTimeMillis() }
            .filter { it.hazardType in obstructionTypes }
            .map { it.backendReportId ?: it.reportId }
            .distinct()
            .count()

        val counts = routes.map(::count)
        if (counts.all { it == 0 }) {
            val hasVerifiedObstruction = routes.any { route ->
                route.nearbyHazards.any { report ->
                    report.verificationStatus.equals("verified", ignoreCase = true) && report.hazardType in obstructionTypes
                }
            }
            if (!hasVerifiedObstruction) return routes
            return routes.map { route ->
                route.copy(
                    preferenceCaveats = (route.preferenceCaveats +
                        "Platform-verified obstruction reports are present but their feed freshness is stale or unknown; they are displayed but excluded from route ordering.").distinct()
                )
            }
        }

        return routes.withIndex()
            .sortedWith(compareBy<IndexedValue<RouteAlternative>> { count(it.value) }.thenBy { it.index })
            .map { indexed ->
                val route = indexed.value
                val obstructionCount = count(route)
                val reasons = route.suitabilityReasons
                    .filterNot { it.startsWith("Ranking order:") }
                    .toMutableList()
                reasons += if (obstructionCount == 0) {
                    "No platform-verified obstruction reports were returned near this route; this does not establish road safety."
                } else {
                    "$obstructionCount platform-verified community obstruction report(s) are near this route; verify conditions locally."
                }
                reasons += "Ranking order: fewer platform-verified obstruction reports first; existing preference/provider order breaks ties."
                route.copy(
                    suitabilityReasons = reasons.distinct(),
                    preferenceCaveats = (
                        route.preferenceCaveats +
                            "Platform verification is community moderation, not official road-authority confirmation; reports may be stale or incomplete."
                        ).distinct()
                )
            }
    }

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
        val canCompareHighways = indexed.all { it.value.highwayNames.isNotEmpty() }
        val ranked = if (preserveProviderOrder) {
            indexed.sortedBy { it.index }
        } else if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences && canCompareHighways) {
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
                } else if (canCompareHighways) {
                    add("Highway comparison uses only identified road references; additional untagged highway segments may be missing.")
                } else {
                    add("At least one candidate lacks mapped highway references; highway avoidance did not change route order because missing references do not prove a road is not a highway.")
                }
            }
            if (RoutePreferenceOption.AVOID_LOW_CLEARANCE_ROADS in preferences.routePreferences) {
                add("Verified bridge and road clearance data is unavailable; low-clearance avoidance did not affect route order.")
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
                add("Community reports retain their backend moderation status; platform verification is not official road-authority confirmation and is not a safety score.")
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
            addAll(preferences.unsupportedSelections)
        }

        val rankingExplanation = if (preserveProviderOrder) {
            "Ranking order: provider order preserved because selected route preferences were applied during provider costing."
        } else if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences && canCompareHighways) {
            "Ranking order: fewer identified highway references first, then provider-estimated ETA."
        } else if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences) {
            "Ranking order: provider-estimated ETA first; highway data was incomplete, so no highway-based reranking was applied."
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
