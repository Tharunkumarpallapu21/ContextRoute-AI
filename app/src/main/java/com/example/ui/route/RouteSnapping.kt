package com.example.ui.route

import com.example.data.model.GeoPoint
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class SnappedRoutePoint(
    val point: GeoPoint,
    val bearingDegrees: Double,
    val distanceMeters: Double
)

internal fun snapToRoute(
    location: GeoPoint,
    route: List<GeoPoint>,
    thresholdMeters: Double = 35.0
): SnappedRoutePoint? {
    if (route.size < 2) return null

    val earthRadiusMeters = 6_371_000.0
    val latitudeScale = Math.toRadians(location.latitude)
    val longitudeScale = cos(latitudeScale)
    var closest: SnappedRoutePoint? = null

    for (index in 0 until route.lastIndex) {
        val start = route[index]
        val end = route[index + 1]
        val startX = Math.toRadians(start.longitude - location.longitude) * earthRadiusMeters * longitudeScale
        val startY = Math.toRadians(start.latitude - location.latitude) * earthRadiusMeters
        val endX = Math.toRadians(end.longitude - location.longitude) * earthRadiusMeters * longitudeScale
        val endY = Math.toRadians(end.latitude - location.latitude) * earthRadiusMeters
        val deltaX = endX - startX
        val deltaY = endY - startY
        val segmentLengthSquared = deltaX * deltaX + deltaY * deltaY
        if (segmentLengthSquared == 0.0) continue

        val fraction = (-(startX * deltaX + startY * deltaY) / segmentLengthSquared)
            .coerceIn(0.0, 1.0)
        val projectedX = startX + fraction * deltaX
        val projectedY = startY + fraction * deltaY
        val distance = hypot(projectedX, projectedY)
        if (distance > thresholdMeters || (closest != null && distance >= closest.distanceMeters)) continue

        val point = GeoPoint(
            latitude = location.latitude + Math.toDegrees(projectedY / earthRadiusMeters),
            longitude = location.longitude + Math.toDegrees(projectedX / (earthRadiusMeters * longitudeScale))
        )
        val bearing = bearingBetween(start, end)
        closest = SnappedRoutePoint(point, bearing, distance)
    }

    return closest
}

private fun bearingBetween(start: GeoPoint, end: GeoPoint): Double {
    val startLatitude = Math.toRadians(start.latitude)
    val endLatitude = Math.toRadians(end.latitude)
    val longitudeDelta = Math.toRadians(end.longitude - start.longitude)
    val y = sin(longitudeDelta) * cos(endLatitude)
    val x = cos(startLatitude) * sin(endLatitude) -
        sin(startLatitude) * cos(endLatitude) * cos(longitudeDelta)
    return normalizedBearing(Math.toDegrees(atan2(y, x)))
}

internal fun normalizedBearing(degrees: Double): Double = ((degrees % 360.0) + 360.0) % 360.0

