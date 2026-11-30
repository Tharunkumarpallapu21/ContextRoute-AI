package com.example.ui.home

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.example.ui.map.HomeMapLibre
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.AddRoad
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.Construction
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.ElectricRickshaw
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MoneyOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettingsState
import com.example.data.model.DataSourceProvenance
import com.example.data.model.GeoPoint
import com.example.data.model.GeocodedPlace
import com.example.data.model.LocationSearchTarget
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
    onSearchOnline: () -> Unit,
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
    modifier: Modifier = Modifier,
    isDestinationOnlyMode: Boolean = false,
    onWizardStepChange: (Int) -> Unit = {},
    onSelectWizardContext: (WizardTravelContext) -> Unit = {},
    onSelectWizardVehicle: (WizardVehicleType) -> Unit = {},
    onToggleWizardRoadPreference: (WizardRoadPreference) -> Unit = {},
    onToggleWizardRoutePriority: (WizardRoutePriority) -> Unit = {}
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
                onSearchOnline = onSearchOnline,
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
                onSearchOnline = onSearchOnline,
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
                modifier = modifier
            )
        }

        else -> {
            // 5-Step Interactive Route Planning Wizard Flow
            Scaffold(
                modifier = modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        TopAppBar(
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            title = {
                                Column {
                                    Text(
                                        text = when (uiState.wizardStep) {
                                            1 -> stringResource(R.string.route_planner_title)
                                            2 -> "Travel Context"
                                            3 -> "Vehicle Selection"
                                            4 -> "Road Preferences"
                                            5 -> "Route Preferences"
                                            else -> stringResource(R.string.route_planner_title)
                                        },
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = "Step ${uiState.wizardStep} of 5",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = {
                                        if (uiState.wizardStep > 1) {
                                            onWizardStepChange(uiState.wizardStep - 1)
                                        } else {
                                            onBackClick()
                                        }
                                    },
                                    modifier = Modifier.minimumInteractiveComponentSize()
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.back_content_desc)
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                        LinearProgressIndicator(
                            progress = { uiState.wizardStep / 5f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp),
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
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
                            .padding(horizontal = 16.dp, vertical = 8.dp)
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
    onSearchOnline: () -> Unit,
    onSelectPlace: (GeocodedPlace) -> Unit,
    onUseCurrentGps: () -> Unit,
    onChooseFromMap: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    modifier: Modifier = Modifier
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
                    containerColor = MaterialTheme.colorScheme.background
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
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboardController?.hide()
                    onSearchOnline()
                }),
                shape = RoundedCornerShape(14.dp),
                trailingIcon = {
                    Row {
                        IconButton(onClick = onSearchOnline, enabled = uiState.searchQuery.trim().length >= 2) {
                            Icon(Icons.Filled.Search, contentDescription = "Search OpenStreetMap")
                        }
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onQueryChange("") }) {
                                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.clear_search))
                            }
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

            TextButton(
                onClick = onSearchOnline,
                enabled = uiState.searchQuery.trim().length >= 2,
                modifier = Modifier.align(Alignment.End)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Search OpenStreetMap")
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Mandatory action items immediately below input
            if (isStart) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            if (uiState.gpsStatus == GpsBannerStatus.PermissionDenied) {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            } else {
                                onUseCurrentGps()
                            }
                        }
                        .testTag("use_current_gps_option"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MyLocation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.starting_location_label),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = when (uiState.gpsStatus) {
                                    GpsBannerStatus.Fetching -> "Fetching current GPS coordinates..."
                                    GpsBannerStatus.GpsDisabled -> "GPS is off — tap or open device settings"
                                    GpsBannerStatus.PermissionDenied -> "Use current GPS location (permission needed)"
                                    else -> "Use current GPS location"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (uiState.gpsStatus == GpsBannerStatus.GpsDisabled) {
                            TextButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                                    }
                                }
                            ) {
                                Text("Settings")
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onChooseFromMap)
                    .testTag("choose_from_map_option"),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Map,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.choose_from_map),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Open interactive map picker",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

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
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (uiState.providerPlaces.isNotEmpty()) {
                    item(key = "osm_header") {
                        Text(
                            text = if (uiState.providerSearchMessage?.contains("Local", ignoreCase = true) == true) "Local Directory Results" else "OpenStreetMap Results",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    }
                    items(uiState.providerPlaces, key = { it.id }) { place ->
                        PlaceSuggestionRow(place = place, onClick = { onSelectPlace(place) })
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
                            modifier = Modifier.padding(top = 6.dp, bottom = 4.dp)
                        )
                    }
                    items(uiState.localSuggestions, key = { "loc_${it.id}" }) { place ->
                        PlaceSuggestionRow(place = place, onClick = { onSelectPlace(place) })
                    }
                }
            }
        }
    }
}

@Composable
private fun PlaceSuggestionRow(
    place: GeocodedPlace,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (place.provenance == DataSourceProvenance.LOCAL_DEMO) {
                    Icons.Outlined.Explore
                } else {
                    Icons.Outlined.LocationOn
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = place.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = place.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    text = place.provenance.badgeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                )
            }
        }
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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
                    containerColor = MaterialTheme.colorScheme.surface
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
                        shape = RoundedCornerShape(12.dp),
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
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isPlaceholder) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onBackground
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
        title = "Where would you like to travel?",
        subtitle = "Enter your starting point and destination to begin personalized, safety-aware route recommendation.",
        primaryButtonText = "Next: Travel Context",
        isPrimaryEnabled = uiState.canFindRoutes,
        primaryButtonTag = "next_travel_context_button",
        onPrimaryClick = onNextStep,
        onBackClick = null,
        showStepIndicatorHeader = false,
        modifier = modifier
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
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
        subtitle = "Choose your journey purpose to optimize safety thresholds and resting requirements.",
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
        subtitle = "Road suitability, terrain clearance, and speed profiles adapt to your selected vehicle.",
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
                    WizardVehicleType.AUTO -> Icons.Outlined.ElectricRickshaw
                    WizardVehicleType.TAXI -> Icons.Outlined.LocalTaxi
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
        subtitle = "Select one or more road condition preferences to tailor route recommendations.",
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
                    WizardRoadPreference.LOW_CLEARANCE_ROADS -> Icons.Outlined.ErrorOutline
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
        subtitle = "Set your priorities for route ranking and scoring algorithms.",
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
                    shape = RoundedCornerShape(14.dp),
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
