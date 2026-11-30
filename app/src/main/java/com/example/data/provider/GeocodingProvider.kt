package com.example.data.provider

import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.ReverseGeocodeResult
import com.example.data.repository.ExploreRepository
import com.example.data.repository.LocalExploreRepository
import com.example.data.repository.LocalNearbyRepository
import com.example.data.repository.NearbyRepository
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

interface GeocodingProvider {
    suspend fun searchIndia(query: String): GeocodingResult
    suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult
}

internal data class NominatimAddressDto(
    val road: String? = null,
    val suburb: String? = null,
    val neighbourhood: String? = null,
    val city: String? = null,
    val town: String? = null,
    val village: String? = null,
    val county: String? = null,
    @Json(name = "state_district") val stateDistrict: String? = null,
    val state: String? = null
)

internal data class NominatimPlaceDto(
    @Json(name = "place_id") val placeId: Long? = null,
    val lat: String? = null,
    val lon: String? = null,
    val name: String? = null,
    @Json(name = "display_name") val displayName: String? = null,
    val address: NominatimAddressDto? = null,
    val error: String? = null
)

@Deprecated("Use BackendGeocodingProvider; public Nominatim requires application-wide throttling and does not permit autocomplete.")
class NominatimOsmGeocodingProvider(
    private val client: OkHttpClient = defaultOkHttpClient()
) : GeocodingProvider {

    override suspend fun searchIndia(query: String): GeocodingResult = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.length < 2) {
            return@withContext GeocodingResult.Success(emptyList())
        }

        val url = "https://nominatim.openstreetmap.org/search".toHttpUrl().newBuilder()
            .addQueryParameter("q", trimmed)
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("countrycodes", "in")
            .addQueryParameter("addressdetails", "1")
            .addQueryParameter("limit", "8")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-IN,en")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext GeocodingResult.Unavailable(
                        "Live geocoding unavailable (HTTP ${response.code})."
                    )
                }
                val body = response.body?.string().orEmpty()
                GeocodingResult.Success(
                    places = parseNominatimSearchJson(body),
                    note = "OpenStreetMap Nominatim"
                )
            }
        }.getOrElse {
            GeocodingResult.Unavailable(
                "Live geocoding unavailable offline or network timed out."
            )
        }
    }

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult = withContext(Dispatchers.IO) {
        val url = "https://nominatim.openstreetmap.org/reverse".toHttpUrl().newBuilder()
            .addQueryParameter("lat", String.format(Locale.ENGLISH, "%.6f", point.latitude))
            .addQueryParameter("lon", String.format(Locale.ENGLISH, "%.6f", point.longitude))
            .addQueryParameter("format", "jsonv2")
            .addQueryParameter("addressdetails", "1")
            .build()

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept-Language", "en-IN,en")
            .get()
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext ReverseGeocodeResult.Unavailable(
                        "Place name lookup unavailable (HTTP ${response.code})."
                    )
                }
                val body = response.body?.string().orEmpty()
                parseNominatimReverseJson(body)
            }
        }.getOrElse {
            ReverseGeocodeResult.Unavailable("Place name lookup unavailable offline.")
        }
    }

    companion object {
        const val USER_AGENT = "ContextRouteAI-Android/1.0 (+https://github.com/Tharunkumarpallapu21/New-context-Ai-App)"

        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
        private val listType = Types.newParameterizedType(List::class.java, NominatimPlaceDto::class.java)
        private val listAdapter = moshi.adapter<List<NominatimPlaceDto>>(listType)
        private val singleAdapter = moshi.adapter(NominatimPlaceDto::class.java)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        fun parseNominatimSearchJson(rawJson: String): List<GeocodedPlace> {
            if (rawJson.isBlank()) return emptyList()
            val dtos = runCatching { listAdapter.fromJson(rawJson) }.getOrNull().orEmpty()
            val results = mutableListOf<GeocodedPlace>()

            dtos.forEachIndexed { i, dto ->
                val lat = dto.lat?.toDoubleOrNull() ?: return@forEachIndexed
                val lon = dto.lon?.toDoubleOrNull() ?: return@forEachIndexed
                val displayName = dto.displayName.orEmpty().trim()
                val shortName = dto.name.orEmpty().trim()
                val address = dto.address

                val title = shortName.ifEmpty {
                    displayName.substringBefore(",").trim().ifEmpty { "Selected Place" }
                }
                val subtitleParts = buildList {
                    address?.city?.takeIf { it.isNotBlank() && !it.equals(title, true) }?.let(::add)
                        ?: address?.town?.takeIf { it.isNotBlank() && !it.equals(title, true) }?.let(::add)
                        ?: address?.county?.takeIf { it.isNotBlank() && !it.equals(title, true) }?.let(::add)
                    address?.state?.takeIf { it.isNotBlank() }?.let(::add)
                }
                val subtitle = if (subtitleParts.isNotEmpty()) {
                    subtitleParts.joinToString(", ")
                } else {
                    displayName.substringAfter(",", "").trim().ifEmpty { "India" }
                }

                results.add(
                    GeocodedPlace(
                        id = "osm_${dto.placeId ?: i.toLong()}",
                        title = title,
                        subtitle = subtitle,
                        coordinates = GeoPoint(lat, lon),
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }
            return results
        }

        fun parseNominatimReverseJson(rawJson: String): ReverseGeocodeResult {
            if (rawJson.isBlank()) {
                return ReverseGeocodeResult.Unavailable("Empty geocoding response.")
            }
            val dto = runCatching { singleAdapter.fromJson(rawJson) }.getOrNull()
                ?: return ReverseGeocodeResult.Unavailable("Malformed geocoding response.")
            if (!dto.error.isNullOrBlank()) {
                return ReverseGeocodeResult.Unavailable(dto.error)
            }

            val address = dto.address
            val primary = dto.name.orEmpty().trim().ifEmpty {
                listOfNotNull(
                    address?.road?.takeIf { it.isNotBlank() },
                    address?.suburb?.takeIf { it.isNotBlank() },
                    address?.neighbourhood?.takeIf { it.isNotBlank() },
                    address?.city?.takeIf { it.isNotBlank() },
                    address?.town?.takeIf { it.isNotBlank() },
                    address?.village?.takeIf { it.isNotBlank() }
                ).firstOrNull().orEmpty()
            }

            val cityState = listOfNotNull(
                address?.city?.takeIf { it.isNotBlank() && !it.equals(primary, true) }
                    ?: address?.town?.takeIf { it.isNotBlank() && !it.equals(primary, true) }
                    ?: address?.stateDistrict?.takeIf { it.isNotBlank() && !it.equals(primary, true) },
                address?.state?.takeIf { it.isNotBlank() }
            ).joinToString(", ")

            val displayName = when {
                primary.isNotBlank() && cityState.isNotBlank() -> "$primary, $cityState"
                primary.isNotBlank() -> primary
                else -> dto.displayName.orEmpty().split(",").take(2).joinToString(", ").trim()
            }

            return if (displayName.isNotBlank()) {
                ReverseGeocodeResult.Success(
                    displayName = displayName,
                    subtitle = cityState.ifBlank { "OpenStreetMap location" }
                )
            } else {
                ReverseGeocodeResult.Unavailable("No readable place name at these coordinates.")
            }
        }
    }
}

class LocalIndiaDirectorySearch(
    private val exploreRepository: ExploreRepository = LocalExploreRepository(),
    private val nearbyRepository: NearbyRepository = LocalNearbyRepository()
) {
    fun searchLocalPlaces(query: String): List<GeocodedPlace> {
        val trimmed = query.trim()
        val cities = nearbyRepository.getManualCities().map { city ->
            GeocodedPlace(
                id = city.id,
                title = city.cityName,
                subtitle = "${city.state} • Local Indian city directory",
                coordinates = GeoPoint(city.latitude, city.longitude),
                provenance = DataSourceProvenance.LOCAL_DEMO
            )
        }
        val destinations = exploreRepository.getAllDestinations().map { dest ->
            GeocodedPlace(
                id = dest.destinationId,
                title = dest.destinationName,
                subtitle = "${dest.cityAndState} • ${dest.category.title}",
                coordinates = GeoPoint(dest.latitude, dest.longitude),
                provenance = DataSourceProvenance.LOCAL_DEMO,
                linkedDestinationId = dest.destinationId
            )
        }
        val nearbyPlaces = nearbyRepository.getAllNearbyPlaces().map { place ->
            GeocodedPlace(
                id = place.placeId,
                title = place.name,
                subtitle = "${place.city}, ${place.state} • ${place.category.label}",
                coordinates = GeoPoint(place.latitude, place.longitude),
                provenance = DataSourceProvenance.LOCAL_DEMO,
                linkedDestinationId = place.linkedDestinationId
            )
        }

        val combined = (cities + destinations + nearbyPlaces)
        if (trimmed.isEmpty()) {
            return cities.take(8)
        }

        return combined.filter { place ->
            place.title.contains(trimmed, ignoreCase = true) ||
                place.subtitle.contains(trimmed, ignoreCase = true)
        }.distinctBy { "${it.title.lowercase()}_${it.coordinates.latitude}" }
            .take(12)
    }

    fun getNearbyPois(center: GeoPoint, maxRadiusKm: Double = 30.0): List<GeocodedPlace> {
        val allLocal = searchLocalPlaces("") + exploreRepository.getAllDestinations().map { dest ->
            GeocodedPlace(
                id = dest.destinationId,
                title = dest.destinationName,
                subtitle = "${dest.category.title} • ${dest.cityAndState}",
                coordinates = GeoPoint(dest.latitude, dest.longitude),
                provenance = DataSourceProvenance.LOCAL_DEMO,
                linkedDestinationId = dest.destinationId
            )
        } + nearbyRepository.getAllNearbyPlaces().map { place ->
            GeocodedPlace(
                id = place.placeId,
                title = place.name,
                subtitle = "${place.category.label} • ${place.city}, ${place.state}",
                coordinates = GeoPoint(place.latitude, place.longitude),
                provenance = DataSourceProvenance.LOCAL_DEMO,
                linkedDestinationId = place.linkedDestinationId
            )
        }
        return allLocal.distinctBy { it.id }
            .map { place ->
                val dist = com.example.data.local.LocationHelper.distanceInKm(
                    center.latitude, center.longitude,
                    place.coordinates.latitude, place.coordinates.longitude
                )
                place to dist
            }
            .filter { it.second <= maxRadiusKm }
            .sortedBy { it.second }
            .take(5)
            .map { (place, dist) ->
                val formattedDist = String.format(Locale.ENGLISH, "%.1f km away", dist)
                place.copy(subtitle = "$formattedDist • ${place.subtitle}")
            }
    }
}


class LocalDirectoryGeocodingProvider(
    private val directory: LocalIndiaDirectorySearch = LocalIndiaDirectorySearch()
) : GeocodingProvider {
    override suspend fun searchIndia(query: String): GeocodingResult =
        GeocodingResult.Success(
            places = directory.searchLocalPlaces(query),
            note = "Local Indian directory fallback; entries may be demo data and are not live provider results."
        )

    override suspend fun reverseGeocode(point: GeoPoint): ReverseGeocodeResult =
        ReverseGeocodeResult.Unavailable("Live reverse geocoding is unavailable; local directory fallback has no address lookup.")
}
