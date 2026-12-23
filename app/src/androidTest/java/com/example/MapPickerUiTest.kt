package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.data.model.AppSettingsState
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.HazardCategory
import com.example.data.model.HazardLocalStatus
import com.example.data.model.HazardReport
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RouteAlternative
import com.example.data.model.RouteStep
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.ui.home.HomeMapScreen
import com.example.ui.home.InteractiveMapPickerView
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.report.ReportHazardScreen
import com.example.ui.report.ReportHazardUiState
import com.example.ui.report.ReportHazardViewModel
import com.example.ui.route.LiveNavigationScreen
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
        var zoomedIn = false
        var zoomedOut = false

        val uiState = RoutePlannerUiState(
            destinationLocation = "Tirupati Temple",
            gpsStatus = GpsBannerStatus.Ready
        )

        composeTestRule.setContent {
            HomeMapScreen(
                uiState = uiState,
                settings = AppSettingsState(showMapZoomControls = true),
                onViewportChanged = { _, _ -> },
                onZoomIn = { zoomedIn = true },
                onZoomOut = { zoomedOut = true },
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

        composeTestRule.onNodeWithTag("map_zoom_in_button").performClick()
        assertTrue(zoomedIn)

        composeTestRule.onNodeWithTag("map_zoom_out_button").performClick()
        assertTrue(zoomedOut)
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
    fun testHomeMapScreenOfflineNetworkBanner() {
        val uiState = RoutePlannerUiState(
            isNetworkAvailable = false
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

        composeTestRule.onNodeWithText("Offline mode", substring = true).assertIsDisplayed()
    }

    @Test
    fun testOriginChooseOnMapHeaderAndConfirm() {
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
                onSelectNearbyPoi = {},
                onConfirmClick = { confirmed = true }
            )
        }

        composeTestRule.onNodeWithText("Choose on map").assertIsDisplayed()
        composeTestRule.onNodeWithText("Drag the map to choose a place (Starting location)").assertIsDisplayed()
        composeTestRule.onNodeWithText("Chennai, Tamil Nadu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_map_picker_button").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun testDestinationChooseOnMapHeaderAndPlacesNearby() {
        val nearbyPoi = GeocodedPlace(
            id = "poi_1",
            title = "City Central Hospital",
            subtitle = "1.5 km away • Hospital",
            coordinates = GeoPoint(12.9716, 77.5946),
            provenance = DataSourceProvenance.LOCAL_DEMO
        )
        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.DESTINATION,
            pickerCenter = GeoPoint(12.9716, 77.5946),
            pickerResolvedName = "Bengaluru, Karnataka",
            pickerNearbyPois = listOf(nearbyPoi)
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.DESTINATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onSelectNearbyPoi = {},
                onConfirmClick = {}
            )
        }

        composeTestRule.onNodeWithText("Choose on map").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bengaluru, Karnataka").assertIsDisplayed()
        composeTestRule.onNodeWithText("Places nearby").assertIsDisplayed()
        composeTestRule.onNodeWithText("City Central Hospital").assertIsDisplayed()
    }

    @Test
    fun testEmptyNearbyPoisInChooseOnMap() {
        var confirmed = false
        val uiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.STARTING_LOCATION,
            pickerCenter = GeoPoint(13.0827, 80.2707),
            pickerResolvedName = "13.0827, 80.2707",
            pickerNearbyPois = emptyList(),
            isFetchingPickerPois = false
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.STARTING_LOCATION,
                uiState = uiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onSelectNearbyPoi = {},
                onConfirmClick = { confirmed = true }
            )
        }

        composeTestRule.onNodeWithText("Choose on map").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_map_picker_button").assertIsDisplayed()
        composeTestRule.onNodeWithTag("confirm_map_picker_button").performClick()

        assertTrue(confirmed)
    }

    @Test
    fun testResolvingAndOfflineStatesInChooseOnMap() {
        val resolvingUiState = RoutePlannerUiState(
            pickerTarget = LocationSearchTarget.DESTINATION,
            pickerCenter = GeoPoint(14.4426, 79.9865),
            isReverseGeocodingPicker = true
        )

        composeTestRule.setContent {
            InteractiveMapPickerView(
                target = LocationSearchTarget.DESTINATION,
                uiState = resolvingUiState,
                onBackClick = {},
                onViewportChanged = { _, _ -> },
                onSelectNearbyPoi = {},
                onConfirmClick = {}
            )
        }

        composeTestRule.onNodeWithText("Resolving place name...").assertIsDisplayed()
    }

    @Test
    fun testReportHazardScreenFormControlsAndModal() {
        val viewModel = ReportHazardViewModel(ApplicationProvider.getApplicationContext())
        val uiState = ReportHazardUiState(
            showMapPickerDialog = true,
            pickerCenter = GeoPoint(14.4426, 79.9865)
        )

        composeTestRule.setContent {
            ReportHazardScreen(
                uiState = uiState,
                settings = AppSettingsState(),
                viewModel = viewModel,
                onReturnHome = {}
            )
        }

        composeTestRule.onNodeWithText("1. Hazard Category").assertIsDisplayed()
        composeTestRule.onNodeWithText("Pin Hazard Location").assertIsDisplayed()
        composeTestRule.onNodeWithText("Confirm Location").performClick()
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

    @Test
    fun testRouteAlternativesScreenCacheStatusBannerAndRefresh() {
        var refreshed = false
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
            routingResult = RoutingResult.Success(routes = listOf(route), providerName = "Local Cache", profileUsed = "cached"),
            cachedRouteSource = com.example.data.cache.RouteSource.FRESH_CACHE,
            cacheStatusMessage = "Showing fresh cached route (10 min ago)"
        )

        composeTestRule.setContent {
            RouteAlternativesScreen(
                uiState = uiState,
                settings = AppSettingsState(),
                onBackClick = {},
                onSelectRoute = {},
                onOpenRouteDetails = {},
                onOpenRoutePreview = {},
                onRetryFindRoutes = { refreshed = true },
                onEditLocations = {},
                onViewportChanged = { _, _ -> }
            )
        }

        composeTestRule.onNodeWithText("Showing fresh cached route (10 min ago)").assertIsDisplayed()
        composeTestRule.onNodeWithTag("refresh_routes_button").performClick()

        assertTrue(refreshed)
    }

    @Test
    fun testLiveNavigationScreenUIAndEmergencyButton() {
        var emergencyOpened = false
        val step = RouteStep(
            instruction = "Turn right onto NH44",
            roadName = "NH44",
            distanceMeters = 10000.0,
            durationSeconds = 480.0,
            maneuverLocation = GeoPoint(12.5, 77.5)
        )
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
            steps = listOf(step),
            provenance = DataSourceProvenance.ACTUAL_PROVIDER
        )
        val uiState = RoutePlannerUiState(
            destinationLocation = "End City",
            isNavigating = true,
            routingResult = RoutingResult.Success(routes = listOf(route), providerName = "OSRM", profileUsed = "driving")
        )

        composeTestRule.setContent {
            LiveNavigationScreen(
                uiState = uiState,
                onViewportChanged = { _, _ -> },
                onOpenRouteOverview = {},
                onSubmitQuickReport = { _, _ -> Result.success(HazardReport("r1", HazardCategory.POTHOLE, "", 0.0, 0.0, "", null, 0, HazardLocalStatus.SAVED_LOCALLY, "")) },
                onOpenEmergency = { emergencyOpened = true },
                onOpenTravelContext = {},
                onOpenSettings = {},
                onEndNavigation = {}
            )
        }

        composeTestRule.onNodeWithText("NH44", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithTag("navigation_emergency_button").performClick()

        assertTrue(emergencyOpened)
    }
}
