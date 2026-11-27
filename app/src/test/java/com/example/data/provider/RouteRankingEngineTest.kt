package com.example.data.provider

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPreferencesState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteRankingEngineTest {
    private fun route(id: String, minutes: Int, distance: Double, highways: List<String> = emptyList()) =
        RouteAlternative(
            routeId = id,
            routeLabel = id,
            geometry = emptyList(),
            distanceKm = distance,
            durationMinutes = minutes,
            characteristics = emptyList(),
            highwayNames = highways,
            tollNote = null,
            roadConditionNote = null,
            suitabilityReasons = emptyList(),
            preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(),
            steps = emptyList(),
            provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )

    @Test
    fun `fastest provider estimate is ranked first by default`() {
        val ranked = RouteRankingEngine.rank(
            listOf(route("long", 50, 40.0), route("fast", 30, 45.0)),
            TravelPreferencesState()
        )
        assertEquals("fast", ranked.first().routeId)
    }

    @Test
    fun `highway preference ranks fewer identified highway references first`() {
        val ranked = RouteRankingEngine.rank(
            listOf(route("fast-highway", 25, 35.0, listOf("NH16", "NH48")), route("slower-local", 40, 42.0)),
            TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS))
        )
        assertEquals("slower-local", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("missing references do not prove") })
    }

    @Test
    fun `unavailable traffic and toll evidence is disclosed and does not invent a penalty`() {
        val candidates = listOf(route("fast", 25, 35.0), route("slow", 40, 42.0))
        val ranked = RouteRankingEngine.rank(
            candidates,
            TravelPreferencesState(
                routePreferences = setOf(
                    RoutePreferenceOption.AVOID_HEAVY_TRAFFIC,
                    RoutePreferenceOption.AVOID_TOLLS
                )
            )
        )
        assertEquals("fast", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("No live traffic feed") })
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("Toll data is unavailable") })
    }

    @Test
    fun `community reports are not treated as verified safety scores`() {
        val ranked = RouteRankingEngine.rank(
            listOf(route("with-report", 20, 30.0), route("without-report", 35, 35.0)),
            TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS))
        )
        assertEquals("with-report", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("unverified context only") })
    }

    @Test
    fun `duplicate route geometry is removed without manufacturing alternatives`() {
        val first = route("first", 25, 35.0).copy(
            geometry = listOf(GeoPoint(13.0, 80.0), GeoPoint(13.1, 80.1))
        )
        val duplicate = first.copy(routeId = "duplicate")
        val distinct = route("distinct", 40, 42.0).copy(
            geometry = listOf(GeoPoint(13.0, 80.0), GeoPoint(13.2, 80.2))
        )

        val ranked = RouteRankingEngine.rank(listOf(first, duplicate, distinct), TravelPreferencesState())
        assertEquals(2, ranked.size)
        assertTrue(ranked.none { it.routeId == "duplicate" })
    }


    @Test
    fun `traveler context is disclosed when provider lacks facility and accessibility evidence`() {
        val ranked = RouteRankingEngine.rank(
            listOf(route("candidate", 30, 35.0)),
            TravelPreferencesState(
                selectedPurpose = com.example.data.model.TravelPurpose.NIGHT_TRAVEL,
                travellingWith = setOf(com.example.data.model.TravellingWithOption.SENIORS),
                assistanceRequirements = setOf(com.example.data.model.AssistanceRequirement.MOBILITY_SUPPORT)
            )
        )
        val caveats = ranked.single().preferenceCaveats
        assertTrue(caveats.any { it.contains("Trip purpose") })
        assertTrue(caveats.any { it.contains("Traveler composition") })
        assertTrue(caveats.any { it.contains("accessibility audit data") })
    }


    @Test
    fun `provider applied preferences preserve provider ordering and disclose limits`() {
        val fastHighway = route("provider-first", 25, 35.0, listOf("NH16"))
        val slowerLocal = route("provider-second", 40, 42.0)
        val ranked = RouteRankingEngine.rank(
            listOf(fastHighway, slowerLocal),
            TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)),
            providerAppliedPreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)
        )

        assertEquals("provider-first", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("cannot guarantee a highway-free route") })
    }


    @Test
    fun `single provider candidate remains a single route`() {
        val ranked = RouteRankingEngine.rank(listOf(route("only", 30, 35.0)), TravelPreferencesState())
        assertEquals(1, ranked.size)
        assertEquals("only", ranked.single().routeId)
    }

}
