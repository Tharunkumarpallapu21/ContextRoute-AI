package com.example.data.model

import com.squareup.moshi.Json

data class ValhallaLocationDto(
    val lat: Double,
    val lon: Double,
    val type: String = "break"
)

data class ValhallaAutoCostingDto(
    @Json(name = "use_highways") val useHighways: Double? = 0.50,
    @Json(name = "use_tolls") val useTolls: Double? = 0.50
)

data class ValhallaCostingOptionsDto(
    val auto: ValhallaAutoCostingDto? = null,
    val bus: ValhallaAutoCostingDto? = null,
    val taxi: ValhallaAutoCostingDto? = null,
    val truck: ValhallaAutoCostingDto? = null,
    @Json(name = "motor_scooter") val motorScooter: ValhallaAutoCostingDto? = null
)

data class ValhallaRouteRequestDto(
    val locations: List<ValhallaLocationDto>,
    val costing: String = "auto",
    @Json(name = "costing_options") val costingOptions: ValhallaCostingOptionsDto? = null,
    @Json(name = "directions_type") val directionsType: String = "instructions",
    val units: String = "km",
    val alternates: Int = 2
)

data class ValhallaSummaryDto(
    val length: Double = 0.0,
    val time: Double = 0.0
)

data class ValhallaManeuverDto(
    val type: Int = 0,
    val instruction: String = "",
    @Json(name = "verbal_pre_transition_instruction") val verbalPreTransitionInstruction: String? = null,
    @Json(name = "street_names") val streetNames: List<String>? = null,
    val length: Double = 0.0,
    val time: Double = 0.0
)

data class ValhallaLegDto(
    val summary: ValhallaSummaryDto? = null,
    val shape: String? = null,
    val maneuvers: List<ValhallaManeuverDto>? = null
)

data class ValhallaTripDto(
    val summary: ValhallaSummaryDto? = null,
    val legs: List<ValhallaLegDto>? = null,
    val status: Int? = null,
    @Json(name = "status_message") val statusMessage: String? = null
)

data class ValhallaAlternateDto(
    val trip: ValhallaTripDto? = null
)

data class ValhallaResponseDto(
    val trip: ValhallaTripDto? = null,
    val alternates: List<ValhallaAlternateDto>? = null,
    val status: Int? = null,
    @Json(name = "status_message") val statusMessage: String? = null
)
