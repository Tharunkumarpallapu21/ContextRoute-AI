package com.example.ui.home

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import com.example.ui.map.TrafficLegend
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.ArrowForward
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AppSettingsState
import com.example.data.model.GeoPoint
import com.example.data.model.UserProfile
import com.example.ui.map.HomeMapLibre
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState
import com.example.ui.profile.GenderAvatar

@Composable
fun HomeMapScreen(
    uiState: RoutePlannerUiState,
    settings: AppSettingsState,
    userProfile: UserProfile = UserProfile(),
    onViewportChanged: (GeoPoint, Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onRetryGps: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenExplore: () -> Unit = {},
    onOpenEmergency: () -> Unit = {}
) {
    val context = LocalContext.current
    var zoomInTrigger by remember { mutableIntStateOf(0) }
    var zoomOutTrigger by remember { mutableIntStateOf(0) }
    var recenterTrigger by remember { mutableIntStateOf(0) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
    }

    Column(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
        // Hardware accelerated native MapLibre map engine
        HomeMapLibre(
            centerPoint = uiState.mapCenter,
            zoomLevel = uiState.mapZoom,
            userGpsLocation = uiState.userGpsLocation,
            startLocation = uiState.startSelection.coordinates,
            destinationLocation = uiState.destinationSelection.coordinates,
            hazards = uiState.localHazards,
            showLiveTraffic = uiState.showLiveTraffic,
            trafficRefreshEpoch = uiState.trafficRefreshEpoch,
            zoomInTrigger = zoomInTrigger,
            zoomOutTrigger = zoomOutTrigger,
            recenterTrigger = recenterTrigger,
            onViewportChanged = onViewportChanged
        )

        // Floating Top Search Bar + Profile Icon + Banners
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                shadowElevation = 6.dp,
                color = Color(0xFF093B44)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(Color(0xFF093B44), Color(0xFF087F6D))))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.AltRoute, contentDescription = null,
                            tint = Color(0xFF91E6CC), modifier = Modifier.size(28.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.16f)) {
                            IconButton(
                                onClick = onOpenProfile,
                                modifier = Modifier.size(48.dp).testTag("home_profile_button")
                            ) {
                                GenderAvatar(
                                    gender = userProfile.effectiveGender(),
                                    modifier = Modifier.size(34.dp).clip(CircleShape)
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                            .testTag("home_floating_search_bar")
                            .clip(RoundedCornerShape(18.dp)).clickable(onClick = onOpenSearch),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = uiState.destinationLocation.ifBlank { stringResource(R.string.home_search_placeholder) },
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Icon(Icons.Outlined.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Status Banners
            when (val gps = uiState.gpsStatus) {
                GpsBannerStatus.PermissionDenied -> {
                    MapStatusBanner(
                        icon = Icons.Outlined.LocationOff,
                        message = "Location permission denied. Tap Allow to show your GPS position.",
                        actionLabel = "Allow",
                        onActionClick = {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                }
                GpsBannerStatus.GpsDisabled -> {
                    MapStatusBanner(
                        icon = Icons.Outlined.LocationOff,
                        message = "GPS is turned off on this device.",
                        actionLabel = "Turn On",
                        onActionClick = {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                            }
                        }
                    )
                }
                GpsBannerStatus.Timeout -> {
                    MapStatusBanner(
                        icon = Icons.Outlined.LocationOff,
                        message = "GPS location timed out. Move to an open area or retry.",
                        actionLabel = "Retry",
                        onActionClick = onRetryGps
                    )
                }
                is GpsBannerStatus.Unavailable -> {
                    MapStatusBanner(
                        icon = Icons.Outlined.LocationOff,
                        message = gps.message,
                        actionLabel = "Retry",
                        onActionClick = onRetryGps
                    )
                }
                else -> Unit
            }

            if (!uiState.isNetworkAvailable) {
                MapStatusBanner(
                    icon = Icons.Outlined.WifiOff,
                    message = "Offline mode: showing local vector map base. Live tiles & online routing need internet.",
                    actionLabel = null,
                    onActionClick = {}
                )
            }
        }

        // Persistent Live Traffic Legend Overlay
        if (uiState.showLiveTraffic) {
            TrafficLegend(
                status = uiState.trafficStatus,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 20.dp)
            )
        }

        // Map Controls: Zoom In, Zoom Out, Recenter
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (settings.showMapZoomControls) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 3.dp
                ) {
                    Column {
                        IconButton(
                            onClick = {
                                zoomInTrigger++
                                onZoomIn()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.zoom_in_desc),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(
                            onClick = {
                                zoomOutTrigger++
                                onZoomOut()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("map_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = stringResource(R.string.zoom_out_desc),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 3.dp
            ) {
                IconButton(
                    onClick = {
                        if (uiState.gpsStatus == GpsBannerStatus.PermissionDenied) {
                            locationPermissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        } else {
                            onRetryGps()
                            recenterTrigger++
                            onRecenter()
                        }
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("map_recenter_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MyLocation,
                        contentDescription = stringResource(R.string.recenter_map_desc),
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
        }
        // A dedicated, non-overlapping journey panel beneath the interactive map.
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            shadowElevation = 8.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onOpenSearch,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 54.dp)
                        .testTag("home_plan_journey_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF087F6D),
                    contentColor = Color.White
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Plan your journey", style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                        Icon(Icons.Outlined.ArrowForward, contentDescription = null)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HomeJourneyAction("Plan route", Icons.Outlined.AltRoute, onOpenSearch, Modifier.weight(1f))
                    HomeJourneyAction("Explore", Icons.Outlined.Explore, onOpenExplore, Modifier.weight(1f))
                    HomeJourneyAction("Emergency", Icons.Outlined.LocalHospital, onOpenEmergency,
                        Modifier.weight(1f), urgent = true)
                }
            }
        }

    }
}

@Composable
private fun HomeJourneyAction(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    urgent: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 68.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (urgent) colors.errorContainer else colors.primaryContainer,
        contentColor = if (urgent) colors.onErrorContainer else colors.onPrimaryContainer
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }
    }
}

@Composable
private fun MapStatusBanner(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String,
    actionLabel: String?,
    onActionClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (actionLabel != null) {
                TextButton(onClick = onActionClick) {
                    Text(actionLabel)
                }
            }
        }
    }
}
