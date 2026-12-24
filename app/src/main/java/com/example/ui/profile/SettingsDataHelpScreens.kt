package com.example.ui.profile

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.Image
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ContextRouteCard
import com.example.BuildConfig
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.model.AppearanceMode

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    uiState: ProfileUiState,
    onBackClick: () -> Unit,
    onAppearanceModeSelected: (AppearanceMode) -> Unit,
    onToggleOsmTiles: (Boolean) -> Unit,
    onToggleZoomControls: (Boolean) -> Unit,
    onOpenVehiclePreferences: () -> Unit,
    onOpenTravelPreferences: () -> Unit,
    onOpenOfflineData: () -> Unit,
    onOpenHelpAbout: () -> Unit,
    onRefreshPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) { onRefreshPermissions() }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(R.string.settings_title),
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
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "appearance") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Appearance",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                AppearanceMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = uiState.settings.appearanceMode == mode,
                                        onClick = { onAppearanceModeSelected(mode) },
                                        label = { Text(mode.label) },
                                        modifier = Modifier.testTag("appearance_${mode.id}")
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "map_settings") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Map Display",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("OpenStreetMap raster tiles", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "Overlay live OSM map tiles when online (vector base remains active offline).",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.showOsmTiles,
                                    onCheckedChange = onToggleOsmTiles
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("On-screen zoom buttons", style = MaterialTheme.typography.bodyLarge)
                                    Text(
                                        text = "Show + / - zoom controls alongside pinch-to-zoom on Home map.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.settings.showMapZoomControls,
                                    onCheckedChange = onToggleZoomControls
                                )
                            }
                        }
                    }
                }

                item(key = "permissions") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Permissions Status",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Location permission: ${if (uiState.hasLocationPermission) "Granted" else "Denied / Not granted"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Device GPS service: ${if (uiState.isLocationEnabled) "Enabled" else "Turned off"}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Text(
                                text = "Photos: Uses Android system Photo Picker (zero broad storage permission required).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                        Uri.fromParts("package", context.packageName, null)
                                    )
                                    runCatching { context.startActivity(intent) }
                                }
                            ) {
                                Text("Open Android App Settings")
                            }
                        }
                    }
                }

                item(key = "shortcuts") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SettingsNavItem("Vehicle Preferences", "Configure your primary travel mode", onOpenVehiclePreferences)
                        SettingsNavItem("Travel Preferences", "Configure tolls, highways & accessibility options", onOpenTravelPreferences)
                        SettingsNavItem(
                            "Offline & Data Management",
                            "Manage saved places, search history, local reports & tile cache",
                            onOpenOfflineData,
                            modifier = Modifier.testTag("settings_offline_data_link")
                        )
                        SettingsNavItem("Help & About", "Attribution, data sources & privacy", onOpenHelpAbout)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsNavItem(
    title: String,
    subtitle: String,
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
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onBackground)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineDataScreen(
    uiState: ProfileUiState,
    onBackClick: () -> Unit,
    onClearSavedPlaces: () -> Unit,
    onClearRecentSearches: () -> Unit,
    onClearHazardReports: () -> Unit,
    onClearTileCache: () -> Unit,
    onRefreshStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingAction by remember { mutableStateOf<Pair<String, () -> Unit>?>(null) }
    LaunchedEffect(Unit) { onRefreshStats() }

    pendingAction?.let { (title, action) ->
        AlertDialog(
            onDismissRequest = { pendingAction = null },
            title = { Text(title) },
            text = { Text("This action permanently removes the selected local data from this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        action()
                        pendingAction = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Clear")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAction = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(R.string.offline_data_title),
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
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "saved_count") {
                    DataMetricRow(
                        title = "Saved Destinations",
                        detail = "${uiState.savedDestinations.size} place(s) persisted in DataStore",
                        clearEnabled = uiState.savedDestinations.isNotEmpty(),
                        onClearClick = {
                            pendingAction = "Clear Saved Places?" to onClearSavedPlaces
                        }
                    )
                }

                item(key = "recent_count") {
                    DataMetricRow(
                        title = "Recent Searches",
                        detail = "${uiState.recentSearches.size} entry(ies) persisted in DataStore",
                        clearEnabled = uiState.recentSearches.isNotEmpty(),
                        onClearClick = {
                            pendingAction = "Clear Recent Searches?" to onClearRecentSearches
                        }
                    )
                }

                item(key = "reports_count") {
                    DataMetricRow(
                        title = "Local Road Hazard Reports & Photos",
                        detail = "${uiState.hazardReportCount} report(s) • ${IndiaFormatters.formatBytes(uiState.photoStorageBytes)} in attached photos",
                        clearEnabled = uiState.hazardReportCount > 0 || uiState.photoStorageBytes > 0L,
                        onClearClick = {
                            pendingAction = "Clear Local Hazard Reports?" to onClearHazardReports
                        }
                    )
                }

                item(key = "tile_cache") {
                    DataMetricRow(
                        title = "OpenStreetMap Tile Cache",
                        detail = "${IndiaFormatters.formatBytes(uiState.osmTileCacheBytes)} cached on disk",
                        clearEnabled = uiState.osmTileCacheBytes > 0L,
                        onClearClick = {
                            pendingAction = "Clear Map Tile Cache?" to onClearTileCache
                        }
                    )
                }

                item(key = "offline_scope_info") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Offline vs Online Capabilities",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "• Works offline: Explore 27 Indian demo destinations, 34 nearby demo facilities, local emergency directory, saved places, recent searches, local hazard reports, vector base map, and previously cached tiles.\n• Requires internet: Live OpenStreetMap search, reverse geocoding, OSRM routing, and uncached map tiles.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DataMetricRow(
    title: String,
    detail: String,
    clearEnabled: Boolean,
    onClearClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Storage,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            OutlinedButton(
                onClick = onClearClick,
                enabled = clearEnabled
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Clear")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HelpAboutScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = stringResource(R.string.help_about_title),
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
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "about_app") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = com.example.R.drawable.ic_contextroute_logo),
                                contentDescription = "ContextRoute AI Logo",
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(16.dp)),
                                contentScale = ContentScale.Fit
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "ContextRoute AI",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "Version ${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Context-Aware Intelligent Route Recommendation System for Personalized and Safety-Aware Travel Planning across India.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Start
                            )
                        }
                    }
                }

                item(key = "help_topics") {
                    InfoCard(
                        icon = Icons.Outlined.Info,
                        title = "Help Topics",
                        body = "1. Route Planning: Search your starting point and destination or pin either on the interactive map, then compare OSRM routes alongside your Travel Context, Vehicle, and Route Preferences.\n2. Road Hazard Reporting: Log hazards locally with optional GPS/map pin and Photo Picker images. Saved reports appear in your history and along nearby routes.\n3. Emergency Assistance: Tap Call 112 to open your phone dialer with India's national emergency helpline."
                    )
                }

                item(key = "data_limitations") {
                    InfoCard(
                        icon = Icons.Outlined.Info,
                        title = "Data Classification & Limitations",
                        body = "• Provider data: Real OpenStreetMap Nominatim search/reverse geocoding and OSRM route geometry/ETA when online.\n• Community-reported data: Road hazards saved locally on this device by you.\n• Local demo data: Bundled Pan-India destinations, nearby facilities, and emergency facility directory (operating hours & unverified local numbers are not claimed).\n• Unavailable: Live traffic congestion, official road-surface quality ratings, real-time toll fee ₹ calculations, and server-verified hazard sync are not active in this local-first release."
                    )
                }

                item(key = "attribution") {
                    InfoCard(
                        icon = Icons.Outlined.Info,
                        title = "Map & Routing Attribution",
                        body = "Map tiles & geographic data: © OpenStreetMap contributors (openstreetmap.org/copyright).\nRouting engine interface: OSRM (router.project-osrm.org) subject to public demo service limits.\nGeocoding interface: OpenStreetMap Nominatim."
                    )
                }

                item(key = "use_terms") {
                    InfoCard(
                        icon = Icons.Outlined.Info,
                        title = "Use & limitations",
                        body = "Route times and safety recommendations are estimates, not guarantees. Follow road signs, closures and official emergency instructions. Use the app only when safe. Catalog listings may be incomplete or outdated. The current app does not offer purchases or subscriptions."
                    )
                }
                item(key = "data_controls") {
                    InfoCard(
                        icon = Icons.Outlined.Security,
                        title = "Manage your data",
                        body = "Remove your photo or name in Profile. Clear saved places, recent searches, hazard history and map caches in Offline & Data. Android Settings also lets you clear the app's device data. Clearing device data does not automatically erase records already sent to external providers or a server."
                    )
                }
                item(key = "privacy") {
                    InfoCard(
                        icon = Icons.Outlined.Security,
                        title = "Privacy notice",
                        body = "Location and place searches may be sent to online map, geocoding, routing or traffic providers to answer your request. During active navigation, a location foreground service may continue while the screen is not visible. Profile photos selected from your device are stored in app-private storage. If you choose an emergency contact, its name and number are stored on the device. Sharing your location opens the system share chooser. Saved places, search history and local hazard reports are stored on the device. Android permission settings control access. No mandatory sign-in."
                    )
                }
            }
        }
    }
}

@Composable
private fun InfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    ContextRouteCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
