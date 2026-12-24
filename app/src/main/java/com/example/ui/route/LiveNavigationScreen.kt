package com.example.ui.route

import com.example.ui.theme.IsometricArt
import com.example.ui.theme.premiumHeader
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AltRoute
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TurnLeft
import androidx.compose.material.icons.rounded.TurnRight
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Emergency
import androidx.compose.material.icons.outlined.ReportProblem
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.speech.tts.TextToSpeech
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.local.LocationHelper
import com.example.data.model.AppSettingsState
import com.example.data.model.GeoPoint
import com.example.data.model.RoutingResult
import com.example.data.model.RouteStep
import com.example.ui.map.InteractiveVectorMap
import com.example.ui.navigation.RoutePlannerUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val NavigationBlue = Color(0xFF1A73E8)
private val NavigationDarkBlue = Color(0xFF1557B0)
private val NavigationWhite = Color(0xFFFFFFFF)
private val NavigationBorder = Color(0xFFDADCE0)
private val NavigationText = Color(0xFF202124)
private val NavigationSecondaryText = Color(0xFF5F6368)
private val NavigationButtonGrey = Color(0xFFF1F3F4)
private val NavigationTintBlue = Color(0xFFE8F0FE)

@Composable
private fun LegacyLiveNavigationScreen(
    uiState: RoutePlannerUiState,
    settings: AppSettingsState,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    onOpenRouteOverview: () -> Unit,
    onOpenAssistance: () -> Unit,
    onOpenEmergency: () -> Unit,
    onEndNavigation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val route = uiState.selectedRoute
    val routes = (uiState.routingResult as? RoutingResult.Success)?.routes.orEmpty()
    val currentStep = route?.steps?.getOrNull(uiState.currentStepIndex)
    val nextStep = route?.steps?.getOrNull(uiState.currentStepIndex + 1)

    Box(modifier = modifier.fillMaxSize()) {
        InteractiveVectorMap(
            centerPoint = uiState.liveUserLocation ?: uiState.mapCenter,
            zoomLevel = uiState.mapZoom.coerceAtLeast(13.5f),
            onViewportChanged = onViewportChanged,
            userGpsLocation = uiState.liveUserLocation ?: uiState.userGpsLocation,
            startLocation = uiState.startSelection.coordinates,
            destinationLocation = uiState.destinationSelection.coordinates,
            routes = routes,
            selectedRouteIndex = uiState.selectedRouteIndex,
            hazards = uiState.localHazards,
            showOsmTiles = settings.showOsmTiles,
            allowNetworkTiles = uiState.isNetworkAvailable,
            attributionBottomPaddingDp = 178
        )

        // Top Step Instruction Banner
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primary,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Navigation,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = currentStep?.instruction ?: "Follow highlighted route toward ${uiState.destinationLocation}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (nextStep != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Then: ${nextStep.instruction}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            uiState.liveGpsMessage?.let { gpsNote ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = gpsNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Bottom Navigation Controls
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(14.dp),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            shadowElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val etaText = uiState.remainingMinutes?.let { IndiaFormatters.formatEtaMinutes(it) }
                        ?: route?.let { IndiaFormatters.formatEtaMinutes(it.durationMinutes) }
                        ?: "ETA unavailable"
                    val distText = uiState.remainingDistanceKm?.let { LocationHelper.formatDistanceKm(it) }
                        ?: route?.let { LocationHelper.formatDistanceKm(it.distanceKm) }
                        ?: "-- km"

                    Column {
                        Text(
                            text = etaText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "$distText remaining • ${uiState.destinationLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = onEndNavigation,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.testTag("end_navigation_button")
                    ) {
                        Text("End")
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenRouteOverview,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Overview", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenAssistance,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("open_navigation_assistance_button")
                    ) {
                        Text("Assistance", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onOpenEmergency,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("nav_emergency_button")
                    ) {
                        Text("112 / Help", maxLines = 1)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavigationAssistanceScreen(
    onBackClick: () -> Unit,
    onNearbyFacilitiesClick: () -> Unit,
    onReportHazardClick: () -> Unit,
    onEmergencyAssistanceClick: () -> Unit,
    onRouteOverviewClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.premiumHeader(),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = "Navigation Assistance",
                        style = MaterialTheme.typography.titleLarge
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
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.SupportAgent,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Quick support tools during your trip",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                AssistanceActionCard(
                    title = "Nearby Facilities",
                    subtitle = "Find hospitals, fuel stations, food stops, and parking nearby.",
                    icon = Icons.Outlined.Explore,
                    onClick = onNearbyFacilitiesClick,
                    modifier = Modifier.testTag("assist_nearby_facilities")
                )

                AssistanceActionCard(
                    title = "Report Hazard",
                    subtitle = "Log potholes, waterlogging, road construction, or blockages locally.",
                    icon = Icons.Outlined.ReportProblem,
                    onClick = onReportHazardClick,
                    modifier = Modifier.testTag("assist_report_hazard")
                )

                AssistanceActionCard(
                    title = "Emergency Assistance",
                    subtitle = "Call India national helpline 112 or view nearby emergency centers.",
                    icon = Icons.Outlined.Emergency,
                    isUrgent = true,
                    onClick = onEmergencyAssistanceClick,
                    modifier = Modifier.testTag("assist_emergency")
                )

                AssistanceActionCard(
                    title = "Route Overview",
                    subtitle = "Review turn-by-turn steps, road notes, and community reports.",
                    icon = Icons.Outlined.Map,
                    onClick = onRouteOverviewClick,
                    modifier = Modifier.testTag("assist_route_overview")
                )
            }
        }
    }
}

@Composable
private fun AssistanceActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isUrgent: Boolean = false
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = if (isUrgent) MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (isUrgent) MaterialTheme.colorScheme.error.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isUrgent) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.primaryContainer
            ) {
                IsometricArt(when (title) {
                    "Nearby Facilities" -> "location"
                    "Report Hazard" -> "report"
                    "Emergency Assistance" -> "urgent"
                    else -> "route"
                }, Modifier.padding(4.dp).size(48.dp))
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
