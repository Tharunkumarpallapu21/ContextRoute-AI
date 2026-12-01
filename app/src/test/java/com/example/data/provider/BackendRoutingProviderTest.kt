package com.example.data.provider

import com.example.data.model.AssistanceRequirement
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.TravelPurpose
import com.example.data.remote.BackendClientProvider
import com.example.data.remote.ContextRouteApiService
import com.example.data.remote.GeoPointDto
import com.example.data.remote.GeocodingSearchResponseDto
import com.example.data.remote.GeocodingSuggestionsResponseDto
import com.example.data.remote.GuestSessionCreateRequestDto
import com.example.data.remote.GuestSessionCreateResponseDto
import com.example.data.remote.GuestSessionRecoverRequestDto
import com.example.data.remote.GuestSessionRecoverResponseDto
import com.example.data.remote.HazardSubmitRequestDto
import com.example.data.remote.HazardSubmitResponseDto
import com.example.data.remote.HazardSyncBatchRequestDto
import com.example.data.remote.HazardSyncBatchResponseDto
import com.example.data.remote.NearbyHazardsResponseDto
import com.example.data.remote.ReverseGeocodeResponseDto
import com.example.data.remote.RouteAlternativeDto
import com.example.data.remote.RouteCalculateRequestDto
import com.example.data.remote.RouteCalculateResponseDto
import com.example.data.remote.RouteStepDto
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response

class BackendRoutingProviderTest {

    private open class FakeContextRouteApiService : ContextRouteApiService {
        override suspend fun createGuestSession(request: GuestSessionCreateRequestDto): Response<GuestSessionCreateResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun recoverGuestSession(request: GuestSessionRecoverRequestDto): Response<GuestSessionRecoverResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun calculateRoute(token: String?, request: RouteCalculateRequestDto): Response<RouteCalculateResponseDto> {
            val routeDto = RouteAlternativeDto(
                route_id = "backend_route_1",
                route_label = "Fastest Route",
                distance_km = 12.5,
                duration_minutes = 25,
                characteristics = listOf("Highway corridor"),
                highway_names = listOf("NH44"),
                toll_note = "Includes toll plazas",
                road_condition_note = "Good condition",
                suitability_reasons = listOf("Tailored for accessibility", "Fastest route"),
                preference_caveats = emptyList(),
                nearby_hazards = emptyList(),
                geometry = listOf(
                    GeoPointDto(13.0827, 80.2707),
                    GeoPointDto(13.0900, 80.2800)
                ),
                steps = listOf(
                    RouteStepDto(
                        instruction = "Drive straight on NH44",
                        road_name = "NH44",
                        distance_meters = 12500.0,
                        duration_seconds = 1500.0
                    )
                )
            )

            val responseBody = RouteCalculateResponseDto(
                status = "SUCCESS",
                provider_name = "ContextRoute Backend Engine",
                profile_used = "driving",
                routes = listOf(routeDto)
            )
            return Response.success(responseBody)
        }

        override suspend fun searchPlaces(query: String): Response<GeocodingSearchResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun getSuggestions(query: String, limit: Int): Response<GeocodingSuggestionsResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun reverseGeocode(lat: Double, lon: Double): Response<ReverseGeocodeResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun submitHazard(token: String?, request: HazardSubmitRequestDto): Response<HazardSubmitResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun syncBatchHazards(token: String?, request: HazardSyncBatchRequestDto): Response<HazardSyncBatchResponseDto> {
            throw UnsupportedOperationException()
        }

        override suspend fun getNearbyHazards(lat: Double, lon: Double, radiusKm: Double): Response<NearbyHazardsResponseDto> {
            throw UnsupportedOperationException()
        }
    }

    private class FakeFallbackRoutingProvider : RoutingProvider {
        var fallbackCalled = false
        override suspend fun findRoutes(
            start: GeoPoint,
            destination: GeoPoint,
            preferences: TravelPreferencesState,
            localHazards: List<HazardReport>
        ): RoutingResult {
            fallbackCalled = true
            return RoutingResult.Unavailable("Fallback unavailable", "Fallback triggered")
        }
    }

    @Test
    fun `unsupported journey and accessibility context is disclosed and not claimed as tailored`() = runTest {
        val fakeApiService = FakeContextRouteApiService()
        val clientProvider = BackendClientProvider(customApiService = fakeApiService)
        val fallbackProvider = FakeFallbackRoutingProvider()
        val backendRoutingProvider = BackendRoutingProvider(clientProvider, fallbackProvider)

        val preferences = TravelPreferencesState(
            selectedPurpose = TravelPurpose.FAMILY_TRIP,
            assistanceRequirements = setOf(AssistanceRequirement.ACCESSIBILITY),
            routePreferences = setOf(RoutePreferenceOption.ACCESSIBILITY_SUPPORT)
        )

        val start = GeoPoint(13.0827, 80.2707)
        val dest = GeoPoint(13.0900, 80.2800)

        val result = backendRoutingProvider.findRoutes(start, dest, preferences, emptyList())

        assertTrue(result is RoutingResult.Success)
        val success = result as RoutingResult.Success
        val route = success.routes.first()

        // 1. Accessibility & journey disclosures must be present in preferenceCaveats
        assertTrue("Preference caveats should not be empty", route.preferenceCaveats.isNotEmpty())

        val hasAccessibilityCaveat = route.preferenceCaveats.any {
            it.contains("accessibility", ignoreCase = true) ||
            it.contains("step-free", ignoreCase = true) ||
            it.contains("curb-ramp", ignoreCase = true)
        }
        assertTrue("Accessibility step-free caveat must be disclosed", hasAccessibilityCaveat)

        val hasPurposeCaveat = route.preferenceCaveats.any {
            it.contains("journey purpose", ignoreCase = true) ||
            it.contains("purpose", ignoreCase = true)
        }
        assertTrue("Journey purpose caveat must be disclosed", hasPurposeCaveat)

        // 2. Suitability reasons should not falsely claim 'Tailored for accessibility' without qualification
        val hasFalseTailoredClaim = route.suitabilityReasons.any {
            it.equals("Tailored for accessibility", ignoreCase = true)
        }
        assertFalse("Should not falsely claim tailored for accessibility without qualification", hasFalseTailoredClaim)
    }

    @Test
    fun `backend routing provider succeeds when remote API returns valid routes`() = runTest {
        val fakeApiService = FakeContextRouteApiService()
        val clientProvider = BackendClientProvider(customApiService = fakeApiService)
        val fallbackProvider = FakeFallbackRoutingProvider()
        val backendRoutingProvider = BackendRoutingProvider(clientProvider, fallbackProvider)

        val start = GeoPoint(13.0827, 80.2707)
        val dest = GeoPoint(13.0900, 80.2800)

        val result = backendRoutingProvider.findRoutes(start, dest, TravelPreferencesState(), emptyList())

        assertTrue(result is RoutingResult.Success)
        val success = result as RoutingResult.Success
        assertEquals("ContextRoute Backend Engine", success.providerName)
        assertEquals(1, success.routes.size)
        assertEquals(12.5, success.routes.first().distanceKm, 0.01)
        assertFalse(fallbackProvider.fallbackCalled)
    }

    @Test
    fun `backend routing provider falls back to OSRM when remote API fails`() = runTest {
        val failingApiService = object : FakeContextRouteApiService() {
            override suspend fun calculateRoute(token: String?, request: RouteCalculateRequestDto): Response<RouteCalculateResponseDto> {
                val errBody = "Internal Server Error".toResponseBody("text/plain".toMediaTypeOrNull())
                return Response.error(500, errBody)
            }
        }
        val clientProvider = BackendClientProvider(customApiService = failingApiService)
        val fallbackProvider = FakeFallbackRoutingProvider()
        val backendRoutingProvider = BackendRoutingProvider(clientProvider, fallbackProvider)

        val start = GeoPoint(13.0827, 80.2707)
        val dest = GeoPoint(13.0900, 80.2800)

        val result = backendRoutingProvider.findRoutes(start, dest, TravelPreferencesState(), emptyList())

        assertTrue(fallbackProvider.fallbackCalled)
        assertTrue(result is RoutingResult.Unavailable)
    }
}
