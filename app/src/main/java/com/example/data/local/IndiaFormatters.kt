package com.example.data.local

import com.example.data.model.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.min

object IndiaFormatters {

    fun formatIndiaDateTime(millis: Long, nowMillis: Long = System.currentTimeMillis()): String {
        val now = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val date = Calendar.getInstance().apply { timeInMillis = millis }
        fun sameDay(a: Calendar, b: Calendar) =
            a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
        val tomorrow = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
        val yesterday = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
        val clock = SimpleDateFormat("h:mm a", Locale.ENGLISH).format(Date(millis))
        return when {
            sameDay(date, now) -> "Today, $clock"
            sameDay(date, tomorrow) -> "Tomorrow, $clock"
            sameDay(date, yesterday) -> "Yesterday, $clock"
            else -> SimpleDateFormat("EEE, d MMM yyyy, h:mm a", Locale.ENGLISH).format(Date(millis))
        }
    }

    fun computePlusCode(lat: Double, lon: Double, locality: String? = null): String {
        val codeAlphabet = "23456789CFGHJMPQRVWX"
        val adjLat = (lat + 90.0).coerceIn(0.0, 179.99999)
        val adjLon = (lon + 180.0).coerceIn(0.0, 359.99999)

        val c1 = codeAlphabet[(adjLat / 8.0).toInt().coerceIn(0, 19)]
        val c2 = codeAlphabet[(adjLon / 18.0).toInt().coerceIn(0, 19)]
        val latRem1 = (adjLat % 8.0) * 20.0 / 8.0
        val lonRem1 = (adjLon % 18.0) * 20.0 / 18.0

        val c3 = codeAlphabet[latRem1.toInt().coerceIn(0, 19)]
        val c4 = codeAlphabet[lonRem1.toInt().coerceIn(0, 19)]
        val latRem2 = (latRem1 % 1.0) * 20.0
        val lonRem2 = (lonRem1 % 1.0) * 20.0

        val c5 = codeAlphabet[latRem2.toInt().coerceIn(0, 19)]
        val c6 = codeAlphabet[lonRem2.toInt().coerceIn(0, 19)]
        val latRem3 = (latRem2 % 1.0) * 20.0
        val lonRem3 = (lonRem2 % 1.0) * 20.0

        val c7 = codeAlphabet[latRem3.toInt().coerceIn(0, 19)]
        val c8 = codeAlphabet[lonRem3.toInt().coerceIn(0, 19)]

        val shortCode = "$c1$c2$c3$c4+$c5$c6$c7$c8".substring(2)
        val locSuffix = if (!locality.isNullOrBlank()) " $locality" else ""
        return "$shortCode$locSuffix".trim()
    }

    fun formatRelativeAge(
        createdMillis: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val diffMs = max(0L, nowMillis - createdMillis)
        val minutes = diffMs / 60_000L
        val hours = diffMs / 3_600_000L
        return when {
            minutes < 1L -> "Just now"
            minutes < 60L -> "$minutes min ago"
            hours < 24L -> "$hours hr ago"
            else -> formatIndiaDateTime(createdMillis, nowMillis)
        }
    }

    fun formatEtaMinutes(minutes: Int): String {
        if (minutes < 1) return "< 1 min"
        val hrs = minutes / 60
        val rem = minutes % 60
        return when {
            hrs == 0 -> "$minutes min"
            rem == 0 -> "$hrs hr"
            else -> "$hrs hr $rem min"
        }
    }

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 B"
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        return when {
            bytes < 1024L -> "$bytes B"
            kb < 1024.0 -> String.format(Locale.ENGLISH, "%.1f KB", kb)
            else -> String.format(Locale.ENGLISH, "%.2f MB", mb)
        }
    }

    fun isPointNearPolyline(
        latitude: Double,
        longitude: Double,
        polyline: List<GeoPoint>,
        thresholdKm: Double = 2.0
    ): Boolean {
        if (polyline.isEmpty()) return false
        if (polyline.size == 1) {
            return LocationHelper.distanceInKm(
                latitude,
                longitude,
                polyline.first().latitude,
                polyline.first().longitude
            ) <= thresholdKm
        }

        for (i in 0 until polyline.size - 1) {
            val a = polyline[i]
            val b = polyline[i + 1]
            val minLat = min(a.latitude, b.latitude) - 0.1
            val maxLat = max(a.latitude, b.latitude) + 0.1
            val minLon = min(a.longitude, b.longitude) - 0.1
            val maxLon = max(a.longitude, b.longitude) + 0.1
            if (latitude !in minLat..maxLat || longitude !in minLon..maxLon) continue

            val dist = pointToSegmentDistanceKm(latitude, longitude, a, b)
            if (dist <= thresholdKm) return true
        }
        return false
    }

    private fun pointToSegmentDistanceKm(
        pLat: Double,
        pLon: Double,
        a: GeoPoint,
        b: GeoPoint
    ): Double {
        val dABLat = b.latitude - a.latitude
        val dABLon = b.longitude - a.longitude
        val lenSq = dABLat * dABLat + dABLon * dABLon
        if (lenSq == 0.0) {
            return LocationHelper.distanceInKm(pLat, pLon, a.latitude, a.longitude)
        }
        val t = (((pLat - a.latitude) * dABLat + (pLon - a.longitude) * dABLon) / lenSq)
            .coerceIn(0.0, 1.0)
        val projLat = a.latitude + t * dABLat
        val projLon = a.longitude + t * dABLon
        return LocationHelper.distanceInKm(pLat, pLon, projLat, projLon)
    }

    fun decodePolyline6(encoded: String): List<GeoPoint> {
        val poly = mutableListOf<GeoPoint>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lat += dlat

            shift = 0
            result = 0
            do {
                if (index >= len) break
                b = encoded[index++].code - 63
                result = result or ((b and 0x1f) shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
            lng += dlng

            val pLat = lat / 1e6
            val pLng = lng / 1e6
            poly.add(GeoPoint(pLat, pLng))
        }
        return poly
    }
}
