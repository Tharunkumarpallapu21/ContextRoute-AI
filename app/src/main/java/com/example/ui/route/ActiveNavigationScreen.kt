package com.example.ui.route

import android.content.Intent
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.AltRoute
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.rounded.AddAlert
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.SatelliteAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShareLocation
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Traffic
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberStandardBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.example.navigation.NavigationForegroundService
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.IndiaFormatters
import com.example.data.local.LocationHelper
import com.example.data.model.GeoPoint
import com.example.data.model.HazardReport
import com.example.data.model.RouteStep
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.report.ReportBottomSheet
import com.example.ui.report.ReportCategory
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveNavigationScreen(
    uiState: RoutePlannerUiState,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    onOpenRouteOverview: () -> Unit,
    onSubmitQuickReport: suspend (ReportCategory, GeoPoint?) -> Result<HazardReport>,
    onOpenEmergency: () -> Unit,
    onOpenTravelContext: () -> Unit,
    onOpenSettings: () -> Unit,
    onEndNavigation: () -> Unit,
    isInPipMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val route = uiState.selectedRoute
    val currentStep = route?.steps?.getOrNull(uiState.currentStepIndex)
    val nextStep = route?.steps?.getOrNull(uiState.currentStepIndex + 1)
    val context = LocalContext.current
    var isFollowingUser by remember { mutableStateOf(true) }
    var routeOverviewRequest by remember { mutableStateOf(0) }
    // A notification can mute ongoing speech even when the activity is stopped.
    val voiceMuted by NavigationForegroundService.voiceMuted.collectAsState()
    var reportSheetVisible by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf(NavigationSheetMode.MENU) }
    var directionsQuery by remember { mutableStateOf("") }
    var trafficEnabled by remember { mutableStateOf(false) }
    var satelliteEnabled by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    val NavigationBlue = com.example.ui.theme.RouteBlueDark
    val NavigationDarkBlue = colors.secondary
    val NavigationWhite = Color.White
    val NavigationText = colors.onSurface
    val NavigationSecondaryText = colors.onSurfaceVariant
    var stableBearing by remember(route?.routeId) { mutableDoubleStateOf(0.0) }
    var textToSpeechReady by remember { mutableStateOf(false) }
    val textToSpeech = remember(context) {
        TextToSpeech(context) { status ->
            textToSpeechReady = status == TextToSpeech.SUCCESS
        }
    }
    LaunchedEffect(textToSpeech, textToSpeechReady) {
        if (textToSpeechReady) {
            textToSpeech.setLanguage(Locale.Builder().setLanguage("en").setRegion("IN").build())
        }
    }

    DisposableEffect(textToSpeech) {
        onDispose {
            textToSpeech.stop()
            textToSpeech.shutdown()
        }
    }
    LaunchedEffect(currentStep?.instruction, voiceMuted, textToSpeechReady) {
        val instruction = currentStep?.instruction
        if (voiceMuted) textToSpeech.stop()
        if (!voiceMuted && textToSpeechReady && !instruction.isNullOrBlank()) {
            textToSpeech.speak(instruction, TextToSpeech.QUEUE_FLUSH, null, "route-step")
        }
    }

    val snapped = remember(uiState.liveUserLocation, route?.geometry) {
        uiState.liveUserLocation?.let { point ->
            route?.geometry?.let { snapToRoute(point, it, thresholdMeters = 35.0) }
        }
    }
    LaunchedEffect(snapped, uiState.liveBearingDegrees) {
        stableBearing = snapped?.bearingDegrees
            ?: uiState.liveBearingDegrees?.toDouble()?.let(::normalizedBearing)
            ?: stableBearing
    }
    val puckLocation = snapped?.point ?: uiState.liveUserLocation
    val remainingMinutes = uiState.remainingMinutes ?: route?.durationMinutes
    val remainingDistance = uiState.remainingDistanceKm?.let(LocationHelper::formatDistanceKm)
        ?: route?.let { LocationHelper.formatDistanceKm(it.distanceKm) } ?: "-- km"
    val arrivalTime = remainingMinutes?.let(::arrivalTimeLabel) ?: "Arrival unavailable"

    if (isInPipMode) {
        Box(modifier = modifier.fillMaxSize()) {
            NavigationMapLibre(
                route = route?.geometry.orEmpty(),
                location = puckLocation,
                puckBearingDegrees = stableBearing,
                isFollowingUser = true,
                routeOverviewRequest = routeOverviewRequest,
                hazards = uiState.localHazards,
                routeColor = colors.primary,
                routeCasingColor = colors.secondary,
                puckColor = colors.primary,
                puckSurfaceColor = colors.surface,
                satelliteEnabled = false,
                onGestureDetected = { isFollowingUser = false },
                onViewportChanged = onViewportChanged,
                modifier = Modifier.fillMaxSize()
            )

            // Compact PiP Top Turn Pill
            Surface(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(8.dp),
                shape = RoundedCornerShape(12.dp),
                color = NavigationBlue,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = maneuverIcon(currentStep?.instruction),
                        contentDescription = null,
                        tint = NavigationWhite,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = maneuverPrefix(currentStep),
                            style = MaterialTheme.typography.labelSmall,
                            color = NavigationWhite.copy(alpha = 0.9f),
                            maxLines = 1,
                            fontSize = 11.sp
                        )
                        Text(
                            text = currentStep?.roadName?.takeIf(String::isNotBlank)
                                ?: uiState.destinationLocation.ifBlank { "Continue on route" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavigationWhite,
                            maxLines = 1,
                            fontSize = 12.sp,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        return
    }

    val bottomSheetState = rememberStandardBottomSheetState(
        initialValue = SheetValue.PartiallyExpanded,
        skipHiddenState = true
    )

    BottomSheetScaffold(
        modifier = modifier.fillMaxSize(),
        scaffoldState = rememberBottomSheetScaffoldState(bottomSheetState = bottomSheetState),
        sheetPeekHeight = 116.dp,
        sheetSwipeEnabled = true,
        sheetDragHandle = null,
        sheetShape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        sheetContainerColor = colors.surface,
        sheetContent = {
            NavigationExpandedSheet(
                remainingTime = remainingMinutes?.let(IndiaFormatters::formatEtaMinutes) ?: "ETA unavailable",
                metadata = "$remainingDistance • $arrivalTime",
                onEndNavigation = onEndNavigation,
                onReport = { reportSheetVisible = true },
                onShare = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(
                            Intent.EXTRA_TEXT,
                            "Trip progress: ${uiState.startingLocation} to ${uiState.destinationLocation}"
                        )
                    }
                    context.startActivity(Intent.createChooser(intent, "Share trip progress"))
                },
                directions = route?.steps.orEmpty(),
                roadContextNote = route?.tollNote ?: route?.roadConditionNote,
                destinationTitle = uiState.destinationSelection.label.ifBlank { uiState.destinationLocation },
                destinationAddress = uiState.destinationSelection.subtitle.orEmpty(),
                mode = sheetMode,
                onModeChange = { sheetMode = it },
                directionsQuery = directionsQuery,
                onDirectionsQueryChange = { directionsQuery = it },
                trafficEnabled = trafficEnabled,
                onTrafficChanged = { trafficEnabled = it },
                satelliteEnabled = satelliteEnabled,
                onSatelliteChanged = { satelliteEnabled = it },
                contextLabel = "${uiState.wizardContext.label} • ${uiState.wizardVehicle.label}",
                onTravelContext = onOpenTravelContext,
                onSettings = onOpenSettings,
                onEmergency = onOpenEmergency
            )
        }
    ) { _ ->
    Box(modifier = Modifier.fillMaxSize()) {
        NavigationMapLibre(
            route = route?.geometry.orEmpty(),
            location = puckLocation,
            puckBearingDegrees = stableBearing,
            isFollowingUser = isFollowingUser,
            routeOverviewRequest = routeOverviewRequest,
            hazards = uiState.localHazards,
            routeColor = colors.primary,
            routeCasingColor = colors.secondary,
            puckColor = colors.primary,
            puckSurfaceColor = colors.surface,
            satelliteEnabled = satelliteEnabled,
            onGestureDetected = { isFollowingUser = false },
            onViewportChanged = onViewportChanged,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = NavigationBlue,
                shadowElevation = 5.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = maneuverIcon(currentStep?.instruction),
                        contentDescription = null,
                        tint = NavigationWhite,
                        modifier = Modifier.size(34.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = maneuverPrefix(currentStep),
                            color = NavigationWhite.copy(alpha = 0.9f),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = currentStep?.roadName?.takeIf(String::isNotBlank)
                                ?: uiState.destinationLocation.ifBlank { "Continue on route" },
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold,
                            color = NavigationWhite,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (nextStep != null) {
                Surface(
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .offset(y = (-1).dp),
                    shape = RoundedCornerShape(bottomStart = 12.dp, bottomEnd = 12.dp),
                    color = NavigationDarkBlue
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text("Then", color = NavigationWhite, style = MaterialTheme.typography.labelMedium)
                        Icon(
                            imageVector = maneuverIcon(nextStep.instruction),
                            contentDescription = nextStep.instruction,
                            tint = NavigationWhite,
                            modifier = Modifier.size(18.dp)
                        )
                        nextStep.roadName.takeIf(String::isNotBlank)?.let {
                            Text(
                                text = it,
                                color = NavigationWhite,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            uiState.liveGpsMessage?.let { gpsNote ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = NavigationWhite,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = gpsNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = NavigationText,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            NavigationFloatingButton(
                icon = Icons.Rounded.Explore,
                contentDescription = "Re-center and follow route",
                tint = NavigationBlue,
                onClick = { isFollowingUser = true }
            )
            NavigationFloatingButton(
                icon = if (voiceMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                contentDescription = if (voiceMuted) "Unmute voice guidance" else "Mute voice guidance",
                tint = NavigationText,
                onClick = { NavigationForegroundService.toggleVoice() }
            )
            NavigationFloatingButton(
                icon = Icons.AutoMirrored.Rounded.AltRoute,
                contentDescription = "Show route overview",
                tint = NavigationText,
                onClick = {
                    isFollowingUser = false
                    routeOverviewRequest++
                }
            )
        }

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 124.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier.size(56.dp),
                shape = CircleShape,
                color = NavigationWhite,
                shadowElevation = 3.dp
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = uiState.liveSpeedMetersPerSecond
                            ?.let { (it * 3.6f).roundToInt().toString() } ?: "--",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavigationText,
                        maxLines = 1
                    )
                    Text(
                        text = "km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavigationSecondaryText,
                        maxLines = 1
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier.testTag("navigation_report_hazard_button"),
                    shape = RoundedCornerShape(50),
                    color = NavigationWhite,
                    shadowElevation = 3.dp,
                    onClick = { reportSheetVisible = true }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddAlert,
                            contentDescription = null,
                            tint = NavigationBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Report", color = NavigationText, style = MaterialTheme.typography.labelMedium)
                    }
                }

                Surface(
                    modifier = Modifier.testTag("navigation_emergency_button"),
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.error,
                    shadowElevation = 3.dp,
                    onClick = onOpenEmergency
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Emergency,
                            contentDescription = "112 Emergency Help",
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("112", color = Color.White, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

    }

    }

    if (reportSheetVisible) {
        ReportBottomSheet(
            onDismissRequest = { reportSheetVisible = false },
            onSubmit = { category ->
                onSubmitQuickReport(category, uiState.liveUserLocation ?: uiState.userGpsLocation)
            }
        )
    }

}

@Composable
private fun NavigationExpandedSheet(
    remainingTime: String,
    metadata: String,
    onEndNavigation: () -> Unit,
    onReport: () -> Unit,
    onShare: () -> Unit,
    directions: List<RouteStep>,
    roadContextNote: String?,
    destinationTitle: String,
    destinationAddress: String,
    mode: NavigationSheetMode,
    onModeChange: (NavigationSheetMode) -> Unit,
    directionsQuery: String,
    onDirectionsQueryChange: (String) -> Unit,
    trafficEnabled: Boolean,
    onTrafficChanged: (Boolean) -> Unit,
    satelliteEnabled: Boolean,
    onSatelliteChanged: (Boolean) -> Unit,
    contextLabel: String,
    onTravelContext: () -> Unit,
    onSettings: () -> Unit,
    onEmergency: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val maxBodyHeight = (LocalConfiguration.current.screenHeightDp * 0.68f).dp
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp, bottom = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(colors.outlineVariant)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    remainingTime,
                    color = colors.primary,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start
                )
                Text(
                    metadata,
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Start
                )
            }
            Surface(
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onEndNavigation)
                    .testTag("expanded_end_navigation"),
                shape = CircleShape,
                color = colors.errorContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = null,
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        "End",
                        color = colors.error,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
        when (mode) {
            NavigationSheetMode.MENU -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxBodyHeight)
                    .padding(horizontal = 20.dp)
            ) {
                item {
                    NavigationActionRow(
                        icon = Icons.Rounded.AddAlert,
                        label = "Add a report",
                        onClick = onReport,
                        iconTint = colors.error,
                        testTag = "expanded_add_report"
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.Rounded.ShareLocation,
                        label = "Share trip progress",
                        onClick = onShare,
                        testTag = "expanded_share_trip"
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.Rounded.Search,
                        label = "Search along route",
                        onClick = { onModeChange(NavigationSheetMode.SEARCH) },
                        testTag = "expanded_search_route"
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                        label = "Directions",
                        onClick = { onModeChange(NavigationSheetMode.DIRECTIONS) },
                        testTag = "expanded_directions"
                    )
                }
                item {
                    NavigationSwitchRow(
                        icon = Icons.Rounded.Traffic,
                        label = "Show traffic on map",
                        checked = trafficEnabled,
                        onCheckedChange = onTrafficChanged
                    )
                }
                item {
                    NavigationSwitchRow(
                        icon = Icons.Rounded.SatelliteAlt,
                        label = "Show satellite map",
                        checked = satelliteEnabled,
                        onCheckedChange = onSatelliteChanged
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.AutoMirrored.Rounded.AltRoute,
                        label = "Travel context / vehicle mode",
                        trailingLabel = contextLabel,
                        onClick = onTravelContext,
                        testTag = "expanded_travel_context"
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.Rounded.Settings,
                        label = "Settings",
                        onClick = onSettings,
                        testTag = "expanded_navigation_settings"
                    )
                }
                item {
                    NavigationActionRow(
                        icon = Icons.Rounded.Shield,
                        label = "Emergency assistance",
                        onClick = onEmergency,
                        testTag = "expanded_emergency"
                    )
                }
            }
            NavigationSheetMode.DIRECTIONS -> LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = maxBodyHeight)
                    .padding(horizontal = 20.dp)
            ) {
                item {
                    NavigationSheetBackRow(onClick = { onModeChange(NavigationSheetMode.MENU) })
                }
                itemsIndexed(directions) { index, step ->
                    NavigationDirectionRow(
                        step = step,
                        index = index,
                        roadContextNote = roadContextNote
                    )
                }
                item {
                    NavigationDestinationRow(destinationTitle, destinationAddress)
                }
            }
            NavigationSheetMode.SEARCH -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxBodyHeight)
                        .padding(horizontal = 20.dp)
                ) {
                    NavigationSheetBackRow(onClick = { onModeChange(NavigationSheetMode.MENU) })
                    OutlinedTextField(
                        value = directionsQuery,
                        onValueChange = onDirectionsQueryChange,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true,
                        label = { Text("Filter route directions") },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.primary,
                            unfocusedBorderColor = colors.outlineVariant
                        )
                    )
                    val matchingDirections = directions.filter { step ->
                        directionsQuery.isBlank() ||
                            step.instruction.contains(directionsQuery, ignoreCase = true) ||
                            step.roadName.contains(directionsQuery, ignoreCase = true)
                    }
                    LazyColumn(modifier = Modifier.fillMaxWidth().weight(1f, fill = false)) {
                        itemsIndexed(matchingDirections) { index, step ->
                            NavigationDirectionRow(
                                step = step,
                                index = index,
                                roadContextNote = roadContextNote
                            )
                        }
                        if (matchingDirections.isEmpty()) {
                            item {
                                Text(
                                    "No matching route directions",
                                    modifier = Modifier.padding(vertical = 20.dp),
                                    color = colors.onSurfaceVariant,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private enum class NavigationSheetMode { MENU, DIRECTIONS, SEARCH }

@Composable
private fun NavigationSheetBackRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "‹ Back to trip options",
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
    }
}

@Composable
private fun NavigationDirectionRow(
    step: RouteStep,
    index: Int,
    roadContextNote: String?
) {
    val colors = MaterialTheme.colorScheme
    val instruction = step.instruction
    val maneuverIcon = when {
        instruction.contains("right", ignoreCase = true) -> Icons.Rounded.TurnRight
        instruction.contains("left", ignoreCase = true) -> Icons.Rounded.TurnLeft
        else -> Icons.Rounded.ArrowUpward
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier.width(40.dp).padding(top = 2.dp),
            contentAlignment = Alignment.TopStart
        ) {
            Icon(
                maneuverIcon,
                contentDescription = "Step ${index + 1}",
                tint = colors.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                instruction,
                color = colors.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
            val detail = roadContextNote?.takeIf(String::isNotBlank)
                ?: step.roadName.takeIf { it.isNotBlank() && !instruction.contains(it, ignoreCase = true) }
                    ?.let { "On $it" }
            detail?.let {
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Rounded.Info,
                        contentDescription = null,
                        tint = colors.primary,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        it,
                        color = colors.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                formatStepDistance(step.distanceMeters),
                modifier = Modifier.padding(top = 6.dp, bottom = 12.dp),
                color = colors.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium
            )
            HorizontalDivider(thickness = 0.5.dp, color = colors.outlineVariant)
        }
    }
}

@Composable
private fun NavigationDestinationRow(title: String, address: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(modifier = Modifier.width(40.dp)) {
            Icon(
                Icons.Rounded.LocationOn,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.titleMedium)
            if (address.isNotBlank()) {
                Text(
                    address,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

private fun formatStepDistance(distanceMeters: Double): String =
    if (distanceMeters < 1000.0) {
        "${distanceMeters.roundToInt()} m"
    } else {
        String.format(Locale.ENGLISH, "%.1f km", distanceMeters / 1000.0)
    }

@Composable
private fun NavigationActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    trailingLabel: String? = null,
    testTag: String = label.lowercase().replace(' ', '_')
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .testTag(testTag)
                .padding(vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(24.dp))
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
            trailingLabel?.let {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        it,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun NavigationSwitchRow(
    icon: ImageVector,
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp)
            )
            Text(
                label,
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyLarge
            )
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.outline,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        }
        HorizontalDivider(thickness = 0.5.dp, color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun NavigationFloatingButton(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.size(46.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 3.dp
    ) {
        IconButton(onClick = onClick, modifier = Modifier.fillMaxSize()) {
            Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
        }
    }
}

private fun maneuverPrefix(step: RouteStep?): String {
    if (step == null) return "Continue along route"
    val prefix = if (step.roadName.isNotBlank()) {
        step.instruction.substringBefore(step.roadName)
    } else {
        step.instruction
    }
    return prefix.trim().trimEnd(',', '-', ' ').ifBlank { "Continue on" }
}

private fun maneuverIcon(instruction: String?): ImageVector {
    val text = instruction.orEmpty().lowercase(Locale.ROOT)
    return when {
        "left" in text -> Icons.Rounded.TurnLeft
        "right" in text -> Icons.Rounded.TurnRight
        else -> Icons.Rounded.Navigation
    }
}

private fun arrivalTimeLabel(remainingMinutes: Int): String {
    val arrival = Date(System.currentTimeMillis() + remainingMinutes.coerceAtLeast(0) * 60_000L)
    return SimpleDateFormat(
        "h:mm a",
        Locale.Builder().setLanguage("en").setRegion("IN").build()
    ).format(arrival).lowercase(Locale.ROOT)
}
