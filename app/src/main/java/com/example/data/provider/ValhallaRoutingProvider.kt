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
    private val client: OkHttpClient = BackendRoutingProvider.defaultOkHttpClient(),
    private val valhallaUrlOverride: String? = null
) : RoutingProvider {

    override suspend fun findRoutes(
        start: GeoPoint,
        destination: GeoPoint,
        preferences: TravelPreferencesState,
        localHazards: List<HazardReport>
    ): RoutingResult = withContext(Dispatchers.IO) {
        val configuredUrl = valhallaUrlOverride?.trim()?.takeIf { it.isNotBlank() }
            ?: return@withContext RoutingResult.Unavailable(
                title = "Valhalla provider not configured",
                reason = "Valhalla is an optional provider and requires an explicitly approved endpoint. The public FOSSGIS demo follows fair-use limits and asks app publishers to contact maintainers and identify the client."
            )
        val baseUrl = configuredUrl.trimEnd('/')
        val endpointUrl = if (baseUrl.endsWith("/route")) baseUrl else "$baseUrl/route"

        val vehicle = preferences.selectedVehicle ?: com.example.data.model.VehicleType.CAR
        val costing = resolveCostingProfile(vehicle)
        val useHighways = if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS)) 0.0 else 0.5
        val useTolls = if (preferences.routePreferences.contains(RoutePreferenceOption.AVOID_TOLLS)) 0.0 else 0.5
        val vehicleCosting = ValhallaAutoCostingDto(useHighways = useHighways, useTolls = useTolls)
        val costingOptions = when (costing) {
            "auto" -> ValhallaCostingOptionsDto(auto = vehicleCosting)
            "bus" -> ValhallaCostingOptionsDto(bus = vehicleCosting)
            "taxi" -> ValhallaCostingOptionsDto(taxi = vehicleCosting)
            "truck" -> ValhallaCostingOptionsDto(truck = vehicleCosting)
            "motor_scooter" -> ValhallaCostingOptionsDto(motorScooter = vehicleCosting)
            else -> null
        }

        val requestDto = ValhallaRouteRequestDto(
            locations = listOf(
                ValhallaLocationDto(lat = start.latitude, lon = start.longitude),
                ValhallaLocationDto(lat = destination.latitude, lon = destination.longitude)
            ),
            costing = costing,
            costingOptions = costingOptions,
            directionsType = "instructions",
            units = "km",
            alternates = 2
        )

        val jsonAdapter = moshi.adapter(ValhallaRouteRequestDto::class.java)
        val jsonPayload = jsonAdapter.toJson(requestDto)

        val request = Request.Builder()
            .url(endpointUrl)
            .header("User-Agent", NominatimOsmGeocodingProvider.USER_AGENT)
            .header("X-Client-Id", "ContextRouteAI-Android")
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

                parseValhallaTripResponse(responseDto, preferences, localHazards, profileUsed = costing)
            }
        }.getOrElse { err ->
            RoutingResult.Unavailable(
                title = "Valhalla unreachable",
                reason = "Could not connect to Valhalla routing engine (${err.javaClass.simpleName}: ${err.message ?: "network error"})."
            )
        }
    }

    companion object {
        internal fun resolveCostingProfile(vehicle: com.example.data.model.VehicleType?): String =
            when (vehicle ?: com.example.data.model.VehicleType.CAR) {
                com.example.data.model.VehicleType.TWO_WHEELER -> "motor_scooter"
                com.example.data.model.VehicleType.TAXI -> "taxi"
                com.example.data.model.VehicleType.BUS -> "bus"
                com.example.data.model.VehicleType.HEAVY_VEHICLE -> "truck"
                com.example.data.model.VehicleType.WALKING -> "pedestrian"
                else -> "auto"
            }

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
            localHazards: List<HazardReport>,
            profileUsed: String = "auto"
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
            val vehicle = preferences.selectedVehicle ?: com.example.data.model.VehicleType.CAR
            val providerAppliedPreferences = if (
                profileUsed in setOf("auto", "bus", "taxi", "truck", "motor_scooter")
            ) {
                setOf(RoutePreferenceOption.AVOID_HIGHWAYS, RoutePreferenceOption.AVOID_TOLLS)
                    .intersect(preferences.routePreferences)
            } else {
                emptySet()
            }
            val pedestrianCostingApplied = profileUsed == "pedestrian" && (
                RoutePreferenceOption.ACCESSIBILITY_SUPPORT in preferences.routePreferences ||
                    preferences.assistanceRequirements.any {
                        it in setOf(
                            com.example.data.model.AssistanceRequirement.ACCESSIBILITY,
                            com.example.data.model.AssistanceRequirement.MOBILITY_SUPPORT,
                            com.example.data.model.AssistanceRequirement.SENIOR_SUPPORT,
                            com.example.data.model.AssistanceRequirement.PREGNANCY_SUPPORT
                        )
                    } ||
                    com.example.data.model.TravellingWithOption.SENIORS in preferences.travellingWith ||
                    preferences.selectedPurpose == com.example.data.model.TravelPurpose.NIGHT_TRAVEL
                )

            trips.take(3).forEachIndexed { i, trip ->
                val summary = trip.summary
                val distKm = summary?.length ?: Double.NaN
                val durationSeconds = summary?.time ?: Double.NaN
                if (!distKm.isFinite() || distKm < 0.0 || !durationSeconds.isFinite() || durationSeconds < 0.0) return@forEachIndexed
                val durMins = (durationSeconds / 60.0).roundToInt().coerceAtLeast(1)

                val leg = trip.legs?.firstOrNull()
                val polylineShape = leg?.shape.orEmpty()
                val geometry = if (polylineShape.isNotBlank()) {
                    IndiaFormatters.decodePolyline6(polylineShape)
                } else {
                    emptyList()
                }

                if (geometry.size < 2) return@forEachIndexed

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
                    add(if (parsedRoutes.isEmpty()) "Valhalla provider primary route" else "Valhalla provider alternative ${parsedRoutes.size + 1}")
                    if (RoutePreferenceOption.AVOID_HIGHWAYS in providerAppliedPreferences) add("Highway avoidance preference sent to Valhalla costing")
                    if (RoutePreferenceOption.AVOID_TOLLS in providerAppliedPreferences) add("Toll avoidance preference sent to Valhalla costing")
                    if (pedestrianCostingApplied) add("Pedestrian mobility/accessibility context influenced Valhalla costing")
                    if (nearbyHazards.isNotEmpty()) {
                        add("${nearbyHazards.size} hazard(s) along path")
                    }
                }

                val suitability = listOf(
                    "Provider estimate: $durMins mins over ${String.format(Locale.ENGLISH, "%.1f", distKm)} km",
                    "Valhalla costing profile: $profileUsed",
                    "${nearbyHazards.size} community report(s) near route; reports are unverified"
                )

                val caveats = buildList {
                    add("Valhalla estimates are based on OpenStreetMap tags and provider costing; they are not verified road-condition or safety data.")
                    add("Live traffic, road lighting and accessibility audits are not supplied by this route response.")
                    if (vehicle == com.example.data.model.VehicleType.AUTO) add("Valhalla has no dedicated three-wheeler profile; generic auto costing is used.")
                    if (vehicle == com.example.data.model.VehicleType.HEAVY_VEHICLE) add("Truck costing uses provider default dimensions; actual vehicle height, width and weight are not collected.")
                    if (vehicle == com.example.data.model.VehicleType.TWO_WHEELER) add("Motor-scooter costing is used; motorcycle-specific restrictions may differ.")
                    if (RoutePreferenceOption.AVOID_HEAVY_TRAFFIC in preferences.routePreferences) add("No live traffic feed is configured; traffic avoidance did not affect route costing.")
                    if (RoutePreferenceOption.BETTER_ROAD_QUALITY in preferences.routePreferences) add("Verified road-surface quality is unavailable; no road-quality preference was applied.")
                    if (RoutePreferenceOption.AVOID_HIGHWAYS in preferences.routePreferences && RoutePreferenceOption.AVOID_HIGHWAYS !in providerAppliedPreferences) add("Highway avoidance is not supported by this Valhalla costing profile; it did not affect route selection.")
                    if (RoutePreferenceOption.AVOID_TOLLS in preferences.routePreferences && RoutePreferenceOption.AVOID_TOLLS !in providerAppliedPreferences) add("Toll avoidance is not supported by this Valhalla costing profile; it did not affect route selection.")
                    addAll(preferences.unsupportedSelections)
                }

                parsedRoutes.add(
                    RouteAlternative(
                        routeId = "valhalla_route_${parsedRoutes.size + 1}",
                        routeLabel = "Valhalla Route ${parsedRoutes.size + 1}",
                        geometry = geometry,
                        distanceKm = distKm,
                        durationMinutes = durMins,
                        characteristics = characteristics,
                        highwayNames = highwayNames.distinct(),
                        tollNote = if (RoutePreferenceOption.AVOID_TOLLS in preferences.routePreferences) {
                            "Valhalla was asked to prefer roads without mapped tolls; OSM toll tags may be incomplete and no toll amount is returned."
                        } else {
                            "Toll status and amount may be incomplete in OpenStreetMap data."
                        },
                        roadConditionNote = "Verified road quality is not supplied; this route is not safety-certified.",
                        suitabilityReasons = suitability,
                        preferenceCaveats = caveats,
                        nearbyHazards = nearbyHazards,
                        steps = steps,
                        provenance = DataSourceProvenance.ACTUAL_PROVIDER
                    )
                )
            }

            if (parsedRoutes.isEmpty()) {
                return RoutingResult.Unavailable(
                    title = "No usable Valhalla routes",
                    reason = "Valhalla returned no alternatives with valid geometry and route summaries."
                )
            }

            return RoutingResult.Success(
                routes = RouteRankingEngine.rank(
                    parsedRoutes,
                    preferences,
                    providerAppliedPreferences = providerAppliedPreferences,
                    preserveProviderOrder = providerAppliedPreferences.isNotEmpty() || pedestrianCostingApplied,
                    providerAppliedPurpose = profileUsed == "pedestrian" &&
                        preferences.selectedPurpose == com.example.data.model.TravelPurpose.NIGHT_TRAVEL,
                    providerAppliedTravelerContext = profileUsed == "pedestrian" &&
                        com.example.data.model.TravellingWithOption.SENIORS in preferences.travellingWith,
                    providerAppliedAssistanceContext = profileUsed == "pedestrian" &&
                        preferences.assistanceRequirements.any {
                            it in setOf(
                                com.example.data.model.AssistanceRequirement.ACCESSIBILITY,
                                com.example.data.model.AssistanceRequirement.MOBILITY_SUPPORT,
                                com.example.data.model.AssistanceRequirement.SENIOR_SUPPORT,
                                com.example.data.model.AssistanceRequirement.PREGNANCY_SUPPORT
                            )
                        }
                ),
                providerName = "Valhalla Routing Engine",
                profileUsed = profileUsed
            )
        }
    }
}
