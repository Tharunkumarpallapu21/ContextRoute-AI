package com.example.data.provider

import com.example.data.model.GeoPoint
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.VehicleType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextRouteBackendRoutingProviderTest {

    private val payload = """
        {
          "data": {
            "routes": [{
              "distance_meters": 12500.0,
              "duration_seconds": 900.0,
              "geometry": {
                "type": "LineString",
                "coordinates": [[80.2707,13.0827],[79.4192,13.6288]]
              },
              "steps": [{
                "instruction": "Turn left onto NH 44",
                "name": "NH 44",
                "distance_meters": 12500.0,
                "duration_seconds": 900.0,
                "maneuver": {"type":"turn","location":[80.2707,13.0827]},
                "ref": "NH44"
              }]
            }],
            "provider": "Valhalla",
            "profile_used": "auto",
            "provider_applied_preferences": ["avoid_highways","avoid_tolls"],
            "provider_notes": ["Valhalla highway/toll avoidance uses soft costing preferences; they reduce willingness but do not guarantee exclusion."],
            "is_cached": false,
            "estimate_type": "static_route_estimate",
            "traffic_aware": false
          },
          "meta": {
            "source": "Valhalla",
            "freshness": "recently_refreshed",
            "is_cached": false
          }
        }
    """.trimIndent()

    @Test
    fun `backend route request forwards preferences and preserves provider route data`() = runTest {
        var capturedBody = ""
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            capturedBody = chain.request().body!!.let { body ->
                okio.Buffer().also(body::writeTo).readUtf8()
            }
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(payload.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val provider = ContextRouteBackendRoutingProvider(
            baseUrl = "https://api.example.test",
            client = http
        )

        val result = provider.findRoutes(
            start = GeoPoint(13.0827, 80.2707),
            destination = GeoPoint(13.6288, 79.4192),
            preferences = TravelPreferencesState(
                selectedVehicle = VehicleType.CAR,
                routePreferences = setOf(RoutePreferenceOption.AVOID_HIGHWAYS, RoutePreferenceOption.AVOID_TOLLS)
            ),
            localHazards = emptyList()
        )

        assertTrue(capturedBody.contains("\"selected_vehicle\":\"car\""))
        assertTrue(capturedBody.contains("\"avoid_highways\""))
        assertTrue(capturedBody.contains("\"avoid_tolls\""))
        assertTrue(result is RoutingResult.Success)
        val success = result as RoutingResult.Success
        assertEquals("Valhalla", success.providerName)
        assertEquals("auto", success.profileUsed)
        val route = success.routes.single()
        assertEquals(12.5, route.distanceKm, 0.001)
        assertEquals(15, route.durationMinutes)
        assertEquals(2, route.geometry.size)
        assertEquals("NH 44", route.steps.single().roadName)
        assertEquals(GeoPoint(13.0827, 80.2707), route.steps.single().maneuverLocation)
        assertTrue(route.suitabilityReasons.any { it.contains("provider order preserved") })
    }

    @Test
    fun `backend route provider retries transient server responses`() = runTest {
        var calls = 0
        val http = OkHttpClient.Builder().addInterceptor { chain ->
            calls++
            val code = if (calls == 1) 503 else 200
            val body = if (code == 200) payload else "{}"
            Response.Builder()
                .request(chain.request())
                .protocol(Protocol.HTTP_1_1)
                .code(code)
                .message(if (code == 200) "OK" else "Unavailable")
                .body(body.toResponseBody("application/json".toMediaType()))
                .build()
        }.build()
        val provider = ContextRouteBackendRoutingProvider(
            baseUrl = "https://api.example.test",
            client = http
        )

        val result = provider.findRoutes(
            GeoPoint(13.0827, 80.2707),
            GeoPoint(13.6288, 79.4192),
            TravelPreferencesState(),
            emptyList()
        )

        assertEquals(2, calls)
        assertTrue(result is RoutingResult.Success)
    }
}
