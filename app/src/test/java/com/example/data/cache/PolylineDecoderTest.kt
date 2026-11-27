package com.example.data.cache

import com.example.data.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.roundToLong

class PolylineDecoderTest {

    private fun encodePolyline(points: List<GeoPoint>, precision: Int = 6): String {
        val result = StringBuilder()
        var lastLat = 0L
        var lastLng = 0L
        val factor = if (precision == 6) 1e6 else 1e5

        for (point in points) {
            val lat = (point.latitude * factor).roundToLong()
            val lng = (point.longitude * factor).roundToLong()

            val dLat = lat - lastLat
            val dLng = lng - lastLng

            encodeValue(dLat, result)
            encodeValue(dLng, result)

            lastLat = lat
            lastLng = lng
        }
        return result.toString()
    }

    private fun encodeValue(value: Long, result: StringBuilder) {
        var v = if (value < 0) (value shl 1).inv() else (value shl 1)
        while (v >= 0x20) {
            result.append(((0x20 or (v.toInt() and 0x1f)) + 63).toChar())
            v = v ushr 5
        }
        result.append((v.toInt() + 63).toChar())
    }

    @Test
    fun `decodes precision 6 polyline correctly`() {
        val points = listOf(
            GeoPoint(13.082700, 80.270700),
            GeoPoint(13.628800, 79.419200)
        )
        val encoded = encodePolyline(points, precision = 6)
        val decoded = PolylineDecoder.decode(encoded, precision = 6)

        assertEquals(2, decoded.size)
        assertEquals(13.0827, decoded[0].latitude, 0.0001)
        assertEquals(80.2707, decoded[0].longitude, 0.0001)
        assertEquals(13.6288, decoded[1].latitude, 0.0001)
        assertEquals(79.4192, decoded[1].longitude, 0.0001)
    }

    @Test
    fun `decodes precision 5 polyline correctly`() {
        val points = listOf(
            GeoPoint(13.08270, 80.27070),
            GeoPoint(13.62880, 79.41920)
        )
        val encoded = encodePolyline(points, precision = 5)
        val decoded = PolylineDecoder.decode(encoded, precision = 5)

        assertEquals(2, decoded.size)
        assertEquals(13.0827, decoded[0].latitude, 0.0001)
        assertEquals(80.2707, decoded[0].longitude, 0.0001)
    }

    @Test
    fun `returns empty list on null or empty input`() {
        assertTrue(PolylineDecoder.decode(null).isEmpty())
        assertTrue(PolylineDecoder.decode("").isEmpty())
    }

    @Test
    fun `returns empty list on truncated malformed input without throwing`() {
        val malformed = "_p~iF~ps|U_"
        val decoded = PolylineDecoder.decode(malformed, precision = 6)
        assertTrue(decoded.isEmpty())
    }

    @Test
    fun `returns empty list on unsupported precision without throwing`() {
        val encoded = "wco}W_q`knE"
        assertTrue(PolylineDecoder.decode(encoded, precision = 4).isEmpty())
        assertTrue(PolylineDecoder.decode(encoded, precision = 7).isEmpty())
    }

    @Test
    fun `round trips 3 points at precision 6 losslessly`() {
        val original = listOf(
            GeoPoint(12.971600, 77.594600),
            GeoPoint(13.082700, 80.270700),
            GeoPoint(13.628800, 79.419200)
        )
        val encoded = encodePolyline(original, precision = 6)
        val decoded = PolylineDecoder.decode(encoded, precision = 6)

        assertEquals(3, decoded.size)
        assertEquals(original[0].latitude, decoded[0].latitude, 0.00001)
        assertEquals(original[1].longitude, decoded[1].longitude, 0.00001)
        assertEquals(original[2].latitude, decoded[2].latitude, 0.00001)
    }
}
