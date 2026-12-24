package com.example

import android.graphics.Bitmap
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.model.*
import com.example.data.repository.LocalEmergencyRepository
import com.example.data.repository.LocalExploreRepository
import com.example.data.repository.LocalNearbyRepository
import com.example.ui.emergency.*
import com.example.ui.explore.*
import com.example.ui.home.HomeMapScreen
import com.example.ui.home.LocationSearchScreen
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.profile.*
import com.example.ui.report.*
import com.example.ui.route.*
import com.example.ui.splash.ContextRouteSplashScreen
import com.example.ui.theme.ContextRouteTheme
import com.example.ui.travel.*
import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Native-device screenshot evidence, not a pixel-diff assertion.
 * Local catalogue and synthetic route fixtures are test-only; no live services
 * are claimed to have been verified. Each test has a fresh Compose host.
 */
@RunWith(AndroidJUnit4::class)
class ScreenScreenshotAuditTest {
    @get:Rule
    val compose = createComposeRule()

    private val catalogue = LocalExploreRepository()
    private val nearby = LocalNearbyRepository()
    private val origin = GeoPoint(13.45, 79.55)
    private val destinationPoint = GeoPoint(13.63, 79.42)
    private val featured get() = catalogue.getFeaturedDestinations()
    private val settings = AppSettingsState()
    private val prefs = TravelPreferencesState(
        selectedPurpose = TravelPurpose.FAMILY_TRIP,
        travellingWith = setOf(TravellingWithOption.FAMILY),
        selectedVehicle = VehicleType.CAR
    )
    private val route = RouteAlternative(
        routeId = "visual-audit-fixture",
        routeLabel = "Recommended route",
        geometry = listOf(origin, GeoPoint(13.52, 79.48), destinationPoint),
        distanceKm = 28.0,
        durationMinutes = 44,
        characteristics = listOf("Sample route for visual audit"),
        highwayNames = listOf("Sample highway"),
        tollNote = null,
        roadConditionNote = null,
        suitabilityReasons = listOf("Example travel context"),
        preferenceCaveats = emptyList(),
        nearbyHazards = emptyList(),
        steps = listOf(RouteStep("Continue straight", "Sample road", 1200.0, 100.0, origin)),
        provenance = DataSourceProvenance.LOCAL_DEMO
    )
    private val state = RoutePlannerUiState(
        startingLocation = "Puttur",
        destinationLocation = "Tirupati",
        startSelection = LocationSelection(label = "Puttur", coordinates = origin, sourceKind = LocationSourceKind.LOCAL_DEMO),
        destinationSelection = LocationSelection(label = "Tirupati", coordinates = destinationPoint, sourceKind = LocationSourceKind.LOCAL_DEMO),
        gpsStatus = GpsBannerStatus.Ready,
        mapCenter = origin,
        mapZoom = 11f,
        showLiveTraffic = false,
        userGpsLocation = origin,
        routingResult = RoutingResult.Success(
            routes = listOf(route, route.copy(routeId = "visual-audit-alternative", routeLabel = "Alternative route", durationMinutes = 49)),
            providerName = "Visual audit fixture",
            profileUsed = "driving"
        )
    )
    private val recent = RecentSearchEntry(
        entryId = "audit-recent",
        kind = SearchEntryKind.DESTINATION,
        primaryLabel = "Tirupati",
        secondaryLabel = "Andhra Pradesh",
        latitude = destinationPoint.latitude,
        longitude = destinationPoint.longitude,
        timestampMillis = 1760000000000L
    )
    private val profile get() = ProfileUiState(
        userProfile = UserProfile(displayName = "Audit traveller"),
        savedDestinations = featured.take(2),
        recentSearches = listOf(recent)
    )
    private val emergency get() = EmergencyUiState(
        gpsMessage = "Visual audit: local catalogue",
        manualCities = nearby.getManualCities(),
        facilities = LocalEmergencyRepository().getAllEmergencyFacilities().take(5)
            .map { EmergencyFacilityWithDistance(it, null) }
    )

    private fun capture(name: String, screen: @Composable () -> Unit) {
        compose.setContent {
            ContextRouteTheme(darkTheme = false) { screen() }
        }
        compose.waitForIdle()
        // Allow native MapLibre surfaces time to present a frame.
        SystemClock.sleep(750)
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val directory = requireNotNull(instrumentation.targetContext.getExternalFilesDir("visual-audit"))
        check(directory.isDirectory || directory.mkdirs())
        val screenshot = requireNotNull(instrumentation.uiAutomation.takeScreenshot()) {
            "Native screenshot unavailable for $name"
        }
        try {
            File(directory, "$name.png").outputStream().use {
                check(screenshot.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        } finally {
            screenshot.recycle()
        }
    }

    @Composable
    private fun SearchFixture(destinationOnly: Boolean = false, wizardStep: Int? = null) {
        LocationSearchScreen(
            uiState = if (wizardStep != null) state.copy(wizardState = state.wizardState.copy(step = wizardStep), activeSearchTarget = null, pickerTarget = null) else if (destinationOnly) state.copy(
                pickerTarget = LocationSearchTarget.DESTINATION,
                pickerCenter = destinationPoint,
                pickerResolvedName = "Tirupati, Andhra Pradesh"
            ) else state.copy(
                activeSearchTarget = LocationSearchTarget.STARTING_LOCATION,
                localSuggestions = featured.take(5).map {
                    GeocodedPlace(
                        id = it.destinationId,
                        title = it.destinationName,
                        subtitle = it.cityAndState,
                        coordinates = GeoPoint(it.latitude, it.longitude),
                        provenance = DataSourceProvenance.LOCAL_DEMO
                    )
                }
            ),
            travelPrefs = prefs, settings = settings, onBackClick = {},
            onOpenTargetSearch = {}, onCloseSubmode = {}, onSearchQueryChange = {},
            onSelectPlace = { _, _ -> }, onUseCurrentGps = {}, onOpenMapPicker = {},
            onPickerViewportChanged = { _, _ -> }, onConfirmMapPicker = {},
            onSwapLocations = {}, onFindRoutesClick = {}, onOpenTravelContext = {},
            onOpenVehiclePrefs = {}, onOpenRoutePrefs = {}, onLocationPermissionResult = {},
            isDestinationOnlyMode = destinationOnly
        )
    }

    @Test fun wizardStep01() = capture("wizard-01") { SearchFixture(wizardStep = 1) }
    @Test fun wizardStep02() = capture("wizard-02") { SearchFixture(wizardStep = 2) }
    @Test fun wizardStep03() = capture("wizard-03") { SearchFixture(wizardStep = 3) }
    @Test fun wizardStep04() = capture("wizard-04") { SearchFixture(wizardStep = 4) }
    @Test fun wizardStep05() = capture("wizard-05") { SearchFixture(wizardStep = 5) }

    @Test fun screen00Splash() = capture("00-splash") { ContextRouteSplashScreen(onSplashFinished = {}) }

    @Test fun screen01Home() {
        var emergencyOpened = false
        var searchOpened = false
        capture("01-home-map") {
            HomeMapScreen(
                uiState = state, settings = settings,
                onViewportChanged = { _, _ -> }, onZoomIn = {}, onZoomOut = {}, onRecenter = {},
                onOpenSearch = { searchOpened = true }, onOpenProfile = {},
                onLocationPermissionResult = {}, onRetryGps = {},
                onOpenEmergency = { emergencyOpened = true }
            )
        }
        compose.onNodeWithTag("home_floating_search_bar").performClick()
        compose.onNodeWithTag("home_emergency_button").performClick()
        assertTrue(searchOpened && emergencyOpened)
    }

    @Test fun screen02LocationSearch() = capture("02-location-search") { SearchFixture() }
    @Test fun screen03SelectDestination() = capture("03-select-destination") { SearchFixture(destinationOnly = true) }

    @Test fun screen04TravelContext() = capture("04-travel-context") {
        TravelContextScreen(
            uiState = prefs, onBackClick = {}, onPurposeClick = {},
            onTravellingWithClick = {}, onAssistanceClick = {}, onClearClick = {},
            onNextVehicleClick = {}, onDoneClick = {}
        )
    }

    @Test fun screen05Alternatives() = capture("05-route-alternatives") {
        RouteAlternativesScreen(
            uiState = state, settings = settings, onBackClick = {}, onSelectRoute = {},
            onOpenRouteDetails = {}, onOpenRoutePreview = {}, onRetryFindRoutes = {},
            onEditLocations = {}, onViewportChanged = { _, _ -> }
        )
    }

    @Test fun routeLoadingState() = capture("route-loading") {
        RouteAlternativesScreen(
            uiState = state.copy(isLoadingRoutes = true, routingResult = null),
            settings = settings, onBackClick = {}, onSelectRoute = {}, onOpenRouteDetails = {},
            onOpenRoutePreview = {}, onRetryFindRoutes = {}, onEditLocations = {}, onViewportChanged = { _, _ -> }
        )
    }

    @Test fun routeOfflineState() {
        var retried = false
        capture("route-offline") {
            RouteAlternativesScreen(
                uiState = state.copy(isNetworkAvailable = false, isLoadingRoutes = false,
                    routingResult = RoutingResult.Unavailable("Offline", "No saved route available.")),
                settings = settings, onBackClick = {}, onSelectRoute = {}, onOpenRouteDetails = {},
                onOpenRoutePreview = {}, onRetryFindRoutes = { retried = true }, onEditLocations = {}, onViewportChanged = { _, _ -> }
            )
        }
        compose.onNodeWithText("Retry").performClick()
        assertTrue(retried)
    }

    @Test fun screen06Details() = capture("06-route-details") {
        RouteDetailsScreen(uiState = state, onBackClick = {}, onContinueToPreview = {})
    }

    @Test fun screen07Preview() = capture("07-route-preview") {
        RoutePreviewScreen(
            uiState = state, travelPrefs = prefs, settings = settings, onBackClick = {},
            onEditLocations = {}, onChangeRoute = {}, onStartNavigation = {},
            onViewportChanged = { _, _ -> }
        )
    }

    @Test fun screen08LiveNavigation() = capture("08-live-navigation") {
        LiveNavigationScreen(
            uiState = state.copy(isNavigating = true, liveUserLocation = origin, remainingMinutes = 44, remainingDistanceKm = 28.0),
            onViewportChanged = { _, _ -> }, onOpenRouteOverview = {},
            onSubmitQuickReport = { _, _ -> Result.failure(IllegalStateException("Audit fixture only")) },
            onOpenEmergency = {}, onOpenTravelContext = {}, onOpenSettings = {}, onEndNavigation = {}
        )
    }

    @Test fun screen09Assistance() = capture("09-navigation-assistance") {
        NavigationAssistanceScreen(
            onBackClick = {}, onNearbyFacilitiesClick = {}, onReportHazardClick = {},
            onEmergencyAssistanceClick = {}, onRouteOverviewClick = {}
        )
    }

    @Test fun screen10Emergency() = capture("10-emergency-assistance") {
        EmergencyAssistanceScreen(
            uiState = emergency, onBackClick = {}, onOpenNearbyEmergencyFacilities = {},
            onSavePersonalContact = { _, _ -> }, onRefreshLocation = {},
            onPlanDirections = {}, onFeedback = {}
        )
    }

    @Test fun screen11Facilities() = capture("11-nearby-emergency") {
        NearbyEmergencyFacilitiesScreen(
            uiState = emergency, onBackClick = {}, onSelectTypeFilter = {},
            onSelectManualCity = {}, onRefreshLocation = {}, onPlanDirections = {}, onFeedback = {}
        )
    }

    @Test fun screen12Explore() = capture("12-explore-home") {
        ExploreHomeScreen(
            uiState = ExploreHomeUiState(featuredDestinations = featured, categories = catalogue.getCategories()),
            onSearchQueryChange = {}, onClearSearch = {}, onFeaturedDestinationClick = {},
            onCategoryClick = {}, onRegionClick = {}, onProfileClick = {}
        )
    }

    @Test fun screen13Category() = capture("13-category-results") {
        CategoryResultsScreen(
            uiState = CategoryResultsUiState(
                isLoading = false,
                items = catalogue.getDestinationsByCategory(ExploreCategoryType.TOURIST_PLACES)
                    .map { CategoryDestinationItem(destination = it) }
            ),
            onBackClick = {}, onToggleSearch = {}, onSearchQueryChange = {},
            onToggleFamilyFriendlyQuick = {}, onApplyFilters = {}, onClearAllFilters = {},
            onToggleSaved = {}, onDestinationClick = {}, onLocationPermissionResult = {}
        )
    }

    @Test fun screen14Destination() = capture("14-destination-details") {
        DestinationDetailsScreen(
            uiState = DestinationDetailsUiState(destination = featured.first()),
            onBackClick = {}, onToggleSaved = {}, onPlanRouteClick = {}
        )
    }

    @Test fun screen15Nearby() = capture("15-nearby-places") {
        val cities = nearby.getManualCities()
        NearbyPlacesScreen(
            uiState = NearbyPlacesUiState(
                isLoading = false, availableCities = cities,
                locationSource = cities.firstOrNull()?.let { NearbyLocationSource.ManualCity(it) } ?: NearbyLocationSource.None,
                places = nearby.getAllNearbyPlaces().take(5).mapIndexed { index, place ->
                    NearbyPlaceItem(place, (index + 1).toDouble())
                }
            ),
            onBackClick = {}, onLocationPermissionResult = {}, onSelectManualCity = {},
            onUseDeviceLocation = {}, onSelectCategory = {}, onPlanRouteClick = {}, onOpenDestinationDetails = {}
        )
    }

    @Test fun screen16Hazard() = capture("16-report-road-hazard") {
        val viewModel = androidx.compose.runtime.remember {
            ReportHazardViewModel(ApplicationProvider.getApplicationContext())
        }
        ReportHazardScreen(uiState = ReportHazardUiState(), settings = settings, viewModel = viewModel, onReturnHome = {})
    }

    @Test fun screen17Profile() = capture("17-profile") {
        ProfileScreen(
            uiState = profile, travelPrefs = prefs, onBackClick = {}, onSaveProfile = { _, _ -> },
            onOpenSavedPlaces = {}, onOpenRecentSearches = {}, onOpenTravelContext = {},
            onOpenVehiclePreferences = {}, onOpenTravelPreferences = {}, onOpenSettings = {}, onOpenHelpAbout = {}
        )
    }

    @Test fun screen18Saved() = capture("18-saved-places") {
        SavedPlacesScreen(savedDestinations = featured.take(3), onBackClick = {}, onViewDetails = {},
            onPlanRoute = {}, onRemoveSaved = {}, onBrowseExplore = {})
    }

    @Test fun screen19Recent() = capture("19-recent-searches") {
        RecentSearchesScreen(entries = listOf(recent), onBackClick = {}, onReuseEntry = {},
            onDeleteEntry = {}, onClearAll = {})
    }

    @Test fun screen20Vehicle() = capture("20-vehicle-preferences") {
        VehiclePreferencesScreen(uiState = prefs, onBackClick = {}, onVehicleClick = {},
            onClearClick = {}, onNextRoutePrefsClick = {}, onDoneClick = {})
    }

    @Test fun screen21Preferences() = capture("21-travel-preferences") {
        TravelPreferencesScreen(uiState = prefs, onBackClick = {}, onRoutePreferenceClick = {},
            onChangeVehicleClick = {}, onClearClick = {}, onDoneClick = {})
    }

    @Test fun screen22Settings() = capture("22-settings") {
        SettingsScreen(uiState = profile, onBackClick = {}, onAppearanceModeSelected = {},
            onToggleOsmTiles = {}, onToggleZoomControls = {}, onOpenVehiclePreferences = {},
            onOpenTravelPreferences = {}, onOpenOfflineData = {}, onOpenHelpAbout = {}, onRefreshPermissions = {})
    }

    @Test fun screen23Offline() = capture("23-offline-data") {
        OfflineDataScreen(uiState = profile, onBackClick = {}, onClearSavedPlaces = {},
            onClearRecentSearches = {}, onClearHazardReports = {}, onClearTileCache = {}, onRefreshStats = {})
    }

    @Test fun screen24Help() = capture("24-help-about") { HelpAboutScreen(onBackClick = {}) }
}
