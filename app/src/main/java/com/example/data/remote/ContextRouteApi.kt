package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GuestSessionCreateRequestDto(
    val installation_id: String,
    val device_info: String? = null,
    val app_version: String? = null
)

@JsonClass(generateAdapter = true)
data class GuestSessionCreateResponseDto(
    val guest_token: String,
    val recovery_secret: String,
    val installation_id: String,
    val created_at: String,
    val expires_at: String
)

@JsonClass(generateAdapter = true)
data class GuestSessionRecoverRequestDto(
    val installation_id: String,
    val recovery_secret: String
)

@JsonClass(generateAdapter = true)
data class GuestSessionRecoverResponseDto(
    val guest_token: String,
    val recovery_secret: String,
    val status: String
)

@JsonClass(generateAdapter = true)
data class GeoPointDto(
    val latitude: Double,
    val longitude: Double
)

@JsonClass(generateAdapter = true)
data class RouteStepDto(
    val instruction: String,
    val road_name: String,
    val distance_meters: Double,
    val duration_seconds: Double,
    val maneuver_location: GeoPointDto? = null
)

@JsonClass(generateAdapter = true)
data class HazardReportItemDto(
    val report_id: String,
    val hazard_type: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val location_name: String,
    val photo_path: String? = null,
    val created_at_millis: Long,
    val local_status: String? = null,
    val sync_status_label: String? = null
)

@JsonClass(generateAdapter = true)
data class RouteAlternativeDto(
    val route_id: String,
    val route_label: String,
    val distance_km: Double,
    val duration_minutes: Int,
    val characteristics: List<String> = emptyList(),
    val highway_names: List<String> = emptyList(),
    val toll_note: String? = null,
    val road_condition_note: String? = null,
    val suitability_reasons: List<String> = emptyList(),
    val preference_caveats: List<String> = emptyList(),
    val nearby_hazards: List<HazardReportItemDto> = emptyList(),
    val geometry: List<GeoPointDto> = emptyList(),
    val steps: List<RouteStepDto> = emptyList(),
    val provenance: String? = null
)

@JsonClass(generateAdapter = true)
data class RouteCalculateRequestDto(
    val start: GeoPointDto,
    val destination: GeoPointDto,
    val preferences: Map<String, Any?>? = null
)

@JsonClass(generateAdapter = true)
data class RouteCalculateResponseDto(
    val status: String,
    val provider_name: String,
    val profile_used: String,
    val routes: List<RouteAlternativeDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeocodedPlaceDto(
    val id: String,
    val title: String,
    val subtitle: String,
    val coordinates: GeoPointDto,
    val provenance: String? = null,
    val linked_destination_id: String? = null
)

@JsonClass(generateAdapter = true)
data class GeocodingSearchResponseDto(
    val status: String,
    val note: String? = null,
    val places: List<GeocodedPlaceDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class GeocodingSuggestionsResponseDto(
    val suggestions: List<GeocodedPlaceDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ReverseGeocodeResponseDto(
    val status: String,
    val display_name: String,
    val subtitle: String
)

@JsonClass(generateAdapter = true)
data class HazardSubmitRequestDto(
    val client_report_id: String,
    val hazard_type: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val location_name: String,
    val photo_base64: String? = null,
    val created_at_millis: Long? = null
)

@JsonClass(generateAdapter = true)
data class HazardSubmitResponseDto(
    val report_id: String,
    val client_report_id: String,
    val status: String,
    val sync_status_label: String,
    val created_at_millis: Long
)

@JsonClass(generateAdapter = true)
data class NearbyHazardsResponseDto(
    val hazards: List<HazardReportItemDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class HazardSyncBatchRequestDto(
    val reports: List<HazardSubmitRequestDto>
)

@JsonClass(generateAdapter = true)
data class HazardSyncItemResultDto(
    val client_report_id: String,
    val server_report_id: String,
    val status: String,
    val message: String
)

@JsonClass(generateAdapter = true)
data class HazardSyncBatchResponseDto(
    val synced_count: Int,
    val results: List<HazardSyncItemResultDto> = emptyList()
)

interface ContextRouteApiService {

    @POST("auth/guest-session")
    suspend fun createGuestSession(
        @Body request: GuestSessionCreateRequestDto
    ): Response<GuestSessionCreateResponseDto>

    @POST("auth/guest-session/recover")
    suspend fun recoverGuestSession(
        @Body request: GuestSessionRecoverRequestDto
    ): Response<GuestSessionRecoverResponseDto>

    @POST("routing/calculate")
    suspend fun calculateRoute(
        @Header("X-Guest-Token") token: String?,
        @Body request: RouteCalculateRequestDto
    ): Response<RouteCalculateResponseDto>

    @GET("geocoding/search")
    suspend fun searchPlaces(
        @Query("query") query: String
    ): Response<GeocodingSearchResponseDto>

    @GET("geocoding/suggestions")
    suspend fun getSuggestions(
        @Query("query") query: String,
        @Query("limit") limit: Int = 5
    ): Response<GeocodingSuggestionsResponseDto>

    @GET("geocoding/reverse")
    suspend fun reverseGeocode(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double
    ): Response<ReverseGeocodeResponseDto>

    @POST("hazards")
    suspend fun submitHazard(
        @Header("X-Guest-Token") token: String?,
        @Body request: HazardSubmitRequestDto
    ): Response<HazardSubmitResponseDto>

    @POST("hazards/sync")
    suspend fun syncBatchHazards(
        @Header("X-Guest-Token") token: String?,
        @Body request: HazardSyncBatchRequestDto
    ): Response<HazardSyncBatchResponseDto>

    @GET("hazards/nearby")
    suspend fun getNearbyHazards(
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("radius_km") radiusKm: Double = 5.0
    ): Response<NearbyHazardsResponseDto>
}
