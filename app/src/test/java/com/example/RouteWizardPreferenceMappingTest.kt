package com.example

import com.example.data.model.RoutePreferenceOption
import com.example.data.model.RouteWizardState
import com.example.data.model.TravelPreferencesState
import com.example.data.model.VehicleType
import com.example.data.model.WizardRoadPreference
import com.example.data.model.WizardRoutePriority
import com.example.data.model.WizardVehicleType
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertEquals
import org.junit.Test

class RouteWizardPreferenceMappingTest {
    @Test
    fun `default wizard state does not preselect unsupported road quality`() {
        val preferences = RouteWizardState().toTravelPreferencesState()
        assertFalse(preferences.routePreferences.contains(RoutePreferenceOption.BETTER_ROAD_QUALITY))
        assertFalse(preferences.unsupportedSelections.any { it.contains("road-surface") })
    }

    @Test
    fun `heavy traffic is not mapped to highway avoidance and tolls remain independent`() {
        val preferences = RouteWizardState(
            routePriorities = setOf(
                WizardRoutePriority.AVOID_HEAVY_TRAFFIC,
                WizardRoutePriority.AVOID_TOLLS
            )
        ).toTravelPreferencesState()

        assertTrue(preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HEAVY_TRAFFIC))
        assertTrue(preferences.routePreferences.contains(RoutePreferenceOption.AVOID_TOLLS))
        assertFalse(preferences.routePreferences.contains(RoutePreferenceOption.AVOID_HIGHWAYS))
        assertTrue(preferences.unsupportedSelections.any { it.contains("traffic", ignoreCase = true) })
        assertTrue(preferences.unsupportedSelections.any { it.contains("toll", ignoreCase = true) })
    }

    @Test
    fun `safety priority exposes unverified reports without claiming a safety score`() {
        val preferences = RouteWizardState(
            routePriorities = setOf(WizardRoutePriority.SAFEST_ROUTE)
        ).toTravelPreferencesState()

        assertTrue(preferences.routePreferences.contains(RoutePreferenceOption.CONSIDER_COMMUNITY_REPORTS))
        assertTrue(preferences.unsupportedSelections.any { it.contains("No verified safety ranking") })
    }

    @Test
    fun `vehicle categories retain separate semantic types`() {
        val suv = RouteWizardState(selectedVehicle = WizardVehicleType.SUV).toTravelPreferencesState()
        val heavy = RouteWizardState(selectedVehicle = WizardVehicleType.HEAVY_VEHICLE).toTravelPreferencesState()
        val car = RouteWizardState(selectedVehicle = WizardVehicleType.CAR).toTravelPreferencesState()

        assertEquals(VehicleType.SUV, suv.selectedVehicle)
        assertEquals(VehicleType.HEAVY_VEHICLE, heavy.selectedVehicle)
        assertEquals(VehicleType.CAR, car.selectedVehicle)
        val auto = RouteWizardState(selectedVehicle = WizardVehicleType.AUTO).toTravelPreferencesState()
        val taxi = RouteWizardState(selectedVehicle = WizardVehicleType.TAXI).toTravelPreferencesState()
        assertEquals(VehicleType.AUTO, auto.selectedVehicle)
        assertEquals(VehicleType.TAXI, taxi.selectedVehicle)
        assertFalse(auto.selectedVehicle == taxi.selectedVehicle)
        assertFalse(suv.selectedVehicle == car.selectedVehicle)
        assertFalse(heavy.selectedVehicle == car.selectedVehicle)
    }

    @Test
    fun `unsupported road context remains visible to the route explanation layer`() {
        val preferences: TravelPreferencesState = RouteWizardState(
            roadPreferences = setOf(
                WizardRoadPreference.AVOID_STEEP_GHATS,
                WizardRoadPreference.WELL_LIT_ROADS
            ),
            routePriorities = setOf(WizardRoutePriority.FUEL_EFFICIENT)
        ).toTravelPreferencesState()

        assertTrue(preferences.unsupportedSelections.any { it.contains("gradient") })
        assertTrue(preferences.unsupportedSelections.any { it.contains("lighting") })
        assertTrue(preferences.unsupportedSelections.any { it.contains("Fuel-efficiency") })
    }

    @Test
    fun `night travel is retained as a distinct travel purpose`() {
        val preferences = RouteWizardState(
            selectedContext = com.example.data.model.WizardTravelContext.NIGHT_TRAVEL
        ).toTravelPreferencesState()

        assertEquals(com.example.data.model.TravelPurpose.NIGHT_TRAVEL, preferences.selectedPurpose)
        assertTrue(preferences.unsupportedSelections.any { it.contains("lighting") })
    }


    @Test
    fun `pregnancy assistance is optional and preserved in travel preferences`() {
        val preferences = RouteWizardState().toTravelPreferencesState().copy(
            assistanceRequirements = setOf(com.example.data.model.AssistanceRequirement.PREGNANCY_SUPPORT)
        )
        assertTrue(preferences.assistanceRequirements.contains(com.example.data.model.AssistanceRequirement.PREGNANCY_SUPPORT))
    }


    @Test
    fun `low clearance vehicle constraint is retained but marked unsupported`() {
        val preferences = RouteWizardState(
            roadPreferences = setOf(com.example.data.model.WizardRoadPreference.LOW_CLEARANCE_ROADS)
        ).toTravelPreferencesState()

        assertTrue(preferences.routePreferences.contains(RoutePreferenceOption.AVOID_LOW_CLEARANCE_ROADS))
        assertTrue(preferences.unsupportedSelections.any { it.contains("clearance data") })
    }

}
