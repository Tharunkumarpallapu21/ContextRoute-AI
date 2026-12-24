package com.example.ui.home

import com.example.ui.theme.ContextRouteBrand
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import com.example.ui.map.TrafficLegend
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Traffic
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.profile.ProfilePhoto
import androidx.compose.ui.unit.Dp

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
    onOpenEmergency: () -> Unit = {},
    bottomOverlayPadding: Dp = 0.dp
) {
    val context = LocalContext.current
    var zoomInTrigger by remember { mutableIntStateOf(0) }
    var zoomOutTrigger by remember { mutableIntStateOf(0) }
    var recenterTrigger by remember { mutableIntStateOf(0) }
    var trafficExpanded by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
    }

    Box(modifier = modifier.fillMaxSize()) {
        HomeMapLibre(
            modifier = Modifier.fillMaxSize(),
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
            attributionBottomInset = bottomOverlayPadding + 128.dp,
            onViewportChanged = onViewportChanged
        )

        // Independent long scrim: the final stop is fully transparent, not a clipped header.
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().height(230.dp)
            .background(Brush.verticalGradient(
                0f to Color(0xFF092C64),
                0.32f to Color(0xFF0753B6).copy(alpha = 0.90f),
                0.58f to Color(0xFF237DE5).copy(alpha = 0.52f),
                0.82f to Color(0xFF368BE7).copy(alpha = 0.12f),
                1f to Color.Transparent
            )))
        // The actual map remains visible through the translucent blue scrim.
        Column(
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        ContextRouteBrand(onBlue = true, style = MaterialTheme.typography.headlineSmall)
                        Text("Context-Aware Intelligent Navigation",
                            color = Color(0xFFEAF3FF), style = MaterialTheme.typography.labelSmall)
                    }
                    Surface(shape = CircleShape, color = Color(0xFF092C64).copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.8f))) {
                        IconButton(onClick = onOpenProfile,
                            modifier = Modifier.size(48.dp).testTag("home_profile_button")) {
                            ProfilePhoto(photoUri = userProfile.photoUri, displayName = userProfile.displayName,
                                modifier = Modifier.size(34.dp).clip(CircleShape))
                        }
                    }
                }
                Surface(onClick = onOpenSearch,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("home_floating_search_bar"),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 2.dp) {
                    Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Outlined.Search, contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                        Text(uiState.destinationLocation.ifBlank { "Where do you want to go?" },
                            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Column(Modifier.fillMaxWidth().widthIn(max = 640.dp).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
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
        }

        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 16.dp + bottomOverlayPadding),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (uiState.showLiveTraffic) {
                Box {
                    Surface(onClick = { trafficExpanded = !trafficExpanded },
                        modifier = Modifier.heightIn(min = 48.dp).testTag("home_traffic_status"),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 2.dp) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Traffic, contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Traffic · " + uiState.trafficStatus.label,
                                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                        }
                    }
                    DropdownMenu(expanded = trafficExpanded, onDismissRequest = { trafficExpanded = false }) {
                        TrafficLegend(status = uiState.trafficStatus)
                    }
                }
            }
            Surface(onClick = onOpenEmergency,
                modifier = Modifier.heightIn(min = 48.dp).testTag("home_emergency_button"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.96f),
                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                shadowElevation = 2.dp) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.LocalHospital, contentDescription = null, modifier = Modifier.size(20.dp))
                    Text("Emergency", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // Map Controls: Zoom In, Zoom Out, Recenter
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 16.dp, bottom = 72.dp + bottomOverlayPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (settings.showMapZoomControls) {
                Surface(
                    modifier = Modifier.width(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shadowElevation = 2.dp
                ) {
                    Column {
                        IconButton(
                            onClick = {
                                zoomInTrigger++
                                onZoomIn()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_zoom_in_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.zoom_in_desc),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        androidx.compose.material3.HorizontalDivider(modifier = Modifier.padding(horizontal = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        IconButton(
                            onClick = {
                                zoomOutTrigger++
                                onZoomOut()
                            },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("map_zoom_out_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Remove,
                                contentDescription = stringResource(R.string.zoom_out_desc),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shadowElevation = 2.dp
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
                        .size(52.dp)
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
