package com.example.ui.navigation

import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.widthIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.Surface
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.animateColorAsState
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import com.example.navigation.NavigationForegroundService
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Report
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Report
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.data.model.ExploreCategoryType
import com.example.ui.emergency.EmergencyAssistanceScreen
import com.example.ui.emergency.EmergencyViewModel
import com.example.ui.emergency.NearbyEmergencyFacilitiesScreen
import com.example.ui.explore.CategoryResultsScreen
import com.example.ui.explore.CategoryResultsViewModel
import com.example.ui.explore.DestinationDetailsScreen
import com.example.ui.explore.DestinationDetailsViewModel
import com.example.ui.explore.ExploreHomeScreen
import com.example.ui.explore.ExploreHomeViewModel
import com.example.ui.explore.NearbyPlacesScreen
import com.example.ui.explore.NearbyPlacesViewModel
import com.example.ui.home.HomeMapScreen
import com.example.ui.home.LocationSearchScreen
import com.example.ui.profile.HelpAboutScreen
import com.example.ui.profile.OfflineDataScreen
import com.example.ui.profile.ProfileScreen
import com.example.ui.profile.ProfileViewModel
import com.example.ui.profile.RecentSearchesScreen
import com.example.ui.profile.SavedPlacesScreen
import com.example.ui.profile.SettingsScreen
import com.example.ui.report.ReportHazardScreen
import com.example.ui.report.ReportHazardViewModel
import com.example.ui.route.LiveNavigationScreen
import com.example.ui.route.NavigationAssistanceScreen
import com.example.ui.route.RouteAlternativesScreen
import com.example.ui.route.RouteDetailsScreen
import com.example.ui.route.RoutePreviewScreen
import com.example.ui.travel.TravelContextScreen
import com.example.ui.travel.TravelPreferencesScreen
import com.example.ui.travel.TravelPreferencesViewModel
import com.example.ui.travel.VehiclePreferencesScreen
import kotlinx.coroutines.launch

object HomeRoutes {
    const val HOME_MAP = "home_map"                                 // Screen 01
    const val LOCATION_SEARCH = "location_search"                   // Screen 02
    const val SELECT_DESTINATION = "select_destination"             // Screen 03
    const val TRAVEL_CONTEXT = "travel_context"                     // Screen 04
    const val ROUTE_ALTERNATIVES = "route_alternatives"             // Screen 05
    const val ROUTE_DETAILS = "route_details"                       // Screen 06
    const val ROUTE_PREVIEW = "route_preview"                       // Screen 07
    const val LIVE_NAVIGATION = "live_navigation"                   // Screen 08
    const val NAVIGATION_ASSISTANCE = "navigation_assistance"       // Screen 09
    const val EMERGENCY_ASSISTANCE = "emergency_assistance"         // Screen 10
    const val NEARBY_EMERGENCY_FACILITIES = "nearby_emergency"      // Screen 11
    const val PROFILE = "profile"                                   // Screen 17
    const val SAVED_PLACES = "saved_places"                         // Screen 18
    const val RECENT_SEARCHES = "recent_searches"                   // Screen 19
    const val VEHICLE_PREFERENCES = "vehicle_prefs"                 // Screen 20
    const val TRAVEL_PREFERENCES = "travel_prefs"                   // Screen 21
    const val SETTINGS = "settings"                                 // Screen 22
    const val OFFLINE_DATA = "offline_data"                         // Screen 23
    const val HELP_ABOUT = "help_about"                             // Screen 24
}

object ExploreRoutes {
    const val EXPLORE_HOME = "explore_home"                         // Screen 12
    const val CATEGORY_RESULTS = "category_results/{categoryId}"    // Screen 13
    const val DESTINATION_DETAILS = "destination_details/{destinationId}" // Screen 14
    const val NEARBY_PLACES = "nearby_places"                       // Screen 15

    fun categoryResults(categoryId: String): String = "category_results/$categoryId"
    fun destinationDetails(destinationId: String): String = "destination_details/$destinationId"
}

enum class BottomNavTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "bottom_nav_home"
    ),
    EXPLORE(
        labelRes = R.string.nav_explore,
        selectedIcon = Icons.Filled.Explore,
        unselectedIcon = Icons.Outlined.Explore,
        testTag = "bottom_nav_explore"
    ),
    REPORT(
        labelRes = R.string.nav_report,
        selectedIcon = Icons.Filled.Report,
        unselectedIcon = Icons.Outlined.Report,
        testTag = "bottom_nav_report"
    )
}

@Composable
fun ContextRouteApp(
    exploreViewModel: ExploreHomeViewModel = viewModel(),
    routePlannerViewModel: RoutePlannerViewModel = viewModel(),
    travelPreferencesViewModel: TravelPreferencesViewModel = viewModel(),
    profileViewModel: ProfileViewModel = viewModel(),
    emergencyViewModel: EmergencyViewModel = viewModel(),
    reportHazardViewModel: ReportHazardViewModel = viewModel(),
    onNavigatingChanged: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val activity = context as? ComponentActivity
    var isInPipMode by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && activity != null) {
                activity.isInPictureInPictureMode
            } else false
        )
    }

    DisposableEffect(activity) {
        if (activity == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return@DisposableEffect onDispose {}
        }
        val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
            isInPipMode = info.isInPictureInPictureMode
        }
        activity.addOnPictureInPictureModeChangedListener(listener)
        onDispose {
            activity.removeOnPictureInPictureModeChangedListener(listener)
        }
    }

    LaunchedEffect(context) {
        routePlannerViewModel.attachContext(context)
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START, Lifecycle.Event.ON_RESUME -> {
                    routePlannerViewModel.startTrafficRefreshLoop()
                }
                Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_PAUSE -> {
                    routePlannerViewModel.pauseTrafficRefreshLoop()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            routePlannerViewModel.pauseTrafficRefreshLoop()
        }
    }

    DisposableEffect(context) {
        val receiver = object : android.content.BroadcastReceiver() {
            override fun onReceive(ctx: android.content.Context?, intent: android.content.Intent?) {
                routePlannerViewModel.endNavigationSession()
            }
        }
        val filter = android.content.IntentFilter(NavigationForegroundService.ACTION_SESSION_EXIT_REQUESTED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(receiver, filter, android.content.Context.RECEIVER_NOT_EXPORTED)
        } else {
            androidx.core.content.ContextCompat.registerReceiver(
                context,
                receiver,
                filter,
                androidx.core.content.ContextCompat.RECEIVER_NOT_EXPORTED
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    var activeTab by rememberSaveable { mutableStateOf(BottomNavTab.HOME) }
    var pendingHomeRoute by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExploreRoute by rememberSaveable { mutableStateOf<String?>(null) }

    val homeNavController = rememberNavController()
    val exploreNavController = rememberNavController()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        routePlannerViewModel.startNavigationSession()
        homeNavController.navigate(HomeRoutes.LIVE_NAVIGATION)
    }

    val startNavigationWithPermissionCheck = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            routePlannerViewModel.startNavigationSession()
            homeNavController.navigate(HomeRoutes.LIVE_NAVIGATION)
        }
    }

    val exploreUiState by exploreViewModel.uiState.collectAsStateWithLifecycle()
    val routePlannerUiState by routePlannerViewModel.uiState.collectAsStateWithLifecycle()
    val travelPrefsState by travelPreferencesViewModel.uiState.collectAsStateWithLifecycle()
    val profileUiState by profileViewModel.uiState.collectAsStateWithLifecycle()
    val emergencyUiState by emergencyViewModel.uiState.collectAsStateWithLifecycle()
    val reportUiState by reportHazardViewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(routePlannerUiState.isNavigating) {
        onNavigatingChanged(routePlannerUiState.isNavigating)
    }

    val homeBackStackEntry by homeNavController.currentBackStackEntryAsState()
    val currentHomeRoute = homeBackStackEntry?.destination?.route
    val exploreBackStackEntry by exploreNavController.currentBackStackEntryAsState()
    val currentExploreRoute = exploreBackStackEntry?.destination?.route
    val showBottomBar = !isInPipMode && when (activeTab) {
        BottomNavTab.HOME -> currentHomeRoute == HomeRoutes.HOME_MAP
        BottomNavTab.EXPLORE -> currentExploreRoute == ExploreRoutes.EXPLORE_HOME
        BottomNavTab.REPORT -> true
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    fun showFeedback(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = activeTab != BottomNavTab.HOME || currentHomeRoute != HomeRoutes.HOME_MAP) {
        if (activeTab == BottomNavTab.EXPLORE) {
            if (currentExploreRoute != ExploreRoutes.EXPLORE_HOME) {
                exploreNavController.popBackStack()
            } else {
                activeTab = BottomNavTab.HOME
            }
        } else if (activeTab == BottomNavTab.HOME) {
            if (currentHomeRoute != HomeRoutes.HOME_MAP) {
                homeNavController.popBackStack()
            }
        } else {
            activeTab = BottomNavTab.HOME
        }
    }

    val floatingOverMap = showBottomBar && activeTab == BottomNavTab.HOME && currentHomeRoute == HomeRoutes.HOME_MAP
    val floatingRoot = showBottomBar && (floatingOverMap || activeTab == BottomNavTab.EXPLORE || activeTab == BottomNavTab.REPORT)
    val systemBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.statusBars,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
            if (activeTab != BottomNavTab.HOME || currentHomeRoute != HomeRoutes.LIVE_NAVIGATION) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(if (floatingRoot) Color.Transparent else MaterialTheme.colorScheme.background)
                ) {
                    if (showBottomBar) {
                        ContextRouteBottomBar(
                            activeTab = activeTab,
                            onTabSelected = { selectedTab ->
                                if (selectedTab == BottomNavTab.EXPLORE && activeTab == BottomNavTab.EXPLORE) {
                                    exploreNavController.popBackStack(
                                        route = ExploreRoutes.EXPLORE_HOME,
                                        inclusive = false
                                    )
                                } else if (selectedTab == BottomNavTab.HOME && activeTab == BottomNavTab.HOME) {
                                    homeNavController.popBackStack(
                                        route = HomeRoutes.HOME_MAP,
                                        inclusive = false
                                    )
                                }
                                activeTab = selectedTab
                            }
                        )
                    }
                    if (floatingRoot) {
                        Text("Made by Team ATS",
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                                .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.86f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(systemBottom))
                    } else {
                        TeamAtsFooterBar()
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .then(if (floatingRoot) Modifier.padding(top = innerPadding.calculateTopPadding()) else Modifier.padding(innerPadding))
                .consumeWindowInsets(innerPadding)
        ) {
            when (activeTab) {
                BottomNavTab.HOME -> {
                    LaunchedEffect(pendingHomeRoute) {
                        val route = pendingHomeRoute
                        if (route != null) {
                            pendingHomeRoute = null
                            homeNavController.popBackStack(
                                route = HomeRoutes.HOME_MAP,
                                inclusive = false
                            )
                            homeNavController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    }

                    NavHost(
                        navController = homeNavController,
                        startDestination = HomeRoutes.HOME_MAP,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Screen 01 – Home / Interactive Map
                        composable(HomeRoutes.HOME_MAP) {
                            HomeMapScreen(
                                uiState = routePlannerUiState,
                                settings = profileUiState.settings,
                                userProfile = profileUiState.userProfile,
                                bottomOverlayPadding = if (floatingOverMap) innerPadding.calculateBottomPadding() else 0.dp,
                                onViewportChanged = routePlannerViewModel::onMapViewportChanged,
                                onZoomIn = routePlannerViewModel::zoomIn,
                                onZoomOut = routePlannerViewModel::zoomOut,
                                onRecenter = routePlannerViewModel::recenterMap,
                                onOpenSearch = {
                                    routePlannerViewModel.resetWizardToStep1()
                                    homeNavController.navigate(HomeRoutes.LOCATION_SEARCH) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenProfile = {
                                    homeNavController.navigate(HomeRoutes.PROFILE) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenEmergency = {
                                    homeNavController.navigate(HomeRoutes.EMERGENCY_ASSISTANCE) {
                                        launchSingleTop = true
                                    }
                                },
                                onLocationPermissionResult = routePlannerViewModel::onLocationPermissionResult,
                                onRetryGps = {
                                    routePlannerViewModel.refreshUserGpsLocation(
                                        centerMapIfIdle = true,
                                        setAsStartIfUnset = true
                                    )
                                }
                            )
                        }

                        // Screen 02 – Combined Location Search (+ Map Picker)
                        composable(HomeRoutes.LOCATION_SEARCH) {
                            LocationSearchScreen(
                                uiState = routePlannerUiState,
                                travelPrefs = travelPrefsState,
                                settings = profileUiState.settings,
                                onBackClick = { homeNavController.popBackStack() },
                                onOpenTargetSearch = routePlannerViewModel::openLocationSearch,
                                onCloseSubmode = routePlannerViewModel::closeLocationSearchSubmode,
                                onSearchQueryChange = routePlannerViewModel::onLocationSearchQueryChange,
                                onSelectPlace = routePlannerViewModel::selectGeocodedPlace,
                                onUseCurrentGps = {
                                    routePlannerViewModel.useCurrentGpsForStartingLocation()
                                },
                                onOpenMapPicker = routePlannerViewModel::openMapPicker,
                                onPickerViewportChanged = routePlannerViewModel::onMapPickerViewportChanged,
                                onConfirmMapPicker = routePlannerViewModel::confirmMapPickerSelection,
                                onSelectNearbyPoi = routePlannerViewModel::selectPickerNearbyPoi,
                                onSwapLocations = routePlannerViewModel::onSwapLocations,
                                onFindRoutesClick = {
                                    val prefs = routePlannerUiState.wizardState.toTravelPreferencesState()
                                    routePlannerViewModel.findRoutes(prefs)
                                    homeNavController.navigate(HomeRoutes.ROUTE_ALTERNATIVES)
                                },
                                onOpenTravelContext = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_CONTEXT)
                                },
                                onOpenVehiclePrefs = {
                                    homeNavController.navigate(HomeRoutes.VEHICLE_PREFERENCES)
                                },
                                onOpenRoutePrefs = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_PREFERENCES)
                                },
                                onLocationPermissionResult = routePlannerViewModel::onLocationPermissionResult,
                                onSelectCategoryNearby = routePlannerViewModel::searchCategoryNearby,
                                onWizardStepChange = routePlannerViewModel::setWizardStep,
                                onSelectWizardContext = routePlannerViewModel::selectWizardContext,
                                onSelectWizardVehicle = routePlannerViewModel::selectWizardVehicle,
                                onToggleWizardRoadPreference = routePlannerViewModel::toggleWizardRoadPreference,
                                onToggleWizardRoutePriority = routePlannerViewModel::toggleWizardRoutePriority,
                                recentSearches = profileUiState.recentSearches
                            )
                        }

                        // Screen 03 – Select Destination
                        composable(HomeRoutes.SELECT_DESTINATION) {
                            LocationSearchScreen(
                                uiState = routePlannerUiState,
                                travelPrefs = travelPrefsState,
                                settings = profileUiState.settings,
                                onBackClick = { homeNavController.popBackStack() },
                                onOpenTargetSearch = routePlannerViewModel::openLocationSearch,
                                onCloseSubmode = routePlannerViewModel::closeLocationSearchSubmode,
                                onSearchQueryChange = routePlannerViewModel::onLocationSearchQueryChange,
                                onSelectPlace = routePlannerViewModel::selectGeocodedPlace,
                                onUseCurrentGps = {},
                                onOpenMapPicker = routePlannerViewModel::openMapPicker,
                                onPickerViewportChanged = routePlannerViewModel::onMapPickerViewportChanged,
                                onConfirmMapPicker = routePlannerViewModel::confirmMapPickerSelection,
                                onSwapLocations = routePlannerViewModel::onSwapLocations,
                                onFindRoutesClick = {},
                                onOpenTravelContext = {},
                                onOpenVehiclePrefs = {},
                                onOpenRoutePrefs = {},
                                onLocationPermissionResult = routePlannerViewModel::onLocationPermissionResult,
                                onSelectCategoryNearby = routePlannerViewModel::searchCategoryNearby,
                                isDestinationOnlyMode = true,
                                recentSearches = profileUiState.recentSearches
                            )
                        }

                        // Screen 04 – Travel Context (Preserved)
                        composable(HomeRoutes.TRAVEL_CONTEXT) {
                            TravelContextScreen(
                                uiState = travelPrefsState,
                                onBackClick = { homeNavController.popBackStack() },
                                onPurposeClick = travelPreferencesViewModel::onTogglePurpose,
                                onTravellingWithClick = travelPreferencesViewModel::onToggleTravellingWith,
                                onAssistanceClick = travelPreferencesViewModel::onToggleAssistance,
                                onClearClick = travelPreferencesViewModel::onClearTravelContext,
                                onNextVehicleClick = {
                                    homeNavController.navigate(HomeRoutes.VEHICLE_PREFERENCES)
                                },
                                onDoneClick = { homeNavController.popBackStack() },
                                routeHazards = routePlannerUiState.selectedRoute?.nearbyHazards.orEmpty()
                            )
                        }

                        // Screen 05 – Route Alternatives
                        composable(HomeRoutes.ROUTE_ALTERNATIVES) {
                            RouteAlternativesScreen(
                                uiState = routePlannerUiState,
                                settings = profileUiState.settings,
                                onBackClick = { homeNavController.popBackStack() },
                                onSelectRoute = routePlannerViewModel::selectRouteAlternative,
                                onOpenRouteDetails = { idx ->
                                    routePlannerViewModel.selectRouteAlternative(idx)
                                    homeNavController.navigate(HomeRoutes.ROUTE_DETAILS)
                                },
                                onOpenRoutePreview = { idx ->
                                    routePlannerViewModel.selectRouteAlternative(idx)
                                    homeNavController.navigate(HomeRoutes.ROUTE_PREVIEW)
                                },
                                onRetryFindRoutes = {
                                    routePlannerViewModel.findRoutes(travelPrefsState, forceRefresh = true)
                                },
                                onEditLocations = {
                                    homeNavController.popBackStack(
                                        route = HomeRoutes.LOCATION_SEARCH,
                                        inclusive = false
                                    )
                                },
                                onViewportChanged = routePlannerViewModel::onMapViewportChanged
                            )
                        }

                        // Screen 06 – Route Details
                        composable(HomeRoutes.ROUTE_DETAILS) {
                            RouteDetailsScreen(
                                uiState = routePlannerUiState,
                                onBackClick = { homeNavController.popBackStack() },
                                onContinueToPreview = {
                                    homeNavController.navigate(HomeRoutes.ROUTE_PREVIEW)
                                }
                            )
                        }

                        // Screen 07 – Route Preview
                        composable(HomeRoutes.ROUTE_PREVIEW) {
                            RoutePreviewScreen(
                                uiState = routePlannerUiState,
                                travelPrefs = travelPrefsState,
                                settings = profileUiState.settings,
                                onBackClick = { homeNavController.popBackStack() },
                                onEditLocations = {
                                    homeNavController.popBackStack(
                                        route = HomeRoutes.LOCATION_SEARCH,
                                        inclusive = false
                                    )
                                },
                                onChangeRoute = {
                                    homeNavController.popBackStack(
                                        route = HomeRoutes.ROUTE_ALTERNATIVES,
                                        inclusive = false
                                    )
                                },
                                onStartNavigation = startNavigationWithPermissionCheck,
                                onViewportChanged = routePlannerViewModel::onMapViewportChanged
                            )
                        }

                        // Screen 08 – Live Navigation
                        composable(HomeRoutes.LIVE_NAVIGATION) {
                            LiveNavigationScreen(
                                uiState = routePlannerUiState,
                                onViewportChanged = routePlannerViewModel::onMapViewportChanged,
                                onOpenRouteOverview = {
                                    homeNavController.navigate(HomeRoutes.ROUTE_DETAILS)
                                },
                                onSubmitQuickReport = { category, point ->
                                    reportHazardViewModel.submitQuickReport(
                                        category.hazardCategory,
                                        point
                                    )
                                },
                                onOpenEmergency = {
                                    homeNavController.navigate(HomeRoutes.EMERGENCY_ASSISTANCE)
                                },
                                onOpenTravelContext = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_CONTEXT)
                                },
                                onOpenSettings = {
                                    homeNavController.navigate(HomeRoutes.SETTINGS)
                                },
                                onEndNavigation = {
                                    routePlannerViewModel.endNavigationSession()
                                    homeNavController.popBackStack(
                                        route = HomeRoutes.HOME_MAP,
                                        inclusive = false
                                    )
                                },
                                isInPipMode = isInPipMode
                            )
                        }

                        // Screen 09 – Navigation Assistance
                        composable(HomeRoutes.NAVIGATION_ASSISTANCE) {
                            NavigationAssistanceScreen(
                                onBackClick = { homeNavController.popBackStack() },
                                onNearbyFacilitiesClick = {
                                    pendingExploreRoute = ExploreRoutes.NEARBY_PLACES
                                    activeTab = BottomNavTab.EXPLORE
                                },
                                onReportHazardClick = {
                                    activeTab = BottomNavTab.REPORT
                                },
                                onEmergencyAssistanceClick = {
                                    homeNavController.navigate(HomeRoutes.EMERGENCY_ASSISTANCE)
                                },
                                onRouteOverviewClick = {
                                    homeNavController.navigate(HomeRoutes.ROUTE_DETAILS)
                                }
                            )
                        }

                        // Screen 10 – Emergency Assistance
                        composable(HomeRoutes.EMERGENCY_ASSISTANCE) {
                            EmergencyAssistanceScreen(
                                uiState = emergencyUiState,
                                onBackClick = { homeNavController.popBackStack() },
                                onOpenNearbyEmergencyFacilities = {
                                    homeNavController.navigate(HomeRoutes.NEARBY_EMERGENCY_FACILITIES)
                                },
                                onSavePersonalContact = emergencyViewModel::saveEmergencyContact,
                                onRefreshLocation = emergencyViewModel::refreshLocation,
                                onPlanDirections = { facility ->
                                    routePlannerViewModel.planRouteToEmergencyFacility(facility)
                                    val prefs = travelPrefsState
                                    routePlannerViewModel.findRoutes(prefs)
                                    homeNavController.navigate(HomeRoutes.ROUTE_ALTERNATIVES)
                                },
                                onFeedback = ::showFeedback
                            )
                        }

                        // Screen 11 – Nearby Emergency Facilities
                        composable(HomeRoutes.NEARBY_EMERGENCY_FACILITIES) {
                            NearbyEmergencyFacilitiesScreen(
                                uiState = emergencyUiState,
                                onBackClick = { homeNavController.popBackStack() },
                                onSelectTypeFilter = emergencyViewModel::selectTypeFilter,
                                onSelectManualCity = emergencyViewModel::selectManualCity,
                                onRefreshLocation = emergencyViewModel::refreshLocation,
                                onPlanDirections = { facility ->
                                    routePlannerViewModel.planRouteToEmergencyFacility(facility)
                                    homeNavController.navigate(HomeRoutes.LOCATION_SEARCH) {
                                        launchSingleTop = true
                                    }
                                },
                                onFeedback = ::showFeedback
                            )
                        }

                        // Screen 17 – Profile
                        composable(HomeRoutes.PROFILE) {
                            ProfileScreen(
                                uiState = profileUiState,
                                travelPrefs = travelPrefsState,
                                onBackClick = { homeNavController.popBackStack() },
                                onSaveProfile = profileViewModel::saveDisplayNameAndAvatar,
                                onSaveProfilePhoto = profileViewModel::saveProfileWithPhoto,
                                onOpenSavedPlaces = {
                                    homeNavController.navigate(HomeRoutes.SAVED_PLACES)
                                },
                                onOpenRecentSearches = {
                                    homeNavController.navigate(HomeRoutes.RECENT_SEARCHES)
                                },
                                onOpenTravelContext = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_CONTEXT)
                                },
                                onOpenVehiclePreferences = {
                                    homeNavController.navigate(HomeRoutes.VEHICLE_PREFERENCES)
                                },
                                onOpenTravelPreferences = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_PREFERENCES)
                                },
                                onOpenSettings = {
                                    homeNavController.navigate(HomeRoutes.SETTINGS)
                                },
                                onOpenHelpAbout = {
                                    homeNavController.navigate(HomeRoutes.HELP_ABOUT)
                                }
                            )
                        }

                        // Screen 18 – Saved Places
                        composable(HomeRoutes.SAVED_PLACES) {
                            SavedPlacesScreen(
                                savedDestinations = profileUiState.savedDestinations,
                                onBackClick = { homeNavController.popBackStack() },
                                onViewDetails = { dest ->
                                    pendingExploreRoute = ExploreRoutes.destinationDetails(dest.destinationId)
                                    activeTab = BottomNavTab.EXPLORE
                                },
                                onPlanRoute = { dest ->
                                    routePlannerViewModel.planRouteToDestination(dest)
                                    homeNavController.navigate(HomeRoutes.LOCATION_SEARCH) {
                                        launchSingleTop = true
                                    }
                                },
                                onRemoveSaved = profileViewModel::toggleSavedDestination,
                                onBrowseExplore = {
                                    activeTab = BottomNavTab.EXPLORE
                                }
                            )
                        }

                        // Screen 19 – Recent Searches
                        composable(HomeRoutes.RECENT_SEARCHES) {
                            RecentSearchesScreen(
                                entries = profileUiState.recentSearches,
                                onBackClick = { homeNavController.popBackStack() },
                                onReuseEntry = { entry ->
                                    routePlannerViewModel.reuseRecentSearch(entry)
                                    homeNavController.navigate(HomeRoutes.LOCATION_SEARCH) {
                                        launchSingleTop = true
                                    }
                                },
                                onDeleteEntry = profileViewModel::removeRecentSearch,
                                onClearAll = profileViewModel::clearRecentSearches
                            )
                        }

                        // Screen 20 – Vehicle Preferences (Preserved)
                        composable(HomeRoutes.VEHICLE_PREFERENCES) {
                            VehiclePreferencesScreen(
                                uiState = travelPrefsState,
                                onBackClick = { homeNavController.popBackStack() },
                                onVehicleClick = travelPreferencesViewModel::onToggleVehicle,
                                onClearClick = travelPreferencesViewModel::onClearVehiclePreference,
                                onNextRoutePrefsClick = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_PREFERENCES)
                                },
                                onDoneClick = { homeNavController.popBackStack() }
                            )
                        }

                        // Screen 21 – Travel Preferences (Preserved)
                        composable(HomeRoutes.TRAVEL_PREFERENCES) {
                            TravelPreferencesScreen(
                                uiState = travelPrefsState,
                                onBackClick = { homeNavController.popBackStack() },
                                onRoutePreferenceClick = travelPreferencesViewModel::onToggleRoutePreference,
                                onChangeVehicleClick = {
                                    homeNavController.navigate(HomeRoutes.VEHICLE_PREFERENCES)
                                },
                                onClearClick = travelPreferencesViewModel::onClearRoutePreferences,
                                onDoneClick = { homeNavController.popBackStack() }
                            )
                        }

                        // Screen 22 – Settings
                        composable(HomeRoutes.SETTINGS) {
                            SettingsScreen(
                                uiState = profileUiState,
                                onBackClick = { homeNavController.popBackStack() },
                                onAppearanceModeSelected = profileViewModel::setAppearanceMode,
                                onToggleOsmTiles = profileViewModel::setShowOsmTiles,
                                onToggleZoomControls = profileViewModel::setShowMapZoomControls,
                                onOpenVehiclePreferences = {
                                    homeNavController.navigate(HomeRoutes.VEHICLE_PREFERENCES)
                                },
                                onOpenTravelPreferences = {
                                    homeNavController.navigate(HomeRoutes.TRAVEL_PREFERENCES)
                                },
                                onOpenOfflineData = {
                                    homeNavController.navigate(HomeRoutes.OFFLINE_DATA)
                                },
                                onOpenHelpAbout = {
                                    homeNavController.navigate(HomeRoutes.HELP_ABOUT)
                                },
                                onRefreshPermissions = profileViewModel::refreshStorageAndPermissions
                            )
                        }

                        // Screen 23 – Offline & Data Management
                        composable(HomeRoutes.OFFLINE_DATA) {
                            OfflineDataScreen(
                                uiState = profileUiState,
                                onBackClick = { homeNavController.popBackStack() },
                                onClearSavedPlaces = profileViewModel::clearSavedDestinations,
                                onClearRecentSearches = profileViewModel::clearRecentSearches,
                                onClearHazardReports = profileViewModel::clearHazardReports,
                                onClearTileCache = profileViewModel::clearOsmTileCache,
                                onRefreshStats = profileViewModel::refreshStorageAndPermissions
                            )
                        }

                        // Screen 24 – Help & About
                        composable(HomeRoutes.HELP_ABOUT) {
                            HelpAboutScreen(
                                onBackClick = { homeNavController.popBackStack() }
                            )
                        }
                    }
                }

                BottomNavTab.EXPLORE -> {
                    LaunchedEffect(pendingExploreRoute) {
                        val route = pendingExploreRoute
                        if (route != null) {
                            pendingExploreRoute = null
                            exploreNavController.navigate(route) {
                                launchSingleTop = true
                            }
                        }
                    }

                    NavHost(
                        navController = exploreNavController,
                        startDestination = ExploreRoutes.EXPLORE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Screen 12 – Explore Home (Preserved)
                        composable(ExploreRoutes.EXPLORE_HOME) {
                            ExploreHomeScreen(
                                uiState = exploreUiState,
                                bottomOverlayPadding = if (floatingRoot) innerPadding.calculateBottomPadding() else 0.dp,
                                userProfile = profileUiState.userProfile,
                                onSearchQueryChange = exploreViewModel::onSearchQueryChange,
                                onClearSearch = exploreViewModel::onClearSearch,
                                onFeaturedDestinationClick = { destination ->
                                    exploreNavController.navigate(
                                        ExploreRoutes.destinationDetails(destination.destinationId)
                                    )
                                },
                                onCategoryClick = { category ->
                                    if (category == ExploreCategoryType.NEARBY_PLACES) {
                                        exploreNavController.navigate(ExploreRoutes.NEARBY_PLACES)
                                    } else {
                                        exploreNavController.navigate(
                                            ExploreRoutes.categoryResults(category.id)
                                        )
                                    }
                                },
                                onRegionClick = { region ->
                                    exploreViewModel.onRegionQuickFilter(region)
                                },
                                onProfileClick = {
                                    // Fixed Defect #1: Opens actual Profile screen (Screen 17)
                                    pendingHomeRoute = HomeRoutes.PROFILE
                                    activeTab = BottomNavTab.HOME
                                }
                            )
                        }

                        // Screen 13 – Category Results (Preserved)
                        composable(
                            route = ExploreRoutes.CATEGORY_RESULTS,
                            arguments = listOf(
                                navArgument("categoryId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val categoryId = backStackEntry.arguments?.getString("categoryId").orEmpty()
                            val categoryViewModel: CategoryResultsViewModel = viewModel(
                                key = "category_$categoryId",
                                factory = CategoryResultsViewModel.provideFactory(
                                    categoryId = categoryId,
                                    context = context
                                )
                            )
                            val categoryUiState by categoryViewModel.uiState.collectAsStateWithLifecycle()

                            CategoryResultsScreen(
                                uiState = categoryUiState,
                                onBackClick = { exploreNavController.popBackStack() },
                                onToggleSearch = categoryViewModel::onToggleSearch,
                                onSearchQueryChange = categoryViewModel::onSearchQueryChange,
                                onToggleFamilyFriendlyQuick = categoryViewModel::onToggleFamilyFriendlyQuick,
                                onApplyFilters = categoryViewModel::onApplyFilters,
                                onClearAllFilters = categoryViewModel::onClearAllFilters,
                                onToggleSaved = categoryViewModel::onToggleSaved,
                                onDestinationClick = { destination ->
                                    exploreNavController.navigate(
                                        ExploreRoutes.destinationDetails(destination.destinationId)
                                    )
                                },
                                onLocationPermissionResult = categoryViewModel::refreshLocationAndLoad
                            )
                        }

                        // Screen 14 – Destination Details (Preserved)
                        composable(
                            route = ExploreRoutes.DESTINATION_DETAILS,
                            arguments = listOf(
                                navArgument("destinationId") { type = NavType.StringType }
                            )
                        ) { backStackEntry ->
                            val destinationId = backStackEntry.arguments?.getString("destinationId").orEmpty()
                            val detailsViewModel: DestinationDetailsViewModel = viewModel(
                                key = "details_$destinationId",
                                factory = DestinationDetailsViewModel.provideFactory(
                                    destinationId = destinationId,
                                    context = context
                                )
                            )
                            val detailsUiState by detailsViewModel.uiState.collectAsStateWithLifecycle()

                            DestinationDetailsScreen(
                                uiState = detailsUiState,
                                onBackClick = { exploreNavController.popBackStack() },
                                onToggleSaved = detailsViewModel::onToggleSaved,
                                onPlanRouteClick = { destination ->
                                    routePlannerViewModel.planRouteToDestination(destination)
                                    pendingHomeRoute = HomeRoutes.LOCATION_SEARCH
                                    activeTab = BottomNavTab.HOME
                                }
                            )
                        }

                        // Screen 15 – Nearby Places (Preserved)
                        composable(ExploreRoutes.NEARBY_PLACES) {
                            val nearbyViewModel: NearbyPlacesViewModel = viewModel(
                                factory = NearbyPlacesViewModel.provideFactory(context)
                            )
                            val nearbyUiState by nearbyViewModel.uiState.collectAsStateWithLifecycle()

                            NearbyPlacesScreen(
                                uiState = nearbyUiState,
                                onBackClick = { exploreNavController.popBackStack() },
                                onLocationPermissionResult = nearbyViewModel::refreshDeviceLocation,
                                onSelectManualCity = nearbyViewModel::onSelectManualCity,
                                onUseDeviceLocation = nearbyViewModel::onUseDeviceLocation,
                                onSelectCategory = nearbyViewModel::onSelectCategory,
                                onPlanRouteClick = { place ->
                                    routePlannerViewModel.planRouteToNearbyPlace(place)
                                    pendingHomeRoute = HomeRoutes.LOCATION_SEARCH
                                    activeTab = BottomNavTab.HOME
                                },
                                onOpenDestinationDetails = { destinationId ->
                                    exploreNavController.navigate(
                                        ExploreRoutes.destinationDetails(destinationId)
                                    )
                                }
                            )
                        }
                    }
                }

                // Screen 16 – Report Road Hazard + Report History
                BottomNavTab.REPORT -> {
                    ReportHazardScreen(
                        uiState = reportUiState,
                        bottomOverlayPadding = if (floatingRoot) innerPadding.calculateBottomPadding() else 0.dp,
                        settings = profileUiState.settings,
                        viewModel = reportHazardViewModel,
                        onReturnHome = {
                            pendingHomeRoute = HomeRoutes.HOME_MAP
                            activeTab = BottomNavTab.HOME
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun ContextRouteBottomBar(
    activeTab: BottomNavTab,
    onTabSelected: (BottomNavTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val tabs = BottomNavTab.entries
    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center) {
        Surface(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            shape = RoundedCornerShape(32.dp),
            color = colors.surface.copy(alpha = 0.91f),
            border = BorderStroke(1.dp, colors.outlineVariant.copy(alpha = 0.85f)),
            shadowElevation = 6.dp,
            tonalElevation = 0.dp
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth().height(62.dp).padding(5.dp)) {
                val activeIndex = tabs.indexOf(activeTab)
                val weights = tabs.map { tab ->
                    val animated by animateFloatAsState(if (tab == activeTab) 1.42f else 1f,
                        animationSpec = tween(320, easing = FastOutSlowInEasing), label = "tab_width")
                    animated
                }
                val targetWeights = tabs.map { if (it == activeTab) 1.42f else 1f }
                val targetTotal = targetWeights.sum()
                val pillWidth by animateDpAsState(
                    maxWidth * (targetWeights[activeIndex] / targetTotal) - 4.dp,
                    animationSpec = tween(320, easing = FastOutSlowInEasing), label = "pill_width")
                val pillOffset by animateDpAsState(
                    maxWidth * (targetWeights.take(activeIndex).sum() / targetTotal) + 2.dp,
                    animationSpec = tween(320, easing = FastOutSlowInEasing), label = "pill_slide")
                Box(Modifier.offset(x = pillOffset).width(pillWidth).height(52.dp)
                    .background(Color(0xFF005BDB), RoundedCornerShape(28.dp)))
                Row(Modifier.fillMaxSize().selectableGroup()) {
                    tabs.forEachIndexed { index, tab ->
                        val selected = tab == activeTab
                        val label = stringResource(tab.labelRes)
                        val iconColor by animateColorAsState(
                            if (selected) Color.White else colors.onSurfaceVariant,
                            animationSpec = tween(220), label = "floating_icon_color")
                        val iconScale by animateFloatAsState(if (selected) 1.06f else 1f,
                            animationSpec = tween(220), label = "floating_icon_scale")
                        Box(
                            modifier = Modifier.weight(weights[index]).fillMaxSize().testTag(tab.testTag)
                                .semantics { contentDescription = label }
                                .selectable(selected = selected, role = Role.Tab,
                                    onClick = { onTabSelected(tab) }),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Icon(tab.selectedIcon, contentDescription = null, tint = iconColor,
                                        modifier = Modifier.size(23.dp).scale(iconScale))
                                    Text(label, color = iconColor, style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Icon(tab.unselectedIcon, contentDescription = null, tint = iconColor,
                                        modifier = Modifier.size(22.dp))
                                    Text(label, color = iconColor, style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamAtsFooterBar() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HorizontalDivider(
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outlineVariant
        )
        Text(
            text = "Made by Team ATS",
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
        )
    }
}
