package com.example.ui.explore

import com.example.ui.theme.RouteHeader
import com.example.ui.theme.PureWhite
import com.example.ui.assets.PremiumAsset
import com.example.ui.assets.PremiumImage
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Attractions
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.EditLocationAlt
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalGasStation
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.LocalParking
import androidx.compose.material.icons.outlined.LocationCity
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.LocationHelper
import com.example.data.model.ManualCityLocation
import com.example.data.model.NearbyFacilityCategory
import com.example.data.model.NearbyPlace

@Composable
fun NearbyPlacesScreen(
    uiState: NearbyPlacesUiState,
    onBackClick: () -> Unit,
    onLocationPermissionResult: () -> Unit,
    onSelectManualCity: (ManualCityLocation) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSelectCategory: (NearbyFacilityCategory) -> Unit,
    onPlanRouteClick: (NearbyPlace) -> Unit,
    onOpenDestinationDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCityPickerSheet by remember { mutableStateOf(false) }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        onLocationPermissionResult()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RouteHeader)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nearby_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.back_content_desc),
                        tint = PureWhite
                    )
                }
                Text(
                    text = stringResource(R.string.nearby_places_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
                TextButton(
                    onClick = { showCityPickerSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nearby_change_city_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.EditLocationAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (uiState.locationSource is NearbyLocationSource.ManualCity) {
                            stringResource(R.string.change_city)
                        } else {
                            "Select City"
                        }
                    )
                }
            }

            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
            )

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                }
            } else {
                NearbyPlacesSection(
                    uiState = uiState,
                    onEnableLocation = {
                        locationPermissionLauncher.launch(
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    },
                    onOpenCityPicker = { showCityPickerSheet = true },
                    onSelectQuickCity = onSelectManualCity,
                    onUseDeviceLocation = onUseDeviceLocation,
                    onSelectCategory = onSelectCategory,
                    onPlanRouteClick = onPlanRouteClick,
                    onOpenDestinationDetails = onOpenDestinationDetails,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }

    if (showCityPickerSheet) {
        ManualCityPickerSheet(
            cities = uiState.availableCities,
            selectedCity = (uiState.locationSource as? NearbyLocationSource.ManualCity)?.city,
            onSelectCity = { city ->
                onSelectManualCity(city)
                showCityPickerSheet = false
            },
            onDismiss = { showCityPickerSheet = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NearbyPlacesSection(
    uiState: NearbyPlacesUiState,
    onEnableLocation: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onSelectQuickCity: (ManualCityLocation) -> Unit,
    onUseDeviceLocation: () -> Unit,
    onSelectCategory: (NearbyFacilityCategory) -> Unit,
    onPlanRouteClick: (NearbyPlace) -> Unit,
    onOpenDestinationDetails: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.testTag("nearby_places_list"),
        contentPadding = PaddingValues(top = 14.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "location_status") {
            NearbyLocationStatusBanner(
                uiState = uiState,
                onEnableLocation = onEnableLocation,
                onOpenCityPicker = onOpenCityPicker,
                onUseDeviceLocation = onUseDeviceLocation,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }

        item(key = "demo_notice") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.nearby_demo_notice),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = NearbyFacilityCategory.entries,
                    key = { it.name }
                ) { category ->
                    val selected = uiState.selectedCategory == category
                    FilterChip(
                        selected = selected,
                        onClick = { onSelectCategory(category) },
                        leadingIcon = if (category != NearbyFacilityCategory.ALL) {
                            {
                                val asset = categoryAsset(category)
                                if (asset != null) {
                                    PremiumImage(
                                        asset = asset,
                                        contentDescription = null,
                                        modifier = Modifier.size(24.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = categoryIcon(category),
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else null,
                        label = { Text(category.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("nearby_chip_${category.name}")
                    )
                }
            }
        }

        if (uiState.locationSource is NearbyLocationSource.None) {
            item(key = "manual_city_fallback_prompt") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .testTag("nearby_manual_fallback_card"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Location needed for nearby places",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Text(
                            text = "Nearby results and km distances are only shown with a valid location. Enable device location or pick an Indian city below.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!uiState.hasLocationPermission) {
                            Button(
                                onClick = onEnableLocation,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("nearby_enable_location_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(R.string.enable_location))
                            }
                        }

                        Text(
                            text = stringResource(R.string.choose_city_fallback),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.availableCities.take(6).forEach { city ->
                                OutlinedButton(
                                    onClick = { onSelectQuickCity(city) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("nearby_quick_city_${city.id}")
                                ) {
                                    Text(city.cityName)
                                }
                            }
                        }
                    }
                }
            }
        } else if (uiState.places.isEmpty()) {
            item(key = "nearby_empty") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.nearby_empty_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.nearby_empty_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(
                items = uiState.places,
                key = { it.place.placeId }
            ) { item ->
                NearbyPlaceCard(
                    item = item,
                    onPlanRouteClick = { onPlanRouteClick(item.place) },
                    onOpenDetails = item.place.linkedDestinationId?.let { destId ->
                        { onOpenDestinationDetails(destId) }
                    },
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun NearbyLocationStatusBanner(
    uiState: NearbyPlacesUiState,
    onEnableLocation: () -> Unit,
    onOpenCityPicker: () -> Unit,
    onUseDeviceLocation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (title, subtitle) = when (val src = uiState.locationSource) {
        is NearbyLocationSource.DeviceGps -> {
            "Using Device Location" to "Distances in km are calculated from your current GPS coordinates."
        }
        is NearbyLocationSource.ManualCity -> {
            "Location: ${src.city.displayName}" to "Manual city fallback active • Distances calculated from city centre."
        }
        NearbyLocationSource.None -> {
            val sub = if (uiState.hasLocationPermission) {
                "Device GPS fix unavailable. Select an Indian city below."
            } else {
                "Location permission is off. Enable location or pick a city."
            }
            "Location Not Set" to sub
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (uiState.locationSource is NearbyLocationSource.DeviceGps) {
                    Icons.Outlined.MyLocation
                } else {
                    Icons.Outlined.LocationCity
                },
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (uiState.locationSource is NearbyLocationSource.ManualCity && uiState.hasDeviceGpsFix) {
                TextButton(onClick = onUseDeviceLocation) {
                    Text(stringResource(R.string.use_device_location))
                }
            } else if (uiState.locationSource is NearbyLocationSource.None) {
                TextButton(
                    onClick = if (!uiState.hasLocationPermission) onEnableLocation else onOpenCityPicker
                ) {
                    Text(if (!uiState.hasLocationPermission) "Enable" else "Pick City")
                }
            }
        }
    }
}

@Composable
private fun NearbyPlaceCard(
    item: NearbyPlaceItem,
    onPlanRouteClick: () -> Unit,
    onOpenDetails: (() -> Unit)?,
    modifier: Modifier = Modifier
) {
    val place = item.place
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nearby_place_card_${place.placeId}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    val asset = categoryAsset(place.category)
                    if (asset != null) {
                        PremiumImage(
                            asset = asset,
                            contentDescription = place.category.label,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(24.dp)
                        )
                    } else {
                        Icon(
                            imageVector = categoryIcon(place.category),
                            contentDescription = place.category.label,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = place.category.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = LocationHelper.formatDistanceKm(item.distanceKm),
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${place.address}, ${place.city}, ${place.state}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!place.facilityNote.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${place.facilityNote} • Local demo",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                if (onOpenDetails != null) {
                    OutlinedButton(
                        onClick = onOpenDetails,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(stringResource(R.string.view_details))
                    }
                }
                Button(
                    onClick = onPlanRouteClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("nearby_plan_route_${place.placeId}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.plan_route))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManualCityPickerSheet(
    cities: List<ManualCityLocation>,
    selectedCity: ManualCityLocation?,
    onSelectCity: (ManualCityLocation) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.choose_city_fallback),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Distances to local demo facilities will be calculated from the selected city centre.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                cities.forEach { city ->
                    val isSelected = selectedCity?.id == city.id
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectCity(city) }
                            .testTag("city_picker_item_${city.id}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = BorderStroke(
                            width = 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = city.cityName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = city.state,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAsset(category: NearbyFacilityCategory): PremiumAsset? {
    return when (category) {
        NearbyFacilityCategory.TOURIST_ATTRACTIONS -> PremiumAsset.SIGHTSEEING
        NearbyFacilityCategory.RESTAURANTS_FOOD -> PremiumAsset.NEARBY_RESTAURANT
        NearbyFacilityCategory.HOSPITALS -> PremiumAsset.HOSPITAL_BUILDING
        NearbyFacilityCategory.FUEL_STATIONS -> PremiumAsset.FUEL_EV_STATION
        NearbyFacilityCategory.PARKING -> PremiumAsset.NEARBY_PARKING
        else -> null
    }
}

private fun categoryIcon(category: NearbyFacilityCategory): ImageVector {
    return when (category) {
        NearbyFacilityCategory.ALL -> Icons.Outlined.Storefront
        NearbyFacilityCategory.TOURIST_ATTRACTIONS -> Icons.Outlined.Attractions
        NearbyFacilityCategory.RESTAURANTS_FOOD -> Icons.Outlined.Restaurant
        NearbyFacilityCategory.HOSPITALS -> Icons.Outlined.LocalHospital
        NearbyFacilityCategory.FUEL_STATIONS -> Icons.Outlined.LocalGasStation
        NearbyFacilityCategory.PARKING -> Icons.Outlined.LocalParking
        NearbyFacilityCategory.OTHER_FACILITIES -> Icons.Outlined.Storefront
        else -> Icons.Outlined.Storefront
    }
}
