package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.model.AppSettingsState
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RouteAlternative
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.ui.home.HomeMapScreen
import com.example.ui.home.InteractiveMapPickerView
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.route.RouteAlternativesScreen
import com.example.ui.route.RoutePreviewScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MapPickerUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun testHomeMapScreenControlsAndSearchPill() {
        var searchOpened = false
        var profileOpened = false
        var recentered = false

        val uiState = RoutePlannerUiState(
            destinationLocation = "Tirupati Temple",
            gpsStatus = GpsBannerStatus.Ready
        )

        composeTestRule.setContent {
            HomeMapScreen(
                uiState = uiState,
                settings = AppSettingsState(showMapZoomControls = true),
                onViewportChanged = { _, _ -> },
                onZoomIn = {},
                onZoomOut = {},
                onRecenter = { recentered = true },
                onOpenSearch = { searchOpened = true },
                onOpenProfile = { profileOpened = true },
                onLocationPermissionResult = {},
                onRetryGps = {}
            )
        }

        composeTestRule.onNodeWithTag("home_floating_search_bar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Tirupati Temple").assertIsDisplayed()

        composeTestRule.onNodeWithTag("home_floating_search_bar").performClick()
        assertTrue(searchOpened)

        composeTestRule.onNodeWithTag("home_profile_button").performClick()
        assertTrue(profileOpened)

        composeTestRule.onNodeWithTag("map_recenter_button").performClick()
        assertTrue(recentered)
    }

    @Test
    fun testHomeMapScreenGpsPermissionBanner() {
        val uiState = RoutePlannerUiState(
            gpsStatus = GpsBannerStatus.PermissionDenied
        )

        composeTestRule.setContent {
            HomeMapScreen(
                uiState = uiState,
                settings = AppSettingsState(),
                onViewportChanged = { _, _ -> },
                onZoomIn = {},
                onZoomOut = {},
                onRecenter = {},
                onOpenSearch = {},
                onOpenProfile = {},
                onLocationPermissionResult = {},
                onRetryGps = {}
            )
        }

        composeTestRule.onNodeWithText("Location permission denied. Tap Allow to show your GPS position.").assertIsDisplayed()
    }

    @Test
    fun testOriginMapPickerHeaderAndConfirm() {
        var confirmed = false

        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.STARTING_LOCATION,
            pickerCenter = GeoPoint(13.0827, 80.2707),
            pickerResolvedName = "Chennai, Tamil Nadu"
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.STARTING_LOCATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onConfirmClick = { confirmed = true }
            )
        }

        composeTestRule.onNodeWithText("Select Starting Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chennai, Tamil Nadu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_map_picker_button").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun testDestinationMapPickerHeader() {
        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.DESTINATION,
            pickerCenter = GeoPoint(12.9716, 77.5946),
            pickerResolvedName = "Bengaluru, Karnataka"
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.DESTINATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onConfirmClick = {}
            )
        }

        composeTestRule.onNodeWithText("Select Destination").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bengaluru, Karnataka").assertIsDisplayed()
    }

    @Test
    fun testRoutePreviewScreenUI() {
        var startedNav = false
        val route = RouteAlternative(
            routeId = "r1",
            routeLabel = "Route 1",
            geometry = listOf(GeoPoint(12.0, 77.0), GeoPoint(13.0, 78.0)),
            distanceKm = 100.0,
            durationMinutes = 90,
            characteristics = listOf("Fastest"),
            highwayNames = listOf("NH44"),
            tollNote = null,
            roadConditionNote = null,
            suitabilityReasons = emptyList(),
            preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(),
            steps = emptyList(),
            provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )
        val uiState = RoutePlannerUiState(
            startingLocation = "Start City",
            destinationLocation = "End City",
            routingResult = RoutingResult.Success(routes = listOf(route), providerName = "OSRM", profileUsed = "driving")
        )

        composeTestRule.setContent {
            RoutePreviewScreen(
                uiState = uiState,
                travelPrefs = TravelPreferencesState(),
                settings = AppSettingsState(),
                onBackClick = {},
                onEditLocations = {},
                onChangeRoute = {},
                onStartNavigation = { startedNav = true },
                onViewportChanged = { _, _ -> }
            )
        }

        composeTestRule.onNodeWithText("Route Preview").assertIsDisplayed()
        composeTestRule.onNodeWithText("From: Start City", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Start Navigation", substring = true).performClick()

        assertTrue(startedNav)
    }

    @Test
    fun testRouteAlternativesScreenUI() {
        val route = RouteAlternative(
            routeId = "r1",
            routeLabel = "Route 1",
            geometry = listOf(GeoPoint(12.0, 77.0), GeoPoint(13.0, 78.0)),
            distanceKm = 100.0,
            durationMinutes = 90,
            characteristics = listOf("Fastest"),
            highwayNames = listOf("NH44"),
            tollNote = null,
            roadConditionNote = null,
            suitabilityReasons = emptyList(),
            preferenceCaveats = emptyList(),
            nearbyHazards = emptyList(),
            steps = emptyList(),
            provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )
        val uiState = RoutePlannerUiState(
            startingLocation = "Start City",
            destinationLocation = "End City",
            routingResult = RoutingResult.Success(routes = listOf(route), providerName = "OSRM", profileUsed = "driving")
        )

        composeTestRule.setContent {
            RouteAlternativesScreen(
                uiState = uiState,
                settings = AppSettingsState(),
                onBackClick = {},
                onSelectRoute = {},
                onOpenRouteDetails = {},
                onOpenRoutePreview = {},
                onRetryFindRoutes = {},
                onEditLocations = {},
                onViewportChanged = { _, _ -> }
            )
        }

        composeTestRule.onNodeWithText("Route Alternatives").assertIsDisplayed()
    }
}
