package com.example.data.provider

import com.example.data.local.LocationHelper
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.GeocodingResult
import com.example.data.model.NearbyFacilityCategory
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.Locale
import java.util.concurrent.TimeUnit

internal data class OverpassCenterDto(
    val lat: Double? = null,
    val lon: Double? = null
)

internal data class OverpassElementDto(
    val type: String? = null,
    val id: Long? = null,
    val lat: Double? = null,
    val lon: Double? = null,
    val center: OverpassCenterDto? = null,
    val tags: Map<String, String>? = null
)

internal data class OverpassResponseDto(
    val elements: List<OverpassElementDto>? = null
)

class OverpassNearbyProvider(
    private val client: OkHttpClient = defaultOkHttpClient()
) {

    suspend fun fetchNearbyPois(
        center: GeoPoint,
        category: NearbyFacilityCategory,
        radiusMeters: Int = 5000,
        maxResults: Int = 20
    ): GeocodingResult = withContext(Dispatchers.IO) {
        if (center.latitude == 0.0 && center.longitude == 0.0) {
            return@withContext GeocodingResult.Success(emptyList())
        }

        val osmFilter = buildOsmFilter(category)
        val latStr = String.format(Locale.ENGLISH, "%.6f", center.latitude)
        val lonStr = String.format(Locale.ENGLISH, "%.6f", center.longitude)

        val qlQuery = """
            [out:json][timeout:10];
            (
              node[$osmFilter](around:$radiusMeters,$latStr,$lonStr);
              way[$osmFilter](around:$radiusMeters,$latStr,$lonStr);
            );
            out center $maxResults;
        """.trimIndent()

        val endpoints = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.private.coffee/api/interpreter"
        )

        for (endpoint in endpoints) {
            val formBody = FormBody.Builder()
                .add("data", qlQuery)
                .build()

            val request = Request.Builder()
                .url(endpoint)
                .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
                .header("Accept", "application/json")
                .post(formBody)
                .build()

            val res = runCatching {
                client.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val body = response.body?.string().orEmpty()
                        val places = parseOverpassJson(body, center, category)
                        GeocodingResult.Success(
                            places = places,
                            note = "Overpass OpenStreetMap"
                        )
                    } else null
                }
            }.getOrNull()

            if (res != null) {
                return@withContext res
            }
        }

        GeocodingResult.Unavailable("Overpass nearby service offline or server busy.")
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        private val responseAdapter = moshi.adapter(OverpassResponseDto::class.java)

        fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        fun buildOsmFilter(category: NearbyFacilityCategory): String {
            return when (category) {
                NearbyFacilityCategory.HOSPITALS -> "\"amenity\"=\"hospital\""
                NearbyFacilityCategory.RESTAURANTS_FOOD -> "\"amenity\"~\"restaurant|cafe|fast_food\""
                NearbyFacilityCategory.HOTELS -> "\"tourism\"~\"hotel|guest_house|lodging\""
                NearbyFacilityCategory.FUEL_STATIONS -> "\"amenity\"=\"fuel\""
                NearbyFacilityCategory.PARKING -> "\"amenity\"=\"parking\""
                NearbyFacilityCategory.ATMS -> "\"amenity\"~\"atm|bank\""
                NearbyFacilityCategory.PHARMACIES -> "\"amenity\"=\"pharmacy\""
                NearbyFacilityCategory.TEMPLES -> "\"amenity\"=\"place_of_worship\""
                NearbyFacilityCategory.TOURIST_ATTRACTIONS -> "\"tourism\"=\"attraction\""
                NearbyFacilityCategory.RAILWAY_STATIONS -> "\"railway\"=\"station\""
                NearbyFacilityCategory.BUS_STATIONS -> "\"amenity\"~\"bus_station|bus_stop\""
                else -> "\"amenity\""
            }
        }

        fun parseOverpassJson(
            rawJson: String,
            referenceCenter: GeoPoint,
            category: NearbyFacilityCategory
        ): List<GeocodedPlace> {
            if (rawJson.isBlank()) return emptyList()
            val dto = runCatching { responseAdapter.fromJson(rawJson) }.getOrNull()
                ?: return emptyList()

            val elements = dto.elements.orEmpty()
            val results = mutableListOf<GeocodedPlace>()

            elements.forEachIndexed { i, elem ->
                val lat = elem.lat ?: elem.center?.lat ?: return@forEachIndexed
                val lon = elem.lon ?: elem.center?.lon ?: return@forEachIndexed
                if (lat < -90.0 || lat > 90.0 || lon < -180.0 || lon > 180.0 || (lat == 0.0 && lon == 0.0)) {
                    return@forEachIndexed
                }

                val tags = elem.tags.orEmpty()
                val name = tags["name"] ?: tags["name:en"] ?: tags["brand"] ?: category.label
                val addrStreet = tags["addr:street"] ?: tags["addr:full"] ?: ""
                val addrCity = tags["addr:city"] ?: tags["addr:suburb"] ?: ""
                val addrState = tags["addr:state"] ?: ""

                val subtitleParts = buildList {
                    if (addrStreet.isNotBlank()) add(addrStreet)
                    if (addrCity.isNotBlank()) add(addrCity)
                    if (addrState.isNotBlank()) add(addrState)
                }

                val distKm = LocationHelper.distanceInKm(
                    referenceCenter.latitude, referenceCenter.longitude,
                    lat, lon
                )

                val distLabel = String.format(Locale.ENGLISH, "%.1f km away", distKm)
                val subtitle = if (subtitleParts.isNotEmpty()) {
                    "$distLabel • ${subtitleParts.joinToString(", ")}"
                } else {
                    "$distLabel • ${category.label}"
                }

                val type = elem.type ?: "node"
                val elemId = elem.id ?: i.toLong()
                val stableId = "overpass_${type.lowercase()}_$elemId"

                results.add(
                    GeocodedPlace(
                        id = stableId,
                        title = name,
                        subtitle = subtitle,
                        coordinates = GeoPoint(lat, lon),
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }

            return results.distinctBy { it.id }
                .sortedBy {
                    LocationHelper.distanceInKm(
                        referenceCenter.latitude, referenceCenter.longitude,
                        it.coordinates.latitude, it.coordinates.longitude
                    )
                }
        }
    }
}
