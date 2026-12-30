package com.example

import android.graphics.Bitmap
import android.view.View
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.core.view.drawToBitmap
import androidx.test.core.app.ApplicationProvider
import com.example.data.model.*
import com.example.data.repository.LocalExploreRepository
import com.example.ui.emergency.*
import com.example.ui.explore.*
import com.example.ui.home.LocationSearchScreen
import com.example.ui.navigation.*
import com.example.ui.profile.*
import com.example.ui.report.*
import com.example.ui.route.*
import com.example.ui.splash.ContextRouteSplashScreen
import com.example.ui.home.HomeMapScreen
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ContextRouteTheme
import com.example.ui.travel.*
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w390dp-h844dp-mdpi")
class PortraitRenderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun renderPortraits() {
        val output = File("build/portraits").apply { mkdirs() }
        val repo = LocalExploreRepository()
        val category = ExploreCategoryType.TEMPLES_PILGRIMAGE
        val temples = repo.getDestinationsByCategory(category)
        val profile = ProfileUiState()
        val prefs = TravelPreferencesState(
            selectedPurpose = TravelPurpose.DAILY_COMMUTE,
            selectedVehicle = VehicleType.CAR,
            routePreferences = setOf(RoutePreferenceOption.BETTER_ROAD_QUALITY)
        )
        val report = ReportHazardViewModel(ApplicationProvider.getApplicationContext())
        val route = RouteAlternative(
            "1", "Fastest via Mathura Road, NH44", emptyList(), 205.0, 154,
            emptyList(), listOf("NH44"), null, null, listOf("Shortest estimated travel time"),
            emptyList(), emptyList(), listOf(RouteStep("Head right along route", "Mathura Road", 1500.0, 90.0, null)),
            DataSourceProvenance.ACTUAL_PROVIDER
        )
        val planner = RoutePlannerUiState(
            startingLocation = "India Gate & Kartavya Path",
            destinationLocation = "Taj Mahal",
            startSelection = LocationSelection("India Gate & Kartavya Path", coordinates = GeoPoint(28.6129, 77.2295)),
            destinationSelection = LocationSelection("Taj Mahal", coordinates = GeoPoint(27.1751, 78.0421)),
            routingResult = RoutingResult.Success(listOf(route), "Provider", "car")
        )
        val current = mutableIntStateOf(3)
        lateinit var root: View
        compose.setContent {
            root = LocalView.current
            ContextRouteTheme {
                Surface(Modifier.fillMaxSize()) {
                    Column {
                        val id = current.intValue
                        Box(if (id == 13) Modifier.size(186.dp, 190.dp) else Modifier.weight(1f)) {
                            key(id) {
                                CompositionLocalProvider(LocalInspectionMode provides (id in listOf(2, 8, 9, 12, 13))) {
                                    when (id) {
                                        1 -> ContextRouteSplashScreen(
                                            onSplashFinished = {}
                                        )
                                        2 -> HomeMapScreen(
                                            RoutePlannerUiState(), AppSettingsState(),
                                            onViewportChanged = { _, _ -> },
                                            onZoomIn = {},
                                            onZoomOut = {},
                                            onRecenter = {},
                                            onOpenSearch = {},
                                            onOpenProfile = {},
                                            onLocationPermissionResult = {},
                                            onRetryGps = {}
                                        )
                                        8, 9 -> RouteAlternativesScreen(
                                            planner.copy(isLoadingRoutes = id == 8), AppSettingsState(),
                                            onBackClick = {},
                                            onSelectRoute = {},
                                            onOpenRouteDetails = {},
                                            onOpenRoutePreview = {},
                                            onRetryFindRoutes = {},
                                            onEditLocations = {},
                                            onViewportChanged = { _, _ -> }
                                        )
                                        11 -> RoutePreviewScreen(
                                            planner.copy(isNetworkAvailable = false), prefs, AppSettingsState(),
                                            onBackClick = {},
                                            onEditLocations = {},
                                            onChangeRoute = {},
                                            onStartNavigation = {},
                                            onViewportChanged = { _, _ -> }
                                        )
                                        12, 13 -> LiveNavigationScreen(
                                            planner, isInPipMode = id == 13,
                                            onViewportChanged = { _, _ -> },
                                            onOpenRouteOverview = {},
                                            onSubmitQuickReport = { _, _ -> error("Unexpected report") },
                                            onOpenEmergency = {},
                                            onOpenTravelContext = {},
                                            onOpenSettings = {},
                                            onEndNavigation = {}
                                        )
                                        in 3..7 -> LocationSearchScreen(
                                            (if (id == 3) RoutePlannerUiState() else planner).copy(wizardState = RouteWizardState(step = id - 2)), prefs, AppSettingsState(),
                                            onBackClick = {},
                                            onOpenTargetSearch = {},
                                            onCloseSubmode = {},
                                            onSearchQueryChange = {},
                                            onSelectPlace = { _, _ -> },
                                            onUseCurrentGps = {},
                                            onOpenMapPicker = {},
                                            onPickerViewportChanged = { _, _ -> },
                                            onConfirmMapPicker = {},
                                            onSwapLocations = {},
                                            onFindRoutesClick = {},
                                            onOpenTravelContext = {},
                                            onOpenVehiclePrefs = {},
                                            onOpenRoutePrefs = {},
                                            onLocationPermissionResult = {}
                                        )
                                        10 -> RouteDetailsScreen(
                                            planner,
                                            onBackClick = {},
                                            onContinueToPreview = {}
                                        )
                                        15 -> ExploreHomeScreen(
                                            ExploreHomeUiState(categories = repo.getCategories(), featuredDestinations = repo.getFeaturedDestinations()),
                                            onSearchQueryChange = {},
                                            onClearSearch = {},
                                            onFeaturedDestinationClick = {},
                                            onCategoryClick = {},
                                            onRegionClick = {},
                                            onProfileClick = {}
                                        )
                                        16 -> CategoryResultsScreen(
                                            CategoryResultsUiState(category = category, isLoading = false, items = temples.map { CategoryDestinationItem(it) }),
                                            onBackClick = {},
                                            onToggleSearch = {},
                                            onSearchQueryChange = {},
                                            onToggleFamilyFriendlyQuick = {},
                                            onApplyFilters = {},
                                            onClearAllFilters = {},
                                            onToggleSaved = {},
                                            onDestinationClick = {},
                                            onLocationPermissionResult = {}
                                        )
                                        17 -> DestinationDetailsScreen(
                                            DestinationDetailsUiState(destination = repo.getAllDestinations().first { it.destinationName.contains("Taj Mahal") }),
                                            onBackClick = {},
                                            onToggleSaved = {},
                                            onPlanRouteClick = {}
                                        )
                                        18 -> NearbyPlacesScreen(
                                            NearbyPlacesUiState(isLoading = false),
                                            onBackClick = {},
                                            onLocationPermissionResult = {},
                                            onSelectManualCity = {},
                                            onUseDeviceLocation = {},
                                            onSelectCategory = {},
                                            onPlanRouteClick = {},
                                            onOpenDestinationDetails = {}
                                        )
                                        19 -> ReportHazardScreen(
                                            ReportHazardUiState(), AppSettingsState(), report,
                                            onReturnHome = {}
                                        )
                                        20 -> EmergencyAssistanceScreen(
                                            EmergencyUiState(),
                                            onBackClick = {},
                                            onOpenNearbyEmergencyFacilities = {},
                                            onSavePersonalContact = { _, _ -> },
                                            onRefreshLocation = {},
                                            onPlanDirections = {},
                                            onFeedback = {}
                                        )
                                        21 -> NearbyEmergencyFacilitiesScreen(
                                            EmergencyUiState(),
                                            onBackClick = {},
                                            onSelectTypeFilter = {},
                                            onSelectManualCity = {},
                                            onRefreshLocation = {},
                                            onPlanDirections = {},
                                            onFeedback = {}
                                        )
                                        22 -> ProfileScreen(
                                            profile, prefs,
                                            onBackClick = {},
                                            onSaveProfile = { _, _ -> },
                                            onOpenSavedPlaces = {},
                                            onOpenRecentSearches = {},
                                            onOpenTravelContext = {},
                                            onOpenVehiclePreferences = {},
                                            onOpenTravelPreferences = {},
                                            onOpenSettings = {},
                                            onOpenHelpAbout = {}
                                        )
                                        23 -> SavedPlacesScreen(
                                            temples.take(1),
                                            onBackClick = {},
                                            onViewDetails = {},
                                            onPlanRoute = {},
                                            onRemoveSaved = {},
                                            onBrowseExplore = {}
                                        )
                                        24 -> RecentSearchesScreen(
                                            listOf(RecentSearchEntry("1", SearchEntryKind.DESTINATION, "Taj Mahal", "Agra, Uttar Pradesh", null, null, timestampMillis = System.currentTimeMillis())),
                                            onBackClick = {},
                                            onReuseEntry = {},
                                            onDeleteEntry = {},
                                            onClearAll = {}
                                        )
                                        25 -> TravelContextScreen(
                                            prefs,
                                            onBackClick = {},
                                            onPurposeClick = {},
                                            onTravellingWithClick = {},
                                            onAssistanceClick = {},
                                            onClearClick = {},
                                            onNextVehicleClick = {},
                                            onDoneClick = {}
                                        )
                                        26 -> VehiclePreferencesScreen(
                                            prefs,
                                            onBackClick = {},
                                            onVehicleClick = {},
                                            onClearClick = {},
                                            onNextRoutePrefsClick = {},
                                            onDoneClick = {}
                                        )
                                        27 -> TravelPreferencesScreen(
                                            prefs,
                                            onBackClick = {},
                                            onRoutePreferenceClick = {},
                                            onChangeVehicleClick = {},
                                            onClearClick = {},
                                            onDoneClick = {}
                                        )
                                        28 -> SettingsScreen(
                                            profile,
                                            onBackClick = {},
                                            onAppearanceModeSelected = {},
                                            onToggleOsmTiles = {},
                                            onToggleZoomControls = {},
                                            onOpenVehiclePreferences = {},
                                            onOpenTravelPreferences = {},
                                            onOpenOfflineData = {},
                                            onOpenHelpAbout = {},
                                            onRefreshPermissions = {}
                                        )
                                        29 -> OfflineDataScreen(
                                            profile,
                                            onBackClick = {},
                                            onClearSavedPlaces = {},
                                            onClearRecentSearches = {},
                                            onClearHazardReports = {},
                                            onClearTileCache = {},
                                            onRefreshStats = {}
                                        )
                                        30 -> HelpAboutScreen(
                                            onBackClick = {}
                                        )

                                        else -> error("Unsupported portrait")
                                    }
                                }
                            }
                        }
                        if (id == 2 || id == 15 || id == 19) {
                            ContextRouteBottomBar(when (id) { 2 -> BottomNavTab.HOME; 15 -> BottomNavTab.EXPLORE; else -> BottomNavTab.REPORT }, {})
                        }
                        if (id !in listOf(1, 12, 13)) TeamAtsFooterBar()
                    }
                }
            }
        }
        for (id in (3..7) + 10 + (15..30) + listOf(1, 2, 8, 9, 11, 12, 13)) {
            compose.runOnIdle { current.intValue = id }
            compose.waitForIdle()
            compose.runOnIdle {
                File(output, "$id.png").outputStream().use {
                    check(root.drawToBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
                }
            }
        }
    }
}
