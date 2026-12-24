package com.example.ui.home

import com.example.ui.theme.premiumHeader
import com.example.ui.theme.SemanticIllustration
import com.example.ui.theme.IsometricArt
import androidx.compose.animation.animateColorAsState
import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.data.model.NearbyFacilityCategory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.example.data.repository.PlaceImageResolver
import com.example.data.repository.PlaceImageResult
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import com.example.ui.map.HomeMapLibre
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.outlined.AddRoad
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Castle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Hotel
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Park
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Pool
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Terrain
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettingsState
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.LocationSearchTarget
import com.example.data.model.RecentSearchEntry
import com.example.data.model.SearchEntryKind
import com.example.data.model.RouteWizardState
import com.example.data.model.TravelPreferencesState
import com.example.data.model.WizardRoadPreference
import com.example.data.model.WizardRoutePriority
import com.example.data.model.WizardTravelContext
import com.example.data.model.WizardVehicleType
import com.example.ui.map.InteractiveVectorMap
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.travel.purposeIconFor
import com.example.ui.travel.vehicleIconFor
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationSearchScreen(
    uiState: RoutePlannerUiState,
    travelPrefs: TravelPreferencesState,
    settings: AppSettingsState,
    onBackClick: () -> Unit,
    onOpenTargetSearch: (LocationSearchTarget) -> Unit,
    onCloseSubmode: () -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSelectPlace: (LocationSearchTarget, GeocodedPlace) -> Unit,
    onUseCurrentGps: () -> Unit,
    onOpenMapPicker: (LocationSearchTarget) -> Unit,
    onPickerViewportChanged: (GeoPoint, Float) -> Unit,
    onConfirmMapPicker: () -> Unit,
    onSelectNearbyPoi: (GeocodedPlace) -> Unit = {},
    onSwapLocations: () -> Unit,
    onFindRoutesClick: () -> Unit,
    onOpenTravelContext: () -> Unit,
    onOpenVehiclePrefs: () -> Unit,
    onOpenRoutePrefs: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onSelectCategoryNearby: (NearbyFacilityCategory) -> Unit = {},
    modifier: Modifier = Modifier,
    isDestinationOnlyMode: Boolean = false,
    onWizardStepChange: (Int) -> Unit = {},
    onSelectWizardContext: (WizardTravelContext) -> Unit = {},
    onSelectWizardVehicle: (WizardVehicleType) -> Unit = {},
    onToggleWizardRoadPreference: (WizardRoadPreference) -> Unit = {},
    onToggleWizardRoutePriority: (WizardRoutePriority) -> Unit = {},
    recentSearches: List<RecentSearchEntry> = emptyList()
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    // Handle Android system back across sub-modes and wizard steps
    BackHandler(enabled = uiState.pickerTarget != null || uiState.activeSearchTarget != null || (!isDestinationOnlyMode && uiState.wizardStep > 1)) {
        if (uiState.pickerTarget != null || uiState.activeSearchTarget != null) {
            keyboardController?.hide()
            onCloseSubmode()
        } else if (uiState.wizardStep > 1) {
            onWizardStepChange(uiState.wizardStep - 1)
        }
    }

    when {
        uiState.pickerTarget != null -> {
            InteractiveMapPickerView(
                target = uiState.pickerTarget,
                uiState = uiState,
                onBackClick = onCloseSubmode,
                onViewportChanged = onPickerViewportChanged,
                onSelectNearbyPoi = onSelectNearbyPoi,
                onConfirmClick = onConfirmMapPicker,
                modifier = modifier
            )
        }

        uiState.activeSearchTarget != null -> {
            FocusedLocationSearchView(
                target = uiState.activeSearchTarget,
                uiState = uiState,
                onBackClick = {
                    keyboardController?.hide()
                    onCloseSubmode()
                },
                onQueryChange = onSearchQueryChange,
                onSelectPlace = { place ->
                    keyboardController?.hide()
                    onSelectPlace(uiState.activeSearchTarget, place)
                },
                onUseCurrentGps = {
                    keyboardController?.hide()
                    onUseCurrentGps()
                },
                onChooseFromMap = {
                    keyboardController?.hide()
                    onOpenMapPicker(uiState.activeSearchTarget)
                },
                onLocationPermissionResult = onLocationPermissionResult,
                onSelectCategoryNearby = onSelectCategoryNearby,
                recentSearches = recentSearches,
                modifier = modifier
            )
        }

        isDestinationOnlyMode -> {
            // Screen 03: Select Destination reusable view
            LaunchedEffect(Unit) {
                onOpenTargetSearch(LocationSearchTarget.DESTINATION)
            }
            FocusedLocationSearchView(
                target = LocationSearchTarget.DESTINATION,
                uiState = uiState,
                onBackClick = {
                    keyboardController?.hide()
                    onBackClick()
                },
                onQueryChange = onSearchQueryChange,
                onSelectPlace = { place ->
                    keyboardController?.hide()
                    onSelectPlace(LocationSearchTarget.DESTINATION, place)
                    onBackClick()
                },
                onUseCurrentGps = {},
                onChooseFromMap = {
                    keyboardController?.hide()
                    onOpenMapPicker(LocationSearchTarget.DESTINATION)
                },
                onLocationPermissionResult = onLocationPermissionResult,
                onSelectCategoryNearby = onSelectCategoryNearby,
                recentSearches = recentSearches,
                modifier = modifier
            )
        }

        else -> {
            // 5-Step Interactive Route Planning Wizard Flow
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column(
                        modifier = Modifier.fillMaxWidth().background(Color(0xFF092C64))
                            .padding(bottom = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = {
                                if (uiState.wizardStep > 1) onWizardStepChange(uiState.wizardStep - 1)
                                else onBackClick()
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(R.string.back_content_desc), tint = Color.White)
                            }
                            Text("Plan your journey", color = Color.White,
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Surface(shape = RoundedCornerShape(12.dp), color = Color.White.copy(alpha = 0.14f)) {
                                Text("Step ${uiState.wizardStep} of 5",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        .testTag("wizard_step_badge"),
                                    style = MaterialTheme.typography.labelMedium, color = Color.White)
                            }
                        }
                        JourneyStepRail(step = uiState.wizardStep,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp))
                    }
                }
            ) { padding ->
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = uiState.wizardStep,
                        transitionSpec = {
                            val isForward = targetState > initialState
                            if (isForward) {
                                (slideInHorizontally(animationSpec = tween(300)) { width -> width / 4 } +
                                    androidx.compose.animation.fadeIn(animationSpec = tween(220)))
                                    .togetherWith(
                                        slideOutHorizontally(animationSpec = tween(300)) { width -> -width / 4 } +
                                            androidx.compose.animation.fadeOut(animationSpec = tween(180))
                                    )
                            } else {
                                (slideInHorizontally(animationSpec = tween(300)) { width -> -width / 4 } +
                                    androidx.compose.animation.fadeIn(animationSpec = tween(220)))
                                    .togetherWith(
                                        slideOutHorizontally(animationSpec = tween(300)) { width -> width / 4 } +
                                            androidx.compose.animation.fadeOut(animationSpec = tween(180))
                                    )
                            }
                        },
                        label = "wizard_step_transition",
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 760.dp)
                    ) { step ->
                        when (step) {
                            1 -> {
                                Step1LocationDestinationContent(
                                    uiState = uiState,
                                    onOpenTargetSearch = onOpenTargetSearch,
                                    onSwapLocations = onSwapLocations,
                                    onNextStep = { onWizardStepChange(2) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            2 -> {
                                Step2TravelContextContent(
                                    selectedContext = uiState.wizardContext,
                                    onSelectContext = onSelectWizardContext,
                                    onBackStep = { onWizardStepChange(1) },
                                    onNextStep = { onWizardStepChange(3) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            3 -> {
                                Step3VehicleSelectionContent(
                                    selectedVehicle = uiState.wizardVehicle,
                                    onSelectVehicle = onSelectWizardVehicle,
                                    onBackStep = { onWizardStepChange(2) },
                                    onNextStep = { onWizardStepChange(4) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            4 -> {
                                Step4RoadPreferencesContent(
                                    roadPreferences = uiState.wizardRoadPreferences,
                                    onTogglePreference = onToggleWizardRoadPreference,
                                    onBackStep = { onWizardStepChange(3) },
                                    onNextStep = { onWizardStepChange(5) },
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            else -> {
                                Step5RoutePreferencesContent(
                                    uiState = uiState,
                                    routePriorities = uiState.wizardRoutePriorities,
                                    onTogglePriority = onToggleWizardRoutePriority,
                                    onBackStep = { onWizardStepChange(4) },
                                    onFindRoutes = onFindRoutesClick,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FocusedLocationSearchView(
    target: LocationSearchTarget,
    uiState: RoutePlannerUiState,
    onBackClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onSelectPlace: (GeocodedPlace) -> Unit,
    onUseCurrentGps: () -> Unit,
    onChooseFromMap: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onSelectCategoryNearby: (NearbyFacilityCategory) -> Unit = {},
    modifier: Modifier = Modifier,
    recentSearches: List<RecentSearchEntry> = emptyList()
) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
        if (granted) onUseCurrentGps()
    }

    LaunchedEffect(target) {
        delay(120L)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }

    val isStart = target == LocationSearchTarget.STARTING_LOCATION
    val placeholderText = if (isStart) {
        stringResource(R.string.search_starting_placeholder)
    } else {
        stringResource(R.string.search_destination_placeholder)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.premiumHeader(),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = if (isStart) {
                            stringResource(R.string.starting_location_label)
                        } else {
                            stringResource(R.string.destination_location_label)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(placeholderText) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
                        }
                    }
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
                    .testTag("focused_location_search_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Compact, equal-priority location actions; no stacked promotional cards.
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isStart) {
                    SearchQuickAction(
                        title = when (uiState.gpsStatus) {
                            GpsBannerStatus.Fetching -> "Locating…"
                            GpsBannerStatus.GpsDisabled -> "Enable GPS"
                            GpsBannerStatus.PermissionDenied -> "Allow location"
                            else -> "Current location"
                        },
                        icon = Icons.Filled.MyLocation,
                        onClick = {
                            when (uiState.gpsStatus) {
                                GpsBannerStatus.PermissionDenied -> permissionLauncher.launch(
                                    arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                                )
                                GpsBannerStatus.GpsDisabled -> runCatching {
                                    context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                }.let { Unit }
                                else -> onUseCurrentGps()
                            }
                        },
                        modifier = Modifier.weight(1f).testTag("use_current_gps_option")
                    )
                }
                SearchQuickAction(
                    title = stringResource(R.string.choose_from_map),
                    icon = Icons.Outlined.Map,
                    onClick = onChooseFromMap,
                    modifier = Modifier.weight(1f).testTag("choose_from_map_option")
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (uiState.isSearchingProvider) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Text(
                        text = "Searching OpenStreetMap India...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            uiState.providerSearchMessage?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }

            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (uiState.searchQuery.isBlank()) {
                    val recent = recentSearches
                        .filter { it.kind != SearchEntryKind.ROUTE_PAIR && it.primaryLabel.isNotBlank() }
                        .distinctBy { it.primaryLabel.trim().lowercase(Locale.ROOT) }
                        .take(4)
                    if (recent.isNotEmpty()) {
                        item(key = "recent_header") {
                            Text("Recent searches", style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface)
                        }
                        items(recent, key = { "recent_" + it.entryId }) { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onQueryChange(entry.primaryLabel) }
                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(Icons.Outlined.History, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                Column(Modifier.weight(1f)) {
                                    Text(entry.primaryLabel, style = MaterialTheme.typography.bodyLarge,
                                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (entry.secondaryLabel.isNotBlank()) {
                                        Text(entry.secondaryLabel, style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                    item(key = "nearby_categories") {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Nearby places", style = MaterialTheme.typography.titleSmall)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(listOf(
                                    NearbyFacilityCategory.HOSPITALS, NearbyFacilityCategory.RESTAURANTS_FOOD,
                                    NearbyFacilityCategory.HOTELS, NearbyFacilityCategory.FUEL_STATIONS,
                                    NearbyFacilityCategory.PARKING, NearbyFacilityCategory.ATMS,
                                    NearbyFacilityCategory.PHARMACIES, NearbyFacilityCategory.TEMPLES,
                                    NearbyFacilityCategory.TOURIST_ATTRACTIONS, NearbyFacilityCategory.RAILWAY_STATIONS,
                                    NearbyFacilityCategory.BUS_STATIONS
                                )) { category ->
                                    FilterChip(selected = false, onClick = { onSelectCategoryNearby(category) },
                                        label = { Text(category.label) })
                                }
                            }
                        }
                    }
                }

                if (uiState.searchQuery.isNotBlank() && !uiState.isSearchingProvider &&
                    uiState.providerPlaces.isEmpty() && uiState.localSuggestions.isEmpty() &&
                    uiState.providerSearchMessage.isNullOrBlank()) {
                    item(key = "empty_search") {
                        Text("No matching places. Try another name or choose from the map.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 12.dp))
                    }
                }

                if (uiState.providerPlaces.isNotEmpty()) {
                    item(key = "osm_header") {
                        Text(
                            text = "OpenStreetMap Results",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 2.dp)
                        )
                    }
                    item(key = "osm_results_card") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("osm_results_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                uiState.providerPlaces.forEachIndexed { index, place ->
                                    PlaceSuggestionRow(place = place, onClick = { onSelectPlace(place) })
                                    if (index < uiState.providerPlaces.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            thickness = 0.75.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (uiState.localSuggestions.isNotEmpty()) {
                    item(key = "local_header") {
                        Text(
                            text = if (uiState.searchQuery.isBlank()) {
                                "Indian Cities & Popular Places (Local Demo Directory)"
                            } else {
                                "Local India Directory Matches"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp, bottom = 2.dp)
                        )
                    }
                    item(key = "local_results_card") {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("local_results_card"),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            shadowElevation = 0.dp
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                uiState.localSuggestions.forEachIndexed { index, place ->
                                    PlaceSuggestionRow(place = place, onClick = { onSelectPlace(place) })
                                    if (index < uiState.localSuggestions.lastIndex) {
                                        HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
                                            thickness = 0.75.dp
                                        )
                                    }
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
private fun SearchQuickAction(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.minimumInteractiveComponentSize(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(title, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f),
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

fun placeSubtitleAndCategory(subtitle: String, categoryName: String): String {
    val cleanSubtitle = subtitle.trim()
    return if (cleanSubtitle.isEmpty()) {
        categoryName
    } else {
        "$cleanSubtitle • $categoryName"
    }
}

data class SearchCategoryVisual(
    val icon: ImageVector,
    val contentDescription: String,
    val categoryName: String,
    @DrawableRes val imageRes: Int? = null
)

fun categoryVisualFor(place: GeocodedPlace): SearchCategoryVisual {
    if (place.linkedDestinationId != null) {
        val dest = com.example.data.repository.LocalExploreRepository().getDestinationById(place.linkedDestinationId)
        if (dest != null) {
            val primaryImage = dest.images.firstOrNull()
            val (icon, label) = when (dest.category) {
                com.example.data.model.ExploreCategoryType.TEMPLES_PILGRIMAGE -> Icons.Outlined.Place to "Temple"
                com.example.data.model.ExploreCategoryType.HILL_STATIONS,
                com.example.data.model.ExploreCategoryType.NATURE_WILDLIFE -> Icons.Outlined.Park to "Nature"
                com.example.data.model.ExploreCategoryType.BEACHES,
                com.example.data.model.ExploreCategoryType.WATERFALLS,
                com.example.data.model.ExploreCategoryType.LAKES_PARKS -> Icons.Outlined.Pool to "Water & Parks"
                com.example.data.model.ExploreCategoryType.HISTORICAL_PLACES,
                com.example.data.model.ExploreCategoryType.FORTS_HERITAGE,
                com.example.data.model.ExploreCategoryType.TOURIST_PLACES -> Icons.Outlined.Castle to "Heritage"
                else -> Icons.Outlined.Place to "Tourist Place"
            }
            return SearchCategoryVisual(
                icon = icon,
                contentDescription = label,
                categoryName = label,
                imageRes = primaryImage
            )
        }
    }

    val text = "${place.title} ${place.subtitle}".lowercase()
    return when {
        text.contains("temple") || text.contains("mandir") || text.contains("shrine") || text.contains("pilgrimage") || text.contains("ghat") -> {
            SearchCategoryVisual(Icons.Outlined.Place, "Temple / Pilgrimage", "Temple")
        }
        text.contains("parking") || text.contains("car park") -> {
            SearchCategoryVisual(Icons.Outlined.LocalParking, "Parking", "Parking")
        }
        text.contains("restaurant") || text.contains("canteen") || text.contains("cafe") || text.contains("food") || text.contains("dhaba") || text.contains("bakery") -> {
            SearchCategoryVisual(Icons.Outlined.Restaurant, "Food / Dining", "Food")
        }
        text.contains("hospital") || text.contains("clinic") || text.contains("pharmacy") || text.contains("medical") || text.contains("doctor") -> {
            SearchCategoryVisual(Icons.Outlined.LocalHospital, "Hospital / Medical", "Medical")
        }
        text.contains("hotel") || text.contains("lodge") || text.contains("guest house") || text.contains("resort") || text.contains("stay") -> {
            SearchCategoryVisual(Icons.Outlined.Hotel, "Hotel / Lodging", "Hotel")
        }
        text.contains("city") || text.contains("town") || text.contains("village") || text.contains("locality") || text.contains("district") || text.contains("state") || text.contains("junction") -> {
            SearchCategoryVisual(Icons.Outlined.LocationCity, "City / Locality", "City")
        }
        else -> {
            SearchCategoryVisual(Icons.Outlined.Place, "Location", "Place")
        }
    }
}

private val placeImageResolver = PlaceImageResolver()
private val requestSemaphore = Semaphore(permits = 3)

@Composable
fun rememberPlaceImage(
    placeId: String,
    title: String,
    subtitle: String = "",
    @DrawableRes explicitDrawableRes: Int? = null
): State<PlaceImageResult> {
    val context = androidx.compose.ui.platform.LocalContext.current
    return produceState<PlaceImageResult>(
        initialValue = PlaceImageResult.CategoryBadge("Default"),
        placeId,
        explicitDrawableRes
    ) {
        requestSemaphore.withPermit {
            value = placeImageResolver.resolveImage(
                context = context,
                placeId = placeId,
                title = title,
                subtitle = subtitle,
                explicitDrawableRes = explicitDrawableRes
            )
        }
    }
}

@Composable
private fun PlaceSuggestionRow(
    place: GeocodedPlace,
    onClick: () -> Unit
) {
    val visual = categoryVisualFor(place)
    val subtitleText = placeSubtitleAndCategory(place.subtitle, visual.categoryName)
    val accessibilityLabel = "${place.title}, $subtitleText, Source: ${place.provenance.badgeLabel}"

    val imageResultState by rememberPlaceImage(
        placeId = place.id,
        title = place.title,
        subtitle = place.subtitle,
        explicitDrawableRes = place.linkedDestinationId?.let { destId ->
            com.example.data.repository.LocalExploreRepository().getDestinationById(destId)?.images?.firstOrNull()
        } ?: visual.imageRes
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(
                onClickLabel = place.title,
                onClick = onClick
            )
            .semantics {
                contentDescription = accessibilityLabel
            }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier.size(48.dp),
            shape = RoundedCornerShape(8.dp),
            color = when (visual.categoryName) {
                "Temple" -> MaterialTheme.colorScheme.tertiaryContainer
                "Food" -> MaterialTheme.colorScheme.secondaryContainer
                "Medical" -> MaterialTheme.colorScheme.errorContainer
                "Hotel" -> MaterialTheme.colorScheme.primaryContainer
                "City" -> MaterialTheme.colorScheme.surfaceContainerHigh
                else -> MaterialTheme.colorScheme.surfaceVariant
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                val imageRes = (imageResultState as? PlaceImageResult.LocalDrawable)?.drawableRes ?: visual.imageRes
                val remoteBitmap = (imageResultState as? PlaceImageResult.RemoteBitmap)?.bitmap

                when {
                    remoteBitmap != null -> {
                        Image(
                            bitmap = remoteBitmap,
                            contentDescription = visual.contentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    imageRes != null -> {
                        Image(
                            painter = painterResource(id = imageRes),
                            contentDescription = visual.contentDescription,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = visual.icon,
                            contentDescription = visual.contentDescription,
                            tint = when (visual.categoryName) {
                                "Temple" -> MaterialTheme.colorScheme.onTertiaryContainer
                                "Food" -> MaterialTheme.colorScheme.onSecondaryContainer
                                "Medical" -> MaterialTheme.colorScheme.onErrorContainer
                                "Hotel" -> MaterialTheme.colorScheme.onPrimaryContainer
                                "City" -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.primary
                            },
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = place.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InteractiveMapPickerView(
    target: LocationSearchTarget,
    uiState: RoutePlannerUiState,
    onBackClick: () -> Unit,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    onSelectNearbyPoi: (GeocodedPlace) -> Unit,
    onConfirmClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var recenterTrigger by remember { mutableIntStateOf(0) }
    val isStart = target == LocationSearchTarget.STARTING_LOCATION
    val contextLabel = if (isStart) "Starting location" else "Destination"

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.premiumHeader(),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Column {
                        Text(
                            text = "Choose on map",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Drag the map to choose a place ($contextLabel)",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFD8E7FF)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_content_desc)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    scrolledContainerColor = Color.Transparent,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White,
                    actionIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            com.example.ui.map.HomeMapLibre(
                centerPoint = uiState.pickerCenter,
                zoomLevel = uiState.pickerZoom,
                userGpsLocation = uiState.userGpsLocation,
                isPickerMode = true,
                recenterTrigger = recenterTrigger,
                onViewportChanged = onViewportChanged
            )

            // Floating Recenter Target Button
            uiState.userGpsLocation?.let { _ ->
                Surface(
                    onClick = { recenterTrigger++ },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 16.dp, end = 16.dp),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 4.dp
                ) {
                    Box(
                        modifier = Modifier.padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = "Recenter to GPS",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }

            // Bottom Panel Card: Selected Location + Places Nearby List + Confirm Location CTA
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                shadowElevation = 8.dp
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Selected Location Header Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = uiState.pickerResolvedName ?: String.format(
                                    Locale.ENGLISH,
                                    "%.4f, %.4f",
                                    uiState.pickerCenter.latitude,
                                    uiState.pickerCenter.longitude
                                ),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (uiState.isReverseGeocodingPicker) {
                                    "Resolving place name..."
                                } else {
                                    uiState.pickerResolvedSubtitle ?: "Drag map to reposition pin"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Places Nearby Section
                    if (uiState.pickerNearbyPois.isNotEmpty() || uiState.isFetchingPickerPois) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        Text(
                            text = "Places nearby",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        if (uiState.isFetchingPickerPois) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                Text("Finding nearby places...", style = MaterialTheme.typography.bodySmall)
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                uiState.pickerNearbyPois.take(3).forEach { poi ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { onSelectNearbyPoi(poi) }
                                            .padding(vertical = 6.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.LocationOn,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = poi.title,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = poi.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onConfirmClick,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_map_picker_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Confirm location",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationSlotButton(
    label: String,
    value: String,
    isPlaceholder: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SemanticIllustration(icon, Modifier.size(width = 58.dp, height = 44.dp), label)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(label, style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.titleMedium,
                    color = if (isPlaceholder) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun Step1LocationDestinationContent(
    uiState: RoutePlannerUiState,
    onOpenTargetSearch: (LocationSearchTarget) -> Unit,
    onSwapLocations: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardStepContainer(
        currentStep = 1,
        totalSteps = 5,
        title = "Plan your journey",
        subtitle = "Choose your starting point and destination.",
        primaryButtonText = "Next: Travel Context",
        isPrimaryEnabled = uiState.canFindRoutes,
        primaryButtonTag = "next_travel_context_button",
        onPrimaryClick = onNextStep,
        onBackClick = null,
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        LocationSlotButton(
                            label = stringResource(R.string.starting_location_label),
                            value = uiState.startingLocation.ifBlank { "Tap to set starting location" },
                            isPlaceholder = uiState.startingLocation.isBlank(),
                            icon = Icons.Outlined.MyLocation,
                            onClick = { onOpenTargetSearch(LocationSearchTarget.STARTING_LOCATION) },
                            modifier = Modifier.testTag("search_your_location_slot")
                        )

                        LocationSlotButton(
                            label = stringResource(R.string.destination_location_label),
                            value = uiState.destinationLocation.ifBlank { "Tap to search destination" },
                            isPlaceholder = uiState.destinationLocation.isBlank(),
                            icon = Icons.Outlined.LocationOn,
                            onClick = { onOpenTargetSearch(LocationSearchTarget.DESTINATION) },
                            modifier = Modifier.testTag("search_destination_slot")
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onSwapLocations,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("swap_locations_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapVert,
                            contentDescription = stringResource(R.string.swap_locations_desc),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (uiState.startSelection.hasLabelOnly || uiState.destinationSelection.hasLabelOnly) {
                    Text(
                        text = "Select exact places from search suggestions, GPS, or the map picker so valid coordinates are available for routing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
        }
    }
}

@Composable
private fun Step2TravelContextContent(
    selectedContext: WizardTravelContext,
    onSelectContext: (WizardTravelContext) -> Unit,
    onBackStep: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardStepContainer(
        currentStep = 2,
        totalSteps = 5,
        title = "Trip Purpose & Context",
        subtitle = "Choose your journey purpose.",
        primaryButtonText = "Next: Vehicle Type",
        primaryButtonTag = "next_vehicle_button",
        onPrimaryClick = onNextStep,
        onBackClick = onBackStep,
        backButtonTag = "wizard_step2_back_button",
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        WizardSelectionChipsLayout {
            items(WizardTravelContext.entries) { context ->
                val icon = when (context) {
                    WizardTravelContext.DAILY_COMMUTE -> Icons.Outlined.BusinessCenter
                    WizardTravelContext.FAMILY_TRIP -> Icons.Outlined.Groups
                    WizardTravelContext.SOLO_TRAVEL -> Icons.Outlined.Person
                    WizardTravelContext.EMERGENCY_URGENT -> Icons.Outlined.ErrorOutline
                    WizardTravelContext.NIGHT_TRAVEL -> Icons.Outlined.DarkMode
                    WizardTravelContext.SIGHTSEEING -> Icons.Outlined.Explore
                }
                WizardSelectableChip(
                    selected = context == selectedContext,
                    onClick = { onSelectContext(context) },
                    label = context.label,
                    description = context.description,
                    icon = icon,
                    testTag = "wizard_context_${context.id}"
                )
            }
        }
    }
}

@Composable
private fun Step3VehicleSelectionContent(
    selectedVehicle: WizardVehicleType,
    onSelectVehicle: (WizardVehicleType) -> Unit,
    onBackStep: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardStepContainer(
        currentStep = 3,
        totalSteps = 5,
        title = "Vehicle Selection",
        subtitle = "Select your vehicle.",
        primaryButtonText = "Next: Road Preferences",
        primaryButtonTag = "next_road_preferences_button",
        onPrimaryClick = onNextStep,
        onBackClick = onBackStep,
        backButtonTag = "wizard_step3_back_button",
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        WizardSelectionChipsLayout {
            items(WizardVehicleType.entries) { vehicle ->
                val icon = when (vehicle) {
                    WizardVehicleType.TWO_WHEELER -> Icons.Outlined.TwoWheeler
                    WizardVehicleType.CAR -> Icons.Outlined.DirectionsCar
                    WizardVehicleType.SUV -> Icons.Outlined.DirectionsCar
                    WizardVehicleType.AUTO_CAB -> Icons.Outlined.LocalTaxi
                    WizardVehicleType.BUS -> Icons.Outlined.DirectionsBus
                    WizardVehicleType.HEAVY_VEHICLE -> Icons.Outlined.LocalShipping
                }
                WizardSelectableChip(
                    selected = vehicle == selectedVehicle,
                    onClick = { onSelectVehicle(vehicle) },
                    label = vehicle.label,
                    description = vehicle.description,
                    icon = icon,
                    testTag = "wizard_vehicle_${vehicle.id}"
                )
            }
        }
    }
}

@Composable
private fun Step4RoadPreferencesContent(
    roadPreferences: Set<WizardRoadPreference>,
    onTogglePreference: (WizardRoadPreference) -> Unit,
    onBackStep: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardStepContainer(
        currentStep = 4,
        totalSteps = 5,
        title = "Road Preferences",
        subtitle = "Choose your road preferences.",
        primaryButtonText = "Next: Route Preferences",
        primaryButtonTag = "next_route_preferences_button",
        onPrimaryClick = onNextStep,
        onBackClick = onBackStep,
        backButtonTag = "wizard_step4_back_button",
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        WizardSelectionChipsLayout {
            items(WizardRoadPreference.entries) { pref ->
                val icon = when (pref) {
                    WizardRoadPreference.NATIONAL_HIGHWAYS -> Icons.Outlined.AltRoute
                    WizardRoadPreference.SMOOTH_PAVED -> Icons.Outlined.AddRoad
                    WizardRoadPreference.AVOID_NARROW_BROKEN -> Icons.Outlined.Construction
                    WizardRoadPreference.AVOID_STEEP_GHATS -> Icons.Outlined.Terrain
                    WizardRoadPreference.WELL_LIT_ROADS -> Icons.Outlined.Lightbulb
                }
                val isSelected = roadPreferences.contains(pref)
                WizardSelectableChip(
                    selected = isSelected,
                    onClick = { onTogglePreference(pref) },
                    label = pref.label,
                    description = pref.description,
                    icon = icon,
                    isMultiSelect = true,
                    testTag = "wizard_road_${pref.id}"
                )
            }
        }
    }
}

@Composable
private fun Step5RoutePreferencesContent(
    uiState: RoutePlannerUiState,
    routePriorities: Set<WizardRoutePriority>,
    onTogglePriority: (WizardRoutePriority) -> Unit,
    onBackStep: () -> Unit,
    onFindRoutes: () -> Unit,
    modifier: Modifier = Modifier
) {
    WizardStepContainer(
        currentStep = 5,
        totalSteps = 5,
        title = "Route Preferences",
        subtitle = "Choose your route priorities.",
        primaryButtonText = "Find Routes",
        primaryButtonTag = "find_routes_button",
        onPrimaryClick = onFindRoutes,
        onBackClick = onBackStep,
        backButtonTag = "wizard_step5_back_button",
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        WizardSelectionChipsLayout {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Journey Summary",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "From: ${uiState.startingLocation.ifBlank { "GPS Location" }}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "To: ${uiState.destinationLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Context: ${uiState.wizardContext.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "Vehicle: ${uiState.wizardVehicle.label}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(WizardRoutePriority.entries) { priority ->
                val icon = when (priority) {
                    WizardRoutePriority.SAFEST_ROUTE -> Icons.Outlined.Security
                    WizardRoutePriority.FASTEST_ROUTE -> Icons.Outlined.Timer
                    WizardRoutePriority.AVOID_HEAVY_TRAFFIC -> Icons.Outlined.Traffic
                    WizardRoutePriority.AVOID_TOLLS -> Icons.Outlined.MoneyOff
                    WizardRoutePriority.FUEL_EFFICIENT -> Icons.Outlined.LocalGasStation
                }
                val isSelected = routePriorities.contains(priority)
                WizardSelectableChip(
                    selected = isSelected,
                    onClick = { onTogglePriority(priority) },
                    label = priority.label,
                    description = priority.description,
                    icon = icon,
                    isMultiSelect = true,
                    testTag = "wizard_priority_${priority.id}"
                )
            }
        }
    }
}

/** Non-interactive step rail: only the existing back/next actions change wizard state. */
@Composable
private fun JourneyStepRail(step: Int, modifier: Modifier = Modifier) {
    val keys = listOf("location", "context", "vehicle", "road", "route")
    val names = listOf("Location", "Context", "Vehicle", "Road", "Route")
    Row(modifier.fillMaxWidth().testTag("wizard_progress_indicator"),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Top) {
        keys.forEachIndexed { index, key ->
            val stage = index + 1
            val active = stage == step
            val complete = stage < step
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                val fill by animateColorAsState(
                    if (active) Color.White else Color.White.copy(alpha = 0.10f),
                    animationSpec = tween(220), label = "step_fill")
                Box(Modifier.size(46.dp).background(fill, CircleShape),
                    contentAlignment = Alignment.Center) {
                    IsometricArt(key, Modifier.size(45.dp),
                        "${names[index]}: ${if (active) "current" else if (complete) "completed" else "upcoming"}")
                    if (complete) {
                        Box(Modifier.align(Alignment.BottomEnd).size(14.dp).background(Color(0xFF27A64F), CircleShape),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White,
                                modifier = Modifier.size(10.dp))
                        }
                    }
                }
                Text(names[index], style = MaterialTheme.typography.labelSmall, color = Color.White,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (index < keys.lastIndex) {
                val line by animateColorAsState(
                    if (complete) Color(0xFF9CCAFF) else Color.White.copy(alpha = 0.25f),
                    animationSpec = tween(220), label = "step_connector")
                Box(Modifier.padding(top = 22.dp).weight(0.20f).height(2.dp).background(line, RoundedCornerShape(2.dp)))
            }
        }
    }
}
