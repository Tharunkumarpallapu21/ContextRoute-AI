package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.AssistanceRequirement
import com.example.data.model.GeoPoint
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.ValhallaLegDto
import com.example.data.model.ValhallaManeuverDto
import com.example.data.model.ValhallaResponseDto
import com.example.data.model.ValhallaSummaryDto
import com.example.data.model.ValhallaTripDto
import com.example.data.model.ValhallaAutoCostingDto
import com.example.data.model.ValhallaCostingOptionsDto
import com.example.data.model.ValhallaLocationDto
import com.example.data.model.ValhallaRouteRequestDto
import com.example.data.model.VehicleType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ValhallaRoutingProviderTest {

    private fun encodePolyline6(points: List<Pair<Double, Double>>): String {
        val result = StringBuilder()
        var lastLat = 0L
        var lastLng = 0L

        for ((latitude, longitude) in points) {
            val lat = Math.round(latitude * 1e6)
            val lng = Math.round(longitude * 1e6)

            val dLat = lat - lastLat
            val dLng = lng - lastLng

            encodeValue(dLat, result)
            encodeValue(dLng, result)

            lastLat = lat
            lastLng = lng
        }
        return result.toString()
    }

    private fun encodeValue(value: Long, result: StringBuilder) {
        var v = if (value < 0) (value shl 1).inv() else (value shl 1)
        while (v >= 0x20) {
            result.append(((0x20 or (v.toInt() and 0x1f)) + 63).toChar())
            v = v ushr 5
        }
        result.append((v.toInt() + 63).toChar())
    }

    @Test
    fun `decodePolyline6 correctly decodes valid polyline6 string`() {
        val testPoints = listOf(13.0827 to 80.2707, 13.6288 to 79.4192)
        val polyline6 = encodePolyline6(testPoints)
        val decoded = IndiaFormatters.decodePolyline6(polyline6)

        assertTrue(decoded.isNotEmpty())
        assertEquals(2, decoded.size)
        assertEquals(13.0827, decoded[0].latitude, 0.001)
        assertEquals(80.2707, decoded[0].longitude, 0.001)
        assertEquals(13.6288, decoded[1].latitude, 0.001)
        assertEquals(79.4192, decoded[1].longitude, 0.001)
    }

    @Test
    fun `parseValhallaTripResponse converts Valhalla trip structure to RouteAlternative models`() {
        val testPoints = listOf(13.0827 to 80.2707, 13.6288 to 79.4192)
        val polyline6 = encodePolyline6(testPoints)

        val maneuver1 = ValhallaManeuverDto(
            type = 1,
            instruction = "Start on Grand Trunk Road",
            verbalPreTransitionInstruction = "Start on Grand Trunk Road NH44",
            streetNames = listOf("NH44", "Grand Trunk Road"),
            length = 5.0,
            time = 300.0
        )

        val leg = ValhallaLegDto(
            summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
            shape = polyline6,
            maneuvers = listOf(maneuver1)
        )

        val mainTrip = ValhallaTripDto(
            summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
            legs = listOf(leg),
            status = 0
        )

        val responseDto = ValhallaResponseDto(
            trip = mainTrip,
            alternates = emptyList(),
            status = 0
        )

        val result = ValhallaRoutingProvider.parseValhallaTripResponse(
            responseDto = responseDto,
            preferences = TravelPreferencesState(),
            localHazards = emptyList()
        )

        assertTrue(result is RoutingResult.Success)
        val success = result as RoutingResult.Success
        assertEquals(1, success.routes.size)
        assertEquals("Valhalla Routing Engine", success.providerName)

        val route = success.routes.first()
        assertEquals(85.0, route.distanceKm, 0.1)
        assertEquals(80, route.durationMinutes)
        assertEquals(1, route.steps.size)
        assertEquals("Start on Grand Trunk Road NH44", route.steps.first().instruction)
    }

    @Test
    fun `parseValhallaTripResponse handles empty trip response gracefully`() {
        val emptyResponse = ValhallaResponseDto(
            trip = null,
            alternates = null,
            status = 404,
            statusMessage = "No route found"
        )

        val result = ValhallaRoutingProvider.parseValhallaTripResponse(
            responseDto = emptyResponse,
            preferences = TravelPreferencesState(),
            localHazards = emptyList()
        )

        assertTrue(result is RoutingResult.Unavailable)
        val unavailable = result as RoutingResult.Unavailable
        assertEquals("No Valhalla routes found", unavailable.title)
    }

    @Test
    fun `vehicle categories map to distinct supported Valhalla costing profiles`() {
        assertEquals("motor_scooter", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.TWO_WHEELER))
        assertEquals("taxi", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.TAXI))
        assertEquals("bus", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.BUS))
        assertEquals("truck", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.HEAVY_VEHICLE))
        assertEquals("pedestrian", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.WALKING))
        assertEquals("auto", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.SUV))
        assertEquals("auto", ValhallaRoutingProvider.resolveCostingProfile(VehicleType.CAR))
    }

    @Test
    fun `Valhalla request serializes highway and toll fields without car surface heuristic`() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val request = ValhallaRouteRequestDto(
            locations = listOf(ValhallaLocationDto(13.0, 80.0), ValhallaLocationDto(13.1, 80.1)),
            costing = "auto",
            costingOptions = ValhallaCostingOptionsDto(
                auto = ValhallaAutoCostingDto(useHighways = 0.0, useTolls = 0.0)
            ),
            alternates = 2
        )

        val json = moshi.adapter(ValhallaRouteRequestDto::class.java).toJson(request)
        assertTrue(json.contains("\"use_highways\":0.0"))
        assertTrue(json.contains("\"use_tolls\":0.0"))
        assertFalse(json.contains("avoid_bad_surfaces"))
    }


    @Test
    fun `taxi highway and toll costing is disclosed as applied and preserves provider order`() {
        val shape = encodePolyline6(listOf(13.0827 to 80.2707, 13.6288 to 79.4192))
        val response = ValhallaResponseDto(
            trip = ValhallaTripDto(
                summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
                legs = listOf(ValhallaLegDto(
                    summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
                    shape = shape,
                    maneuvers = emptyList()
                )),
                status = 0
            ),
            alternates = emptyList(),
            status = 0
        )
        val result = ValhallaRoutingProvider.parseValhallaTripResponse(
            response,
            TravelPreferencesState(
                selectedVehicle = VehicleType.TAXI,
                routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS, RoutePreferenceOption.AVOID_TOLLS)
            ),
            emptyList(),
            profileUsed = "taxi"
        ) as RoutingResult.Success

        val route = result.routes.single()
        assertTrue(route.preferenceCaveats.any { it.contains("Provider costing was configured to reduce highway use") })
        assertTrue(route.preferenceCaveats.any { it.contains("Provider costing was configured to prefer roads without mapped tolls") })
        assertTrue(route.suitabilityReasons.any { it.contains("provider order preserved") })
        assertFalse(route.preferenceCaveats.any { it.contains("did not affect route order") })
    }

    @Test
    fun `pedestrian senior pregnancy and night context preserve provider costing order`() {
        val shape = encodePolyline6(listOf(13.0827 to 80.2707, 13.6288 to 79.4192))
        val response = ValhallaResponseDto(
            trip = ValhallaTripDto(
                summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
                legs = listOf(ValhallaLegDto(
                    summary = ValhallaSummaryDto(length = 85.0, time = 4800.0),
                    shape = shape,
                    maneuvers = emptyList()
                )),
                status = 0
            ),
            alternates = emptyList(),
            status = 0
        )
        val result = ValhallaRoutingProvider.parseValhallaTripResponse(
            response,
            TravelPreferencesState(
                selectedVehicle = VehicleType.WALKING,
                selectedPurpose = TravelPurpose.NIGHT_TRAVEL,
                travellingWith = setOf(TravellingWithOption.SENIORS),
                assistanceRequirements = setOf(AssistanceRequirement.PREGNANCY_SUPPORT),
                routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)
            ),
            emptyList(),
            profileUsed = "pedestrian"
        ) as RoutingResult.Success

        val route = result.routes.single()
        assertTrue(route.suitabilityReasons.any { it.contains("provider order preserved") })
        assertFalse(route.suitabilityReasons.any { it.contains("Trip purpose") && it.contains("did not affect ranking") })
        assertFalse(route.suitabilityReasons.any { it.contains("Traveler composition") && it.contains("did not affect ranking") })
        assertFalse(route.suitabilityReasons.any { it.contains("Assistance requirements") && it.contains("did not affect ranking") })
        assertTrue(route.preferenceCaveats.any { it.contains("Highway avoidance is not supported") })
    }

    @Test
    fun `Valhalla facade delegates route requests through the ContextRoute backend adapter`() = runTest {
        val expected = RoutingResult.Success(emptyList(), "Valhalla", "auto")
        var capturedForceRefresh: Boolean? = null
        val backend = object : RoutingProvider {
            override suspend fun findRoutes(
                start: GeoPoint,
                destination: GeoPoint,
                preferences: TravelPreferencesState,
                localHazards: List<com.example.data.model.HazardReport>,
                forceRefresh: Boolean
            ): RoutingResult {
                capturedForceRefresh = forceRefresh
                return expected
            }
        }

        val result = ValhallaRoutingProvider(backendProvider = backend).findRoutes(
            start = GeoPoint(13.0, 80.0),
            destination = GeoPoint(13.1, 80.1),
            preferences = TravelPreferencesState(),
            localHazards = emptyList(),
            forceRefresh = true
        )

        assertEquals(expected, result)
        assertTrue(capturedForceRefresh == true)
    }

}
