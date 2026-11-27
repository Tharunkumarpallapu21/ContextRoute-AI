package com.example.ui.map

import com.example.data.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class RouteRendererBoundsTest {

    @Test
    fun `empty geometry returns null bounds`() {
        assertNull(RouteRenderer.computeBounds(emptyList()))
    }

    @Test
    fun `single point geometry returns bounds containing that point`() {
        val pt = GeoPoint(13.0827, 80.2707)
        val bounds = RouteRenderer.computeBounds(listOf(pt))

        assertNotNull(bounds)
        assertEquals(13.0827, bounds?.northEast?.latitude ?: Double.NaN, 0.0001)
        assertEquals(13.0827, bounds?.southWest?.latitude ?: Double.NaN, 0.0001)
        assertEquals(80.2707, bounds?.northEast?.longitude ?: Double.NaN, 0.0001)
        assertEquals(80.2707, bounds?.southWest?.longitude ?: Double.NaN, 0.0001)
    }

    @Test
    fun `multiple points across quadrants return bounds containing all points`() {
        val points = listOf(
            GeoPoint(12.0, 77.0),
            GeoPoint(13.5, 78.5),
            GeoPoint(11.2, 79.8),
            GeoPoint(14.0, 76.5)
        )
        val bounds = RouteRenderer.computeBounds(points)

        assertNotNull(bounds)
        assertEquals(14.0, bounds?.northEast?.latitude ?: Double.NaN, 0.0001)
        assertEquals(11.2, bounds?.southWest?.latitude ?: Double.NaN, 0.0001)
        assertEquals(79.8, bounds?.northEast?.longitude ?: Double.NaN, 0.0001)
        assertEquals(76.5, bounds?.southWest?.longitude ?: Double.NaN, 0.0001)
    }

    @Test
    fun `computeMarkerFeatures produces valid origin and destination Point objects`() {
        val origin = GeoPoint(13.0827, 80.2707)
        val destination = GeoPoint(13.6288, 79.4192)

        val (originPoint, destPoint) = RouteRenderer.computeMarkerFeatures(origin, destination)

        assertEquals(80.2707, originPoint.longitude(), 0.0001)
        assertEquals(13.0827, originPoint.latitude(), 0.0001)
        assertEquals(79.4192, destPoint.longitude(), 0.0001)
        assertEquals(13.6288, destPoint.latitude(), 0.0001)
    }
}
