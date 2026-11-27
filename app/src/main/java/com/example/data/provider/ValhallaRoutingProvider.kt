package com.example.data.provider

import com.example.data.local.IndiaFormatters
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.data.model.ValhallaAutoCostingDto
import com.example.data.model.ValhallaCostingOptionsDto
import com.example.data.model.ValhallaLocationDto
import com.example.data.model.ValhallaResponseDto
import com.example.data.model.ValhallaRouteRequestDto
import com.example.data.model.ValhallaTripDto
import com.example.data.remote.BackendUrlValidator
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.Locale
import kotlin.math.roundToInt

class ValhallaRoutingProvider(
    private val client: OkHttpClient = OsrmRoutingProvider.defaultOkHttpClient(),
    private val valhallaUrlOverride: String? = null
) : RoutingProvider {

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = withContext(Dispatchers.IO) {
        if (preferences.selectedVehicle == com.example.data.model.VehicleType.WALKING) {
            return@withContext RoutingResult.Unavailable(
                title = "Walking routes unavailable",
                reason = "The configured Valhalla request currently uses automobile costing; a walking profile is not configured."
            )
        }
        val baseUrlResult = BackendUrlValidator.validateBaseUrl()
        if (baseUrlResult.isFailure && valhallaUrlOverride == null) {
            val err = baseUrlResult.exceptionOrNull()
            return@withContext RoutingResult.Unavailable(
                title = "Valhalla configuration error",
                reason = err?.message ?: "Valhalla URL is not configured."
            )
        }

        val baseUrl = (valhallaUrlOverride ?: baseUrlResult.getOrNull() ?: "").trimEnd('/')
        val endpointUrl = if (baseUrl.endsWith("/route")) baseUrl else "$baseUrl/route"

        val avoidBadSurfaces = if (preferences.routePreferences.contains(RoutePreferenceOption.BETTER_ROAD_QUALITY)) {
            0.95
        } else {
            0.85
        }

        val useHighways = if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS)) {
            0.10
        } else {
            0.50
        }

        val requestDto = ValhallaRouteRequestDto(
            locations = listOf(
                ValhallaLocationDto(lat = start.latitude, lon = start.longitude),
                ValhallaLocationDto(lat = destination.latitude, lon = destination.longitude)
            ),
            costing = "auto",
            costingOptions = ValhallaCostingOptionsDto(
                auto = ValhallaAutoCostingDto(
                    useHighways = useHighways,
                    avoidBadSurfaces = avoidBadSurfaces
                )
            ),
            directionsType = "instructions",
            units = "km",
            alternates = 2
        )

        val jsonAdapter = moshi.adapter(ValhallaRouteRequestDto::class.java)
        val jsonPayload = jsonAdapter.toJson(requestDto)

        val request = Request.Builder()
            .url(endpointUrl)
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .header("Content-Type", "application/json")
            .post(jsonPayload.toRequestBody("application/json".toMediaType()))
            .build()

        runCatching {
            client.newCall(request).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    val detail = parseValhallaErrorMessage(body)
                    return@withContext RoutingResult.Unavailable(
                        title = "Valhalla routing unavailable",
                        reason = detail.ifBlank { "Valhalla routing engine returned HTTP ${response.code}." }
                    )
                }

                val responseAdapter = moshi.adapter(ValhallaResponseDto::class.java)
                val responseDto = responseAdapter.fromJson(body)
                    ?: return@withContext RoutingResult.Unavailable(
                        title = "Invalid Valhalla response",
                        reason = "Could not parse Valhalla JSON payload."
                    )

                parseValhallaTripResponse(responseDto, preferences, localHazards)
            }
        }.getOrElse { err ->
            RoutingResult.Unavailable(
                title = "Valhalla unreachable",
                reason = "Could not connect to Valhalla routing engine (${err.javaClass.simpleName}: ${err.message ?: "network error"})."
            )
        }
    }

    companion object {
        private val moshi: Moshi = Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()

        fun parseValhallaErrorMessage(json: String): String {
            if (json.isBlank()) return ""
            return runCatching {
                val statusMatch = Regex("\"status_message\"\\s*:\\s*\"([^\"]+)\"").find(json)
                if (statusMatch != null) return@runCatching statusMatch.groupValues[1]
                val msgMatch = Regex("\"error\"\\s*:\\s*\"([^\"]+)\"").find(json)
                if (msgMatch != null) return@runCatching msgMatch.groupValues[1]
                ""
            }.getOrDefault("")
        }

        fun parseValhallaTripResponse(
            responseDto: ValhallaResponseDto,
            preferences: TravelPreferencesState,
            localHazards: List<HazardReport>
        ): RoutingResult {
            val mainTrip = responseDto.trip
            val alternates = responseDto.alternates.orEmpty().mapNotNull { it.trip }
            val trips = listOfNotNull(mainTrip) + alternates

            if (trips.isEmpty()) {
                return RoutingResult.Unavailable(
                    title = "No Valhalla routes found",
                    reason = "Valhalla returned zero drivable paths between these points."
                )
            }

            val parsedRoutes = mutableListOf<RouteAlternative>()

            trips.take(3).forEachIndexed { i, trip ->
                val summary = trip.summary
                val distKm = summary?.length ?: 0.0
                val durMins = ((summary?.time ?: 0.0) / 60.0).roundToInt().coerceAtLeast(1)

                val leg = trip.legs?.firstOrNull()
                val polylineShape = leg?.shape.orEmpty()
                val geometry = if (polylineShape.isNotBlank()) {
                    IndiaFormatters.decodePolyline6(polylineShape)
                } else {
                    emptyList()
                }

                val steps = mutableListOf<RouteStep>()
                val highwayNames = mutableListOf<String>()

                leg?.maneuvers.orEmpty().forEach { m ->
                    val streetName = m.streetNames?.firstOrNull().orEmpty().ifBlank { m.instruction }
                    if (streetName.contains("NH", true) || streetName.contains("SH", true) || streetName.contains("Highway", true)) {
                        highwayNames.add(streetName)
                    }

                    steps.add(
                        RouteStep(
                            instruction = m.verbalPreTransitionInstruction?.ifBlank { m.instruction } ?: m.instruction,
                            roadName = streetName,
                            distanceMeters = (m.length * 1000.0),
                            durationSeconds = m.time,
                            maneuverLocation = null
                        )
                    )
                }

                val nearbyHazards = localHazards.filter { report ->
                    val lat = report.latitude
                    val lon = report.longitude
                    lat != null && lon != null && IndiaFormatters.isPointNearPolyline(
                        latitude = lat,
                        longitude = lon,
                        polyline = geometry,
                        thresholdKm = 2.0
                    )
                }

                val characteristics = buildList {
                    add(if (i == 0) "Valhalla Valhalla Primary Comfort Route" else "Valhalla Alternative ${i + 1}")
                    add("Pavement quality optimized (avoid_bad_surfaces)")
                    if (nearbyHazards.isNotEmpty()) {
                        add("${nearbyHazards.size} hazard(s) along path")
                    }
                }

                val suitability = listOf(
                    "Estimated travel time: $durMins mins over ${String.format(Locale.ENGLISH, "%.1f", distKm)} km",
                    "Surface quality & comfort costing enabled (avoid_bad_surfaces = 0.85)",
                    "${nearbyHazards.size} community hazard(s) near route"
                )

                val caveats = listOf(
                    "Valhalla route costing is provider-estimated and is not verified road-quality data.",
                    "Live traffic, toll-free status, lighting and accessibility are not verified by this response."
                ) + preferences.unsupportedSelections

                parsedRoutes.add(
                    RouteAlternative(
                        routeId = "valhalla_route_${i + 1}",
                        routeLabel = "Valhalla Route ${i + 1}",
                        geometry = geometry,
                        distanceKm = distKm,
                        durationMinutes = durMins,
                        characteristics = characteristics,
                        highwayNames = highwayNames.distinct(),
                        tollNote = "Toll estimations managed via Valhalla highway attributes",
                        roadConditionNote = "Surface quality optimized using Valhalla bad surface avoidance",
                        suitabilityReasons = suitability,
                        preferenceCaveats = caveats,
                        nearbyHazards = nearbyHazards,
                        steps = steps,
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }

            return RoutingResult.Success(
                routes = RouteRankingEngine.rank(parsedRoutes, preferences),
                providerName = "Valhalla Comfort Routing Engine",
                profileUsed = "auto"
            )
        }
    }
}
