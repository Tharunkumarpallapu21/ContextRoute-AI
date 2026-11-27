package com.example.data.provider

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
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
            listOf(route("fast-highway", 25, 35.0, listOf("NH16", "NH48")), route("slower-local", 40, 42.0, listOf("SH1")) ),
            TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS))
        )
        assertEquals("slower-local", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("additional untagged highway segments") })
    }

    @Test
    fun `missing highway references do not make a route appear highway free`() {
        val ranked = RouteRankingEngine.rank(
            listOf(
                route("fast-known-highway", 25, 35.0, listOf("NH16")),
                route("slower-unknown", 40, 42.0)
            ),
            TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS))
        )
        assertEquals("fast-known-highway", ranked.first().routeId)
        assertTrue(ranked.first().preferenceCaveats.any {
            it.contains("highway avoidance did not change route order")
        })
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
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("backend moderation status") })
    }

    @Test
    fun `fresh platform-verified obstructions are annotated but do not reorder partial-coverage routes`() {
        fun report(id: String, status: String, category: HazardCategory) = HazardReport(
            reportId = id,
            hazardType = category,
            description = "Test report",
            latitude = 13.0,
            longitude = 80.0,
            locationName = "Test location",
            photoPath = null,
            createdAtMillis = 1L,
            localStatus = HazardLocalStatus.SUBMITTED,
            syncStatusLabel = "Test status",
            backendReportId = id,
            verificationStatus = status,
            source = "community",
            feedFreshness = "recently_refreshed"
        )

        val verifiedBlockage = route("verified-blockage", 20, 30.0).copy(
            nearbyHazards = listOf(report("h-verified", "verified", HazardCategory.ROAD_BLOCKAGE))
        )
        val pendingBlockage = route("pending-blockage", 25, 31.0).copy(
            nearbyHazards = listOf(report("h-pending", "pending_review", HazardCategory.ROAD_BLOCKAGE))
        )
        val noReport = route("no-report", 35, 35.0)

        val ordered = RouteRankingEngine.prioritizeVerifiedObstructions(
            listOf(verifiedBlockage, pendingBlockage, noReport)
        )

        assertEquals(listOf("verified-blockage", "pending-blockage", "no-report"), ordered.map { it.routeId })
        assertTrue(ordered.first().suitabilityReasons.any { it.contains("fresh platform-verified physical obstruction") })
        assertTrue(ordered.first().preferenceCaveats.any { it.contains("intermediate route segments are not exhaustively queried") })
        assertTrue(ordered.first().preferenceCaveats.any { it.contains("not official road-authority confirmation") })
    }

    @Test
    fun `stale verified obstruction reports are displayed but do not affect route order`() {
        val stale = route("stale-report", 20, 30.0).copy(
            nearbyHazards = listOf(
                HazardReport(
                    reportId = "stale",
                    hazardType = HazardCategory.ROAD_BLOCKAGE,
                    description = "Old closure report",
                    latitude = 13.0,
                    longitude = 80.0,
                    locationName = "Test location",
                    photoPath = null,
                    createdAtMillis = 1L,
                    localStatus = HazardLocalStatus.SUBMITTED,
                    syncStatusLabel = "Platform verified",
                    verificationStatus = "verified",
                    feedFreshness = "stale"
                )
            )
        )
        val fresh = route("freshest", 25, 31.0)
        val ranked = RouteRankingEngine.prioritizeVerifiedObstructions(listOf(stale, fresh))
        assertEquals(listOf("stale-report", "freshest"), ranked.map { it.routeId })
        assertTrue(ranked.first().preferenceCaveats.any { it.contains("freshness is stale or unknown") })
    }

    @Test
    fun `verified potholes do not count as route blockages`() {
        fun report() = HazardReport(
            reportId = "h-pothole",
            hazardType = HazardCategory.POTHOLE,
            description = "Pothole",
            latitude = 13.0,
            longitude = 80.0,
            locationName = "Test location",
            photoPath = null,
            createdAtMillis = 1L,
            localStatus = HazardLocalStatus.SUBMITTED,
            syncStatusLabel = "Platform verified",
            backendReportId = "h-pothole",
            verificationStatus = "verified",
            source = "community",
            feedFreshness = "recently_refreshed"
        )
        val withPothole = route("with-pothole", 20, 30.0).copy(nearbyHazards = listOf(report()))
        val faster = route("faster", 15, 28.0)
        val ordered = RouteRankingEngine.prioritizeVerifiedObstructions(listOf(withPothole, faster))
        assertEquals(listOf("with-pothole", "faster"), ordered.map { it.routeId })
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
