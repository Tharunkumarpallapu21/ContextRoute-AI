package com.example.data.cache

import android.util.Log
import com.example.data.model.GeoPoint

object PolylineDecoder {

    fun decode(encoded: String?, precision: Int = 6): List<GeoPoint> {
        if (encoded.isNullOrBlank()) return emptyList()
        if (precision != 5 && precision != 6) {
            runCatching { Log.w("PolylineDecoder", "Unsupported polyline precision $precision. Expected 5 or 6.") }
            return emptyList()
        }

        val factor = if (precision == 6) 1e6 else 1e5
        val poly = mutableListOf<GeoPoint>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        try {
            while (index < len) {
                var b: Int
                var shift = 0
                var result = 0
                do {
                    if (index >= len) return emptyList()
                    b = encoded[index++].code - 63
                    if (b < 0) return emptyList()
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlat = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lat += dlat

                shift = 0
                result = 0
                do {
                    if (index >= len) return emptyList()
                    b = encoded[index++].code - 63
                    if (b < 0) return emptyList()
                    result = result or ((b and 0x1f) shl shift)
                    shift += 5
                } while (b >= 0x20)
                val dlng = if ((result and 1) != 0) (result shr 1).inv() else (result shr 1)
                lng += dlng

                val pLat = lat / factor
                val pLng = lng / factor
                poly.add(GeoPoint(pLat, pLng))
            }
        } catch (e: Exception) {
            runCatching { Log.w("PolylineDecoder", "Error decoding polyline: ${e.message}") }
            return emptyList()
        }

        return poly
    }
}
