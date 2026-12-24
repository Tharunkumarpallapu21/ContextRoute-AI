package com.example.ui.route

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.premiumHeader
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.IndiaFormatters
import com.example.data.local.LocationHelper
import com.example.data.model.AppSettingsState
import com.example.data.model.GeoPoint
import com.example.data.model.RoutingResult
import com.example.data.model.TravelPreferencesState
import com.example.ui.map.InteractiveVectorMap
import com.example.ui.navigation.RoutePlannerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePreviewScreen(
    uiState: RoutePlannerUiState,
    travelPrefs: TravelPreferencesState,
    settings: AppSettingsState,
    onBackClick: () -> Unit,
    onEditLocations: () -> Unit,
    onChangeRoute: () -> Unit,
    onStartNavigation: () -> Unit,
    onViewportChanged: (GeoPoint, Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val route = uiState.selectedRoute
    val routes = (uiState.routingResult as? RoutingResult.Success)?.routes.orEmpty()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                modifier = Modifier.premiumHeader(),
                windowInsets = WindowInsets(0, 0, 0, 0),
                title = {
                    Text(
                        text = "Route Preview",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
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
        ) {
            // Top ~58% map preview
            InteractiveVectorMap(
                centerPoint = uiState.mapCenter,
                zoomLevel = uiState.mapZoom,
                onViewportChanged = onViewportChanged,
                userGpsLocation = uiState.userGpsLocation,
                startLocation = uiState.startSelection.coordinates,
                destinationLocation = uiState.destinationSelection.coordinates,
                routes = routes,
                selectedRouteIndex = uiState.selectedRouteIndex,
                hazards = uiState.localHazards,
                showOsmTiles = settings.showOsmTiles,
                allowNetworkTiles = uiState.isNetworkAvailable,
                attributionBottomPaddingDp = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.62f)
            )

            // Bottom ~42% route summary sheet
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.38f),
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (route != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${IndiaFormatters.formatEtaMinutes(route.durationMinutes)} (${LocationHelper.formatDistanceKm(route.distanceKm)})",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = route.routeLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.End,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // From / To Address Block
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "From: ${uiState.startingLocation.ifBlank { "GPS Location" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = "To: ${uiState.destinationLocation}",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }

                        val contextParts = listOfNotNull(
                            travelPrefs.selectedVehicle?.label,
                            travelPrefs.selectedPurpose?.label
                        )
                        if (contextParts.isNotEmpty()) {
                            Text(
                                text = "Profile: ${contextParts.joinToString(" • ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Secondary Action Buttons Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onEditLocations,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit Locations", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onChangeRoute,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Change Route", maxLines = 1)
                            }
                        }
                    }

                    // Primary Navigation CTA Button
                    Button(
                        onClick = onStartNavigation,
                        enabled = route != null,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("start_navigation_button")
                    ) {
                        Icon(Icons.Filled.Navigation, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Start Navigation",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
