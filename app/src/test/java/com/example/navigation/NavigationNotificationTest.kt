package com.example.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class NavigationNotificationTest {

    @Test
    fun `format computes correct title with distance and instruction`() {
        val state = NavigationNotificationState.format(
            remainingDistanceKm = 13.2,
            instruction = "At the roundabout, take the 2nd exit",
            arrivalTimeLabel = "12:21 pm",
            totalDistanceKm = 26.4
        )
        assertEquals("13 km • At the roundabout, take the 2nd exit", state.title)
        assertEquals("Arrive 12:21 pm", state.subText)
    }

    @Test
    fun `format computes correct progress percentage`() {
        val startState = NavigationNotificationState.format(
            remainingDistanceKm = 20.0,
            instruction = "Head north",
            arrivalTimeLabel = "1:00 pm",
            totalDistanceKm = 20.0
        )
        assertEquals(0, startState.progressPercent)

        val halfwayState = NavigationNotificationState.format(
            remainingDistanceKm = 10.0,
            instruction = "Turn right onto MG Road",
            arrivalTimeLabel = "1:15 pm",
            totalDistanceKm = 20.0
        )
        assertEquals(50, halfwayState.progressPercent)

        val arriveState = NavigationNotificationState.format(
            remainingDistanceKm = 0.0,
            instruction = "Arrived at destination",
            arrivalTimeLabel = "1:30 pm",
            totalDistanceKm = 20.0
        )
        assertEquals(100, arriveState.progressPercent)
    }

    @Test
    fun `format handles null and zero total distance gracefully`() {
        val state = NavigationNotificationState.format(
            remainingDistanceKm = null,
            instruction = null,
            arrivalTimeLabel = null,
            totalDistanceKm = 0.0
        )
        assertEquals("-- km • Continue on route", state.title)
        assertEquals("Navigation in progress", state.subText)
        assertEquals(0, state.progressPercent)
    }

    @Test
    fun `format maps maneuver icon type correctly`() {
        assertEquals("TURN_LEFT", NavigationNotificationState.format(5.0, "Turn left on Park Street", "2:00 pm", 10.0).maneuverIconType)
        assertEquals("TURN_RIGHT", NavigationNotificationState.format(5.0, "Turn right on Ring Road", "2:00 pm", 10.0).maneuverIconType)
        assertEquals("ROUNDABOUT", NavigationNotificationState.format(5.0, "Take 2nd exit at roundabout", "2:00 pm", 10.0).maneuverIconType)
        assertEquals("ARRIVE", NavigationNotificationState.format(0.1, "Arrive at destination", "2:00 pm", 10.0).maneuverIconType)
        assertEquals("STRAIGHT", NavigationNotificationState.format(5.0, "Continue straight on NH 44", "2:00 pm", 10.0).maneuverIconType)
    }
}
