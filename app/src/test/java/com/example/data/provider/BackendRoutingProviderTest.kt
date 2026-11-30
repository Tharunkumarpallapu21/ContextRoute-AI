package com.example.data.provider

import com.example.data.model.AssistanceRequirement
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.VehicleType
import com.example.data.remote.BackendUrlValidator
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackendRoutingProviderTest {

    @Test
    fun `backend url validator rejects blank and enforces https in release`() {
        val blankResult = BackendUrlValidator.validateBaseUrl("", isDebug = true)
        assertTrue(blankResult.isFailure)

        val invalidProtocol = BackendUrlValidator.validateBaseUrl("ftp://localhost:8000", isDebug = true)
        assertTrue(invalidProtocol.isFailure)

        val releaseHttp = BackendUrlValidator.validateBaseUrl("http://api.contextroute.example.com", isDebug = false)
        assertTrue(releaseHttp.isFailure)

        val releaseHttps = BackendUrlValidator.validateBaseUrl("https://api.contextroute.example.com/", isDebug = false)
        assertTrue(releaseHttps.isSuccess)
        assertEquals("https://api.contextroute.example.com", releaseHttps.getOrNull())

        val debugHttp = BackendUrlValidator.validateBaseUrl("http://10.0.2.2:8000", isDebug = true)
        assertTrue(debugHttp.isSuccess)
    }

    @Test
    fun `backend Valhalla provider returns success when valid backend Valhalla json is parsed`() {
        val rawJson = BackendRoutingProvider.parseBackendRouteJson(
            rawJson = """
                {
                  "code": "Ok",
                  "routes": [
                    {
                      "distance": 15000.0,
                      "duration": 900.0,
                      "geometry": {"coordinates": [[77.5946, 12.9716], [77.6000, 12.9800]]},
                      "legs": [{"steps": [{"instruction": "Turn left onto Kasturba Road", "name": "Kasturba Road", "distance": 5000.0, "duration": 300.0}]}]
                    }
                  ]
                }
            """.trimIndent(),
            preferences = TravelPreferencesState(),
            localHazards = emptyList(),
            profileUsed = "driving"
        )

        assertTrue(rawJson is RoutingResult.Success)
        val success = rawJson as RoutingResult.Success
        assertEquals(1, success.routes.size)
        assertEquals(15.0, success.routes.first().distanceKm, 0.01)
        assertEquals("Turn left onto Kasturba Road", success.routes.first().steps.first().instruction)
    }

    @Test
    fun `unsupported journey and accessibility context is disclosed and not claimed as tailored`() {
        val result = BackendRoutingProvider.parseBackendRouteJson(
            rawJson = """
                {
                  "code": "Ok",
                  "routes": [
                    {
                      "distance": 15000.0,
                      "duration": 900.0,
                      "geometry": {"coordinates": [[77.5946, 12.9716], [77.6000, 12.9800]]},
                      "legs": [{"steps": [{"instruction": "Continue", "name": "Main Road", "distance": 15000.0, "duration": 900.0}]}]
                    }
                  ]
                }
            """.trimIndent(),
            preferences = TravelPreferencesState(
                selectedPurpose = TravelPurpose.FAMILY_TRIP,
                travellingWith = setOf(TravellingWithOption.SENIORS, TravellingWithOption.CHILDREN),
                assistanceRequirements = setOf(AssistanceRequirement.ACCESSIBILITY),
                selectedVehicle = VehicleType.SUV
            ),
            localHazards = emptyList(),
            profileUsed = "driving"
        )

        assertTrue(result is RoutingResult.Success)
        val reasons = (result as RoutingResult.Success).routes.single().suitabilityReasons
        assertTrue(reasons.any { it.contains("Journey purpose recorded") && it.contains("does not use") })
        assertTrue(reasons.any { it.contains("Traveler context recorded") && it.contains("does not change ranking") })
        assertTrue(reasons.any { it.contains("Assistance context recorded") && it.contains("does not change ranking") })
        assertTrue(reasons.any { it.contains("generic driving profile") && it.contains("vehicle-specific restrictions") })
        assertTrue(reasons.none { it.contains("Tailored for") || it.startsWith("Considers ") })
    }

    @Test
    fun `Valhalla provider costing order is preserved instead of being replaced by fastest first`() {
        val result = BackendRoutingProvider.parseBackendRouteJson(
            rawJson = """
                {
                  "code": "Ok",
                  "routes": [
                    {"distance": 20000.0, "duration": 1800.0,
                     "geometry": {"coordinates": [[77.5946, 12.9716], [77.6000, 12.9800]]},
                     "legs": [{"steps": [{"instruction": "Preferred costing route", "name": "Main Road", "distance": 20000.0, "duration": 1800.0}]}]},
                    {"distance": 12000.0, "duration": 600.0,
                     "geometry": {"coordinates": [[77.5946, 12.9716], [77.6100, 12.9900]]},
                     "legs": [{"steps": [{"instruction": "Faster alternative", "name": "Other Road", "distance": 12000.0, "duration": 600.0}]}]}
                  ]
                }
            """.trimIndent(),
            preferences = TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)),
            localHazards = emptyList(),
            profileUsed = "auto",
            providerName = "Valhalla",
            providerAppliedPreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)
        )
        assertTrue(result is RoutingResult.Success)
        val routes = (result as RoutingResult.Success).routes
        assertEquals(2, routes.size)
        assertEquals("Preferred costing route", routes.first().steps.first().instruction)
    }


    @Test
    fun `Valhalla pedestrian applied context is not described as unsupported`() {
        val result = BackendRoutingProvider.parseBackendRouteJson(
            rawJson = """
                {
                  "code":"Ok",
                  "routes":[{
                    "distance":15000.0,
                    "duration":900.0,
                    "geometry":{"coordinates":[[77.5946,12.9716],[77.6000,12.9800]]},
                    "legs":[{"steps":[{"instruction":"Continue","name":"Main Road","distance":15000.0,"duration":900.0}]}]
                  }]
                }
            """.trimIndent(),
            preferences = TravelPreferencesState(
                selectedVehicle = VehicleType.WALKING,
                selectedPurpose = TravelPurpose.NIGHT_TRAVEL,
                travellingWith = setOf(TravellingWithOption.SENIORS),
                assistanceRequirements = setOf(AssistanceRequirement.PREGNANCY_SUPPORT)
            ),
            localHazards = emptyList(),
            profileUsed = "pedestrian",
            providerName = "Valhalla",
            providerNotes = listOf(
                "Valhalla pedestrian costing applied a soft preference for flatter routes and fewer mapped steps for senior/mobility context.",
                "Valhalla pedestrian costing applied use_lit=1 for night travel."
            )
        )

        assertTrue(result is RoutingResult.Success)
        val route = (result as RoutingResult.Success).routes.single()
        assertTrue(route.suitabilityReasons.any { it.contains("provider order preserved") })
        assertTrue(route.suitabilityReasons.none { it.contains("Trip purpose") && it.contains("did not affect ranking") })
        assertTrue(route.suitabilityReasons.none { it.contains("Traveler composition") && it.contains("did not affect ranking") })
        assertTrue(route.suitabilityReasons.none { it.contains("Assistance requirements") && it.contains("did not affect ranking") })
    }

    @Test
    fun `Valhalla toll highway and rough road attributes are surfaced as provider evidence`() {
        val result = BackendRoutingProvider.parseBackendRouteJson(
            rawJson = """
                {
                  "code": "Ok",
                  "routes": [
                    {
                      "distance": 15000.0,
                      "duration": 900.0,
                      "geometry": {"coordinates": [[77.5946, 12.9716], [77.6000, 12.9800]]},
                      "legs": [{"steps": [{
                        "instruction": "Continue on Main Road",
                        "name": "Main Road",
                        "distance": 15000.0,
                        "duration": 900.0,
                        "maneuver": {"type": "continue", "location": [77.5946, 12.9716],
                                     "toll": true, "highway": true, "rough": true}
                      }]}]
                    }
                  ]
                }
            """.trimIndent(),
            preferences = TravelPreferencesState(routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)),
            localHazards = emptyList(),
            profileUsed = "auto",
            providerName = "Valhalla",
            providerAppliedPreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS)
        )
        assertTrue(result is RoutingResult.Success)
        val route = (result as RoutingResult.Success).routes.single()
        assertTrue(route.routeId.startsWith("valhalla_route_"))
        assertTrue(route.tollNote?.contains("flags 1 toll maneuver") == true)
        assertTrue(route.roadConditionNote?.contains("flags 1 rough/unpaved") == true)
        assertTrue(route.suitabilityReasons.any { it.contains("flag 1 highway maneuver") })
    }


    @Test
    fun `backend routing retries a transient server error and then parses provider response`() = runBlocking {
        var calls = 0
        val body = """
            {
              "data": {
                "routes": [{
                  "distance_meters": 12500.0,
                  "duration_seconds": 900.0,
                  "geometry": {"type":"LineString","coordinates":[[80.2707,13.0827],[79.4192,13.6288]]},
                  "steps": [{
                    "instruction":"Continue on Main Road",
                    "name":"Main Road",
                    "distance_meters":12500.0,
                    "duration_seconds":900.0,
                    "maneuver":{"type":"continue","location":[80.2707,13.0827]},
                    "ref":"NH44"
                  }]
                }],
                "provider":"Valhalla",
                "profile_used":"driving",
                "provider_applied_preferences":[],
                "provider_notes":[]
              }
            }
        """.trimIndent()
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            calls++
            val code = if (calls == 1) 503 else 200
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message(if (code == 200) "OK" else "Unavailable")
                .body((if (code == 200) body else "{}").toResponseBody("application/json".toMediaType()))
                .build()
        }.build()

        val result = BackendRoutingProvider(client = http).findRoutes(
            start = com.example.data.model.GeoPoint(13.0827, 80.2707),
            destination = com.example.data.model.GeoPoint(13.6288, 79.4192),
            preferences = TravelPreferencesState(),
            localHazards = emptyList()
        )

        assertEquals(2, calls)
        assertTrue(result is RoutingResult.Success)
        assertEquals("Valhalla", (result as RoutingResult.Success).providerName)
        assertEquals(12.5, result.routes.single().distanceKm, 0.001)
    }

    @Test
    fun `backend route mapping preserves road reference and maneuver location`() {
        val mapped = BackendRouteDto(
            distance_meters = 1500.0,
            duration_seconds = 180.0,
            geometry = BackendGeometryDto(
                coordinates = listOf(listOf(80.27, 13.08), listOf(80.28, 13.09))
            ),
            steps = listOf(
                BackendStepDto(
                    instruction = "Turn left onto NH16",
                    name = "National Highway 16",
                    ref = "NH16",
                    distance_meters = 500.0,
                    duration_seconds = 60.0,
                    maneuver = mapOf(
                        "type" to "turn",
                        "modifier" to "left",
                        "location" to listOf(80.275, 13.085)
                    )
                )
            )
        ).toBackendRouteDto()

        val step = mapped.legs!!.first().steps!!.first()
        assertEquals("NH16", step.ref)
        assertEquals("Turn left onto NH16", step.instruction)
        assertEquals("turn", step.maneuver?.type)
        assertEquals(listOf(80.275, 13.085), step.maneuver?.location)
    }

    @Test
    fun `parse backend error message extracts detail and message fields`() {
        val detailJson = """{"error": {"code": "http_400", "message": "No drivable route found between these locations."}}"""
        val detailExtracted = BackendRoutingProvider.parseBackendErrorMessage(detailJson)
        assertEquals("No drivable route found between these locations.", detailExtracted)

        val directDetail = """{"detail": "Routing service is temporarily unavailable."}"""
        val extracted = BackendRoutingProvider.parseBackendErrorMessage(directDetail)
        assertEquals("Routing service is temporarily unavailable.", extracted)

        val emptyExtracted = BackendRoutingProvider.parseBackendErrorMessage("")
        assertEquals("", emptyExtracted)
    }
}
