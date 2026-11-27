package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import com.example.data.model.ReverseGeocodeResult
import com.example.data.model.RouteAlternative
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.remote.BackendClientProvider
import com.example.data.remote.GeoPointDto
import com.example.data.remote.HazardReportItemDto
import com.example.data.remote.RouteCalculateRequestDto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Deprecated("Use OsrmRoutingProvider directly; it implements the current /api/v1/routing/routes contract.")
class BackendRoutingProvider(
    private val currentContractProvider: RoutingProvider = OsrmRoutingProvider()
) : RoutingProvider {
    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = currentContractProvider.findRoutes(start, destination, preferences, localHazards)
}

class BackendGeocodingProvider(
    private val clientProvider: BackendClientProvider,
    private val fallbackProvider: GeocodingProvider = LocalDirectoryGeocodingProvider()
) : GeocodingProvider {

    override suspend fun searchIndia(query: String): GeocodingResult = withContext(Dispatchers.IO) {
        val result = runCatching {
            val resp = clientProvider.apiService.searchPlaces(query.trim())
            if (resp.isSuccessful && resp.body() != null) {
                val places = resp.body()!!.places.map { dto ->
                    GeocodedPlace(
                        id = dto.id,
                        title = dto.title,
                        subtitle = dto.subtitle,
                        coordinates = GeoPoint(latitude = dto.coordinates.latitude, longitude = dto.coordinates.longitude),
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER,
                        linkedDestinationId = dto.linked_destination_id
                    )
                }
                GeocodingResult.Success(places = places, note = resp.body()!!.note ?: "ContextRoute API")
            } else null
        }.getOrNull()

        result ?: fallbackProvider.searchIndia(query)
    }

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult = withContext(Dispatchers.IO) {
        val result = runCatching {
            val resp = clientProvider.apiService.reverseGeocode(lat = point.latitude, lon = point.longitude)
            if (resp.isSuccessful && resp.body() != null) {
                val body = resp.body()!!
                ReverseGeocodeResult.Success(displayName = body.display_name, subtitle = body.subtitle)
            } else null
        }.getOrNull()

        result ?: fallbackProvider.reverseGeocode(point)
    }
}
