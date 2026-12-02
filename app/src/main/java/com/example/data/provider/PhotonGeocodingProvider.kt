package com.example.data.provider

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.ReverseGeocodeResult
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

internal data class PhotonGeometryDto(
    val type: String? = null,
    val coordinates: List<Double>? = null // [lon, lat]
)

internal data class PhotonPropertiesDto(
    @Json(name = "osm_id") val osmId: Long? = null,
    @Json(name = "osm_type") val osmType: String? = null,
    @Json(name = "osm_key") val osmKey: String? = null,
    @Json(name = "osm_value") val osmValue: String? = null,
    val name: String? = null,
    val street: String? = null,
    val housenumber: String? = null,
    val postcode: String? = null,
    val city: String? = null,
    val district: String? = null,
    val state: String? = null,
    val country: String? = null,
    val type: String? = null
)

internal data class PhotonFeatureDto(
    val type: String? = null,
    val geometry: PhotonGeometryDto? = null,
    val properties: PhotonPropertiesDto? = null
)

internal data class PhotonResponseDto(
    val type: String? = null,
    val features: List<PhotonFeatureDto>? = null
)

/**
 * Real-time location autocomplete provider backed by Photon (OpenStreetMap).
 * Endpoint: https://photon.komoot.io/api/
 */
class PhotonGeocodingProvider(
    private val client: OkHttpClient = defaultOkHttpClient(),
    private val reverseProvider: GeocodingProvider = NominatimOsmGeocodingProvider(client)
) : GeocodingProvider {

    override suspend fun searchIndia(query: String): GeocodingResult = searchIndiaWithBias(query, null)

    override suspend fun searchIndiaWithBias(
        query: String,
        biasPoint: GeoPoint?
    ): GeocodingResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext GeocodingResult.Success(emptyList())
        }

        val urlBuilder = "https://photon.komoot.io/api/".toHttpUrl().newBuilder()
            .addQueryParameter("q", trimmed)
            .addQueryParameter("limit", "8")
            .addQueryParameter("lang", "en")

        // Add geographic location bias if coordinates are valid
        if (biasPoint != null && biasPoint.latitude != 0.0 && biasPoint.longitude != 0.0) {
            urlBuilder.addQueryParameter("lat", String.format(Locale.ENGLISH, "%.6f", biasPoint.latitude))
            urlBuilder.addQueryParameter("lon", String.format(Locale.ENGLISH, "%.6f", biasPoint.longitude))
        }

        val request = Request.Builder()
            .url(urlBuilder.build())
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .header("Accept", "application/json")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext GeocodingResult.Unavailable(
                        "Photon autocomplete service unavailable (HTTP ${response.code})."
                    )
                }
                val body = response.body?.string().orEmpty()
                val places = parsePhotonGeoJson(body)
                GeocodingResult.Success(
                    places = places,
                    note = "Photon OpenStreetMap"
                )
            }
        }.getOrElse {
            GeocodingResult.Unavailable("Photon autocomplete service offline or network timed out.")
        }
    }

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult {
        return reverseProvider.reverseGeocode(point)
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val responseAdapter = moshi.adapter(PhotonResponseDto::class.java)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .build()

        fun parsePhotonGeoJson(rawJson: String): List<GeocodedPlace> {
            if (rawJson.isBlank()) return emptyList()
            val responseDto = runCatching { responseAdapter.fromJson(rawJson) }.getOrNull()
                ?: return emptyList()

            val features = responseDto.features.orEmpty()
            val results = mutableListOf<GeocodedPlace>()

            features.forEachIndexed { i, feature ->
                val coords = feature.geometry?.coordinates ?: return@forEachIndexed
                // GeoJSON format: coordinates are [longitude, latitude]
                if (coords.size < 2) return@forEachIndexed
                val lon = coords[0]
                val lat = coords[1]
                if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0 || (lat == 0.0 && lon == 0.0)) {
                    return@forEachIndexed
                }

                val props = feature.properties ?: return@forEachIndexed
                val name = props.name.orEmpty().trim()
                val city = props.city.orEmpty().trim()
                val district = props.district.orEmpty().trim()
                val state = props.state.orEmpty().trim()
                val country = props.country.orEmpty().trim()
                val street = props.street.orEmpty().trim()
                val houseNumber = props.housenumber.orEmpty().trim()

                val title = when {
                    name.isNotBlank() -> name
                    street.isNotBlank() -> if (houseNumber.isNotBlank()) "$houseNumber $street" else street
                    city.isNotBlank() -> city
                    district.isNotBlank() -> district
                    state.isNotBlank() -> state
                    else -> "Selected Location"
                }

                val subtitleParts = buildList {
                    if (street.isNotBlank() && !street.equals(title, ignoreCase = true)) add(street)
                    if (city.isNotBlank() && !city.equals(title, ignoreCase = true)) add(city)
                    if (district.isNotBlank() && !district.equals(title, ignoreCase = true) && !district.equals(city, ignoreCase = true)) add(district)
                    if (state.isNotBlank() && !state.equals(title, ignoreCase = true)) add(state)
                    if (country.isNotBlank() && !country.equals(title, ignoreCase = true)) add(country)
                }

                val subtitle = if (subtitleParts.isNotEmpty()) {
                    subtitleParts.joinToString(", ")
                } else {
                    "India"
                }

                val osmId = props.osmId ?: i.toLong()
                val osmType = props.osmType ?: "node"
                val stableId = "photon_${osmType.lowercase()}_$osmId"

                results.add(
                    GeocodedPlace(
                        id = stableId,
                        title = title,
                        subtitle = subtitle,
                        coordinates = GeoPoint(lat, lon),
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }
            return results
        }
    }
}
