package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.ValhallaLegDto
import com.example.data.model.ValhallaManeuverDto
import com.example.data.model.ValhallaResponseDto
import com.example.data.model.ValhallaSummaryDto
import com.example.data.model.ValhallaTripDto
import org.junit.Assert.assertEquals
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
        assertEquals("Valhalla Comfort Routing Engine", success.providerName)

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
}
