package com.example.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class IsometricArtTest {
    @Test fun everyWizardOptionHasArt() {
        val options = listOf(
            "BusinessCenter" to "Daily Commute", "Groups" to "Family Trip", "Person" to "Solo Travel",
            "ErrorOutline" to "Emergency / Urgent", "DarkMode" to "Night Travel", "Explore" to "Sightseeing",
            "TwoWheeler" to "Two-Wheeler / Bike", "DirectionsCar" to "Car / Hatchback",
            "DirectionsCar" to "SUV", "LocalTaxi" to "Auto / Cab", "DirectionsBus" to "Public Bus",
            "LocalShipping" to "Heavy Vehicle", "AltRoute" to "National Highways", "AddRoad" to "Smooth Paved",
            "Construction" to "Avoid Narrow Broken", "Terrain" to "Avoid Steep Ghats", "Lightbulb" to "Well Lit",
            "Security" to "Safest Route", "Timer" to "Fastest Route", "Traffic" to "Avoid Heavy Traffic",
            "MoneyOff" to "Avoid Tolls", "LocalGasStation" to "Fuel Efficient")
        val resources = options.map { (icon, label) ->
            val key = requireNotNull(isometricKey("Outlined.$icon", label))
            requireNotNull(isometricResource(key))
        }
        assertEquals(options.size, resources.toSet().size)
        listOf("location", "context", "vehicle", "road", "route", "destination").forEach {
            assertNotNull(isometricResource(it))
        }
    }
}
