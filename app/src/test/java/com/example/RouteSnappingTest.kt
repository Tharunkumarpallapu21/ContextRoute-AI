package com.example

import com.example.data.model.GeoPoint
import com.example.ui.route.snapToRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RouteSnappingTest {
    private val route = listOf(
        GeoPoint(0.0, 0.0),
        GeoPoint(0.0, 0.001)
    )

    @Test
    fun snapsNearbyGpsFixToRouteSegment() {
        val snapped = snapToRoute(GeoPoint(0.0001, 0.0005), route)

        assertEquals(0.0, snapped?.point?.latitude ?: Double.NaN, 0.000001)
        assertEquals(0.0005, snapped?.point?.longitude ?: Double.NaN, 0.000001)
        assertEquals(90.0, snapped?.bearingDegrees ?: Double.NaN, 0.01)
    }

    @Test
    fun snapsGpsFixWithinThirtyFiveMeters() {
        val snapped = snapToRoute(GeoPoint(0.000314, 0.0005), route)

        assertEquals(0.0, snapped?.point?.latitude ?: Double.NaN, 0.000001)
    }

    @Test
    fun leavesGpsFixUnsnappedWhenMoreThanThirtyFiveMetersAway() {
        assertNull(snapToRoute(GeoPoint(0.000316, 0.0005), route))
    }
}
