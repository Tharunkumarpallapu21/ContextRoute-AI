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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.outlined.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.ui.map.InteractiveVectorMap
import com.example.ui.navigation.GpsBannerStatus
import com.example.ui.navigation.RoutePlannerUiState

@Composable
fun HomeMapScreen(
    uiState: RoutePlannerUiState,
    settings: AppSettingsState,
    onViewportChanged: (com.example.data.model.GeoPoint, Float) -> Unit,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onLocationPermissionResult: (Boolean) -> Unit,
    onRetryGps: () -> Unit,
    onTileLoadStatusChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        onLocationPermissionResult(granted)
    }

    Box(modifier = modifier.fillMaxSize()) {
        // Full-screen interactive vector + tile map
        InteractiveVectorMap(
            centerPoint = uiState.mapCenter,
            zoomLevel = uiState.mapZoom,
            onViewportChanged = onViewportChanged,
            userGpsLocation = uiState.userGpsLocation,
            startLocation = uiState.startSelection.coordinates,
            destinationLocation = uiState.destinationSelection.coordinates,
            hazards = uiState.localHazards,
            showOsmTiles = settings.showOsmTiles,
            allowNetworkTiles = uiState.isNetworkAvailable,
            onTileLoadStatusChanged = onTileLoadStatusChanged,
            attributionBottomPaddingDp = 14
        )

        // Floating Top Search Bar + Profile Icon + Transparent Status Pill
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .widthIn(max = 640.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Floating Top Search Bar + Profile Icon outside on Right side
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Search Bar Pill
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .testTag("home_floating_search_bar")
                        .clip(RoundedCornerShape(27.dp))
                        .clickable(onClick = onOpenSearch),
                    shape = RoundedCornerShape(27.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 3.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (uiState.destinationLocation.isNotBlank()) {
                                uiState.destinationLocation
                            } else {
                                stringResource(R.string.home_search_placeholder)
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (uiState.destinationLocation.isNotBlank()) {
                                MaterialTheme.colorScheme.onSurface
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Profile Icon OUTSIDE the search bar on the Right side
                Surface(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 3.dp
                ) {
                    IconButton(
                        onClick = onOpenProfile,
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("home_profile_button")
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = stringResource(R.string.profile_content_desc),
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Honest status banners for Permission, GPS, Network, or Map tile errors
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
            } else if (settings.showOsmTiles && !uiState.mapTilesHealthy) {
                MapStatusBanner(
                    icon = Icons.Outlined.WifiOff,
                    message = "OpenStreetMap tiles could not load right now; vector base map active.",
                    actionLabel = null,
                    onActionClick = {}
                )
            }
        }

        // Right-side Map Controls: Zoom In, Zoom Out, Recenter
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
                            onClick = onZoomIn,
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
                            onClick = onZoomOut,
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
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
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
