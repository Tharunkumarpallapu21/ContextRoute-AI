package com.example.data.provider

import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.remote.BackendUrlValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OsrmRoutingProviderTest {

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
    fun `osrm provider returns success when valid osrm json is parsed`() {
        val rawJson = OsrmRoutingProvider.parseOsrmRouteJson(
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
    fun `parse backend error message extracts detail and message fields`() {
        val detailJson = """{"error": {"code": "http_400", "message": "No drivable route found between these locations."}}"""
        val detailExtracted = OsrmRoutingProvider.parseBackendErrorMessage(detailJson)
        assertEquals("No drivable route found between these locations.", detailExtracted)

        val directDetail = """{"detail": "Routing service is temporarily unavailable."}"""
        val extracted = OsrmRoutingProvider.parseBackendErrorMessage(directDetail)
        assertEquals("Routing service is temporarily unavailable.", extracted)

        val emptyExtracted = OsrmRoutingProvider.parseBackendErrorMessage("")
        assertEquals("", emptyExtracted)
    }
}
