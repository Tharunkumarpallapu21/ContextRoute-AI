package com.example.ui.map

import com.example.data.model.GeoPoint
import com.example.data.repository.TomTomTrafficRepository
import com.example.ui.navigation.RoutePlannerUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TrafficOverlayTest {

    @Test
    fun `RoutePlannerUiState initializes trafficStatus as LOADING until verified`() {
        val uiState = RoutePlannerUiState()
        assertTrue("Traffic must be ON by default (showLiveTraffic = true)", uiState.showLiveTraffic)
        assertEquals(TrafficStatus.LOADING, uiState.trafficStatus)
    }

    @Test
    fun `RouteTrafficSegment default level is unavailable`() {
        val seg = com.example.data.model.RouteTrafficSegment(listOf(GeoPoint(13.0827, 80.2707), GeoPoint(13.0830, 80.2710)))
        assertEquals("unavailable", seg.trafficLevel)
    }

    @Test
    fun `TrafficStatus enum contains all required states`() {
        assertEquals("Live", TrafficStatus.LIVE.label)
        assertEquals("Updating...", TrafficStatus.LOADING.label)
        assertEquals("Stale", TrafficStatus.STALE.label)
        assertEquals("Offline", TrafficStatus.UNAVAILABLE.label)
    }

    @Test
    fun `computeMercatorTileCoordinate calculates valid tile coordinates`() {
        val chennai = GeoPoint(13.0827, 80.2707)
        val (x, y) = TomTomTrafficRepository.computeMercatorTileCoordinate(chennai, 12)
        assertTrue("Mercator tile X should be positive", x > 0)
        assertTrue("Mercator tile Y should be positive", y > 0)
    }

    @Test
    fun `parseFlowSegmentTrafficLevel maps speed ratio correctly`() {
        val freeFlowJson = """
            {
              "flowSegmentData": {
                "currentSpeed": 80.0,
                "freeFlowSpeed": 80.0,
                "roadClosure": false
              }
            }
        """.trimIndent()
        assertEquals("green", TomTomTrafficRepository.parseFlowSegmentTrafficLevel(freeFlowJson))

        val moderateJson = """
            {
              "flowSegmentData": {
                "currentSpeed": 55.0,
                "freeFlowSpeed": 80.0,
                "roadClosure": false
              }
            }
        """.trimIndent()
        assertEquals("orange", TomTomTrafficRepository.parseFlowSegmentTrafficLevel(moderateJson))

        val heavyJson = """
            {
              "flowSegmentData": {
                "currentSpeed": 30.0,
                "freeFlowSpeed": 80.0,
                "roadClosure": false
              }
            }
        """.trimIndent()
        assertEquals("red", TomTomTrafficRepository.parseFlowSegmentTrafficLevel(heavyJson))

        val closureJson = """
            {
              "flowSegmentData": {
                "currentSpeed": 0.0,
                "freeFlowSpeed": 80.0,
                "roadClosure": true
              }
            }
        """.trimIndent()
        assertEquals("dark_red", TomTomTrafficRepository.parseFlowSegmentTrafficLevel(closureJson))
    }
}
