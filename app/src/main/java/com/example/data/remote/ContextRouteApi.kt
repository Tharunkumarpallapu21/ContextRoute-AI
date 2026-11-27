package com.example.data.remote

import com.squareup.moshi.JsonClass
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class GeoPointDto(
    val latitude: Double,
    val longitude: Double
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

/**
 * Public geocoding reads only. Device identity, route calculation and hazard
 * submission use their current typed adapters and are intentionally not
 * represented by the removed legacy /auth, /routing/calculate or /hazards/sync
 * Retrofit contracts.
 */
interface ContextRouteApiService {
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
}
