package com.example.ui.travel

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessible
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.AddRoad
import androidx.compose.material.icons.outlined.AltRoute
import androidx.compose.material.icons.outlined.Apartment
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.ChildCare
import androidx.compose.material.icons.outlined.ChildFriendly
import androidx.compose.material.icons.outlined.CurrencyRupee
import androidx.compose.material.icons.outlined.DirectionsBus
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.ElectricRickshaw
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocalTaxi
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.TwoWheeler
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AssistanceRequirement
import com.example.data.model.RoutePreferenceOption
import com.example.data.model.TravelPurpose
import com.example.data.model.TravellingWithOption
import com.example.data.model.VehicleType

data class IconSelectionItem<T>(
    val value: T,
    val label: String,
    val icon: ImageVector,
    val testTag: String,
    val clarification: String? = null
)

@Composable
fun <T> IconSelectionGrid(
    items: List<IconSelectionItem<T>>,
    isSelected: (T) -> Boolean,
    onItemClick: (T) -> Unit,
    columns: Int = 3,
    modifier: Modifier = Modifier
) {
    var activeClarification by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        val rows = items.chunked(columns.coerceAtLeast(1))
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { item ->
                    val selected = isSelected(item.value)
                    IconSelectionCard(
                        label = item.label,
                        icon = item.icon,
                        selected = selected,
                        hasClarification = item.clarification != null,
                        onClick = { onItemClick(item.value) },
                        onInfoClick = item.clarification?.let { note ->
                            {
                                activeClarification = if (activeClarification == note) null else note
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag(item.testTag)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        AnimatedVisibility(visible = activeClarification != null) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Text(
                    text = activeClarification.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

@Composable
fun IconSelectionCard(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    hasClarification: Boolean = false,
    onInfoClick: (() -> Unit)? = null
) {
    val backgroundColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surface
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.outline
    }
    val iconTint = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val textColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onBackground
    }

    Surface(
        modifier = modifier
            .heightIn(min = 98.dp)
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = backgroundColor,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            if (hasClarification && onInfoClick != null) {
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = "$label information",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Surface(
                    shape = CircleShape,
                    color = if (selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                    ),
                    color = textColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun <T> IconSelectionList(
    items: List<IconSelectionItem<T>>,
    isSelected: (T) -> Boolean,
    onItemClick: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        items.forEach { item ->
            key(item.testTag) {
                TravelContextOptionRow(
                    label = item.label,
                    description = item.clarification,
                    icon = item.icon,
                    selected = isSelected(item.value),
                    onClick = { onItemClick(item.value) },
                    modifier = Modifier.testTag(item.testTag)
                )
            }
        }
    }
}

@Composable
fun TravelContextSection(
    selectedPurpose: TravelPurpose?,
    onPurposeClick: (TravelPurpose) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            IconSelectionItem(
                value = TravelPurpose.DAILY_COMMUTE,
                label = TravelPurpose.DAILY_COMMUTE.label,
                icon = Icons.Outlined.BusinessCenter,
                testTag = "context_purpose_daily_commute"
            ),
            IconSelectionItem(
                value = TravelPurpose.TOURISM,
                label = TravelPurpose.TOURISM.label,
                icon = Icons.Outlined.Explore,
                testTag = "context_purpose_tourism"
            ),
            IconSelectionItem(
                value = TravelPurpose.PILGRIMAGE,
                label = TravelPurpose.PILGRIMAGE.label,
                icon = Icons.Outlined.AccountBalance,
                testTag = "context_purpose_pilgrimage"
            ),
            IconSelectionItem(
                value = TravelPurpose.FAMILY_TRIP,
                label = TravelPurpose.FAMILY_TRIP.label,
                icon = Icons.Outlined.Groups,
                testTag = "context_purpose_family_trip"
            ),
            IconSelectionItem(
                value = TravelPurpose.WORK,
                label = TravelPurpose.WORK.label,
                icon = Icons.Outlined.Apartment,
                testTag = "context_purpose_work"
            ),
            IconSelectionItem(
                value = TravelPurpose.URGENT_TRAVEL,
                label = TravelPurpose.URGENT_TRAVEL.label,
                icon = Icons.Outlined.ErrorOutline,
                testTag = "context_purpose_urgent_travel"
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Travel Purpose",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        IconSelectionList(
            items = items,
            isSelected = { it == selectedPurpose },
            onItemClick = onPurposeClick
        )
    }
}

@Composable
fun TravellingWithSection(
    selectedOptions: Set<TravellingWithOption>,
    onOptionClick: (TravellingWithOption) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            IconSelectionItem(
                value = TravellingWithOption.SOLO,
                label = TravellingWithOption.SOLO.label,
                icon = Icons.Outlined.Person,
                testTag = "travelling_with_solo"
            ),
            IconSelectionItem(
                value = TravellingWithOption.FAMILY,
                label = TravellingWithOption.FAMILY.label,
                icon = Icons.Outlined.Groups,
                testTag = "travelling_with_family"
            ),
            IconSelectionItem(
                value = TravellingWithOption.FRIENDS,
                label = TravellingWithOption.FRIENDS.label,
                icon = Icons.Outlined.PeopleOutline,
                testTag = "travelling_with_friends"
            ),
            IconSelectionItem(
                value = TravellingWithOption.SENIORS,
                label = TravellingWithOption.SENIORS.label,
                icon = Icons.Outlined.Accessible,
                testTag = "travelling_with_seniors"
            ),
            IconSelectionItem(
                value = TravellingWithOption.CHILDREN,
                label = TravellingWithOption.CHILDREN.label,
                icon = Icons.Outlined.ChildCare,
                testTag = "travelling_with_children"
            ),
            IconSelectionItem(
                value = TravellingWithOption.GROUP,
                label = TravellingWithOption.GROUP.label,
                icon = Icons.Outlined.PeopleOutline,
                testTag = "travelling_with_group"
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Travelling With",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        IconSelectionList(
            items = items,
            isSelected = { selectedOptions.contains(it) },
            onItemClick = onOptionClick
        )
    }
}

@Composable
fun AssistanceOptionsSection(
    selectedOptions: Set<AssistanceRequirement>,
    onOptionClick: (AssistanceRequirement) -> Unit,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            IconSelectionItem(
                value = AssistanceRequirement.ACCESSIBILITY,
                label = AssistanceRequirement.ACCESSIBILITY.label,
                icon = Icons.Outlined.Accessible,
                testTag = "assistance_accessibility",
                clarification = AssistanceRequirement.ACCESSIBILITY.clarification
            ),
            IconSelectionItem(
                value = AssistanceRequirement.MOBILITY_SUPPORT,
                label = AssistanceRequirement.MOBILITY_SUPPORT.label,
                icon = Icons.Outlined.DirectionsWalk,
                testTag = "assistance_mobility",
                clarification = AssistanceRequirement.MOBILITY_SUPPORT.clarification
            ),
            IconSelectionItem(
                value = AssistanceRequirement.SENIOR_SUPPORT,
                label = AssistanceRequirement.SENIOR_SUPPORT.label,
                icon = Icons.Outlined.VolunteerActivism,
                testTag = "assistance_senior",
                clarification = AssistanceRequirement.SENIOR_SUPPORT.clarification
            ),
            IconSelectionItem(
                value = AssistanceRequirement.CHILD_ASSISTANCE,
                label = AssistanceRequirement.CHILD_ASSISTANCE.label,
                icon = Icons.Outlined.ChildFriendly,
                testTag = "assistance_child",
                clarification = AssistanceRequirement.CHILD_ASSISTANCE.clarification
            ),
            IconSelectionItem(
                value = AssistanceRequirement.PREGNANCY_SUPPORT,
                label = AssistanceRequirement.PREGNANCY_SUPPORT.label,
                icon = Icons.Outlined.Accessible,
                testTag = "assistance_pregnancy",
                clarification = AssistanceRequirement.PREGNANCY_SUPPORT.clarification
            ),
            IconSelectionItem(
                value = AssistanceRequirement.OTHER_SUPPORT,
                label = AssistanceRequirement.OTHER_SUPPORT.label,
                icon = Icons.Outlined.HelpOutline,
                testTag = "assistance_other",
                clarification = AssistanceRequirement.OTHER_SUPPORT.clarification
            )
        )
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Assistance Requirements",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(modifier = Modifier.height(10.dp))
        IconSelectionList(
            items = items,
            isSelected = { selectedOptions.contains(it) },
            onItemClick = onOptionClick
        )
    }
}

@Composable
fun VehicleSelectionGrid(
    selectedVehicle: VehicleType?,
    onVehicleClick: (VehicleType) -> Unit,
    columns: Int = 3,
    modifier: Modifier = Modifier
) {
    val items = remember {
        listOf(
            IconSelectionItem(
                value = VehicleType.TWO_WHEELER,
                label = VehicleType.TWO_WHEELER.label,
                icon = Icons.Outlined.TwoWheeler,
                testTag = "vehicle_two_wheeler"
            ),
            IconSelectionItem(
                value = VehicleType.CAR,
                label = VehicleType.CAR.label,
                icon = Icons.Outlined.DirectionsCar,
                testTag = "vehicle_car"
            ),
            IconSelectionItem(
                value = VehicleType.SUV,
                label = VehicleType.SUV.label,
                icon = Icons.Outlined.DirectionsCar,
                testTag = "vehicle_suv"
            ),
            IconSelectionItem(
                value = VehicleType.HEAVY_VEHICLE,
                label = VehicleType.HEAVY_VEHICLE.label,
                icon = Icons.Outlined.DirectionsBus,
                testTag = "vehicle_heavy"
            ),
            IconSelectionItem(
                value = VehicleType.AUTO,
                label = VehicleType.AUTO.label,
                icon = Icons.Outlined.ElectricRickshaw,
                testTag = "vehicle_auto"
            ),
            IconSelectionItem(
                value = VehicleType.TAXI,
                label = VehicleType.TAXI.label,
                icon = Icons.Outlined.LocalTaxi,
                testTag = "vehicle_taxi"
            ),
            IconSelectionItem(
                value = VehicleType.BUS,
                label = VehicleType.BUS.label,
                icon = Icons.Outlined.DirectionsBus,
                testTag = "vehicle_bus"
            ),
            IconSelectionItem(
                value = VehicleType.WALKING,
                label = VehicleType.WALKING.label,
                icon = Icons.Outlined.DirectionsWalk,
                testTag = "vehicle_walking"
            )
        )
    }

    IconSelectionGrid(
        items = items,
        isSelected = { it == selectedVehicle },
        onItemClick = onVehicleClick,
        columns = columns,
        modifier = modifier
    )
}

@Composable
fun RoutePreferenceGrid(
    selectedPreferences: Set<RoutePreferenceOption>,
    selectedVehicle: VehicleType?,
    onPreferenceClick: (RoutePreferenceOption) -> Unit,
    columns: Int = 2,
    modifier: Modifier = Modifier
) {
    val isWalking = selectedVehicle == VehicleType.WALKING
    val allItems = remember {
        listOf(
            IconSelectionItem(
                value = RoutePreferenceOption.AVOID_TOLLS,
                label = RoutePreferenceOption.AVOID_TOLLS.label,
                icon = Icons.Outlined.CurrencyRupee,
                testTag = "route_pref_avoid_tolls",
                clarification = RoutePreferenceOption.AVOID_TOLLS.clarification
            ),
            IconSelectionItem(
                value = RoutePreferenceOption.AVOID_HIGHWAYS,
                label = RoutePreferenceOption.AVOID_HIGHWAYS.label,
                icon = Icons.Outlined.AltRoute,
                testTag = "route_pref_avoid_highways",
                clarification = RoutePreferenceOption.AVOID_HIGHWAYS.clarification
            ),
            IconSelectionItem(
                value = RoutePreferenceOption.BETTER_ROAD_QUALITY,
                label = RoutePreferenceOption.BETTER_ROAD_QUALITY.label,
                icon = Icons.Outlined.AddRoad,
                testTag = "route_pref_road_quality",
                clarification = RoutePreferenceOption.BETTER_ROAD_QUALITY.clarification
            ),
            IconSelectionItem(
                value = RoutePreferenceOption.ACCESSIBILITY_SUPPORT,
                label = RoutePreferenceOption.ACCESSIBILITY_SUPPORT.label,
                icon = Icons.Outlined.Accessible,
                testTag = "route_pref_accessibility",
                clarification = RoutePreferenceOption.ACCESSIBILITY_SUPPORT.clarification
            )
        )
    }

    val visibleItems = remember(isWalking) {
        if (isWalking) {
            allItems.filterNot { it.value.requiresMotorVehicle }
        } else {
            allItems
        }
    }

    Column(modifier = modifier.fillMaxWidth()) {
        IconSelectionGrid(
            items = visibleItems,
            isSelected = { selectedPreferences.contains(it) },
            onItemClick = onPreferenceClick,
            columns = columns
        )
        if (isWalking) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Toll and highway preferences are hidden while Walking is selected.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun vehicleIconFor(vehicle: VehicleType?): ImageVector {
    return when (vehicle) {
        VehicleType.TWO_WHEELER -> Icons.Outlined.TwoWheeler
        VehicleType.CAR -> Icons.Outlined.DirectionsCar
        VehicleType.SUV -> Icons.Outlined.DirectionsCar
        VehicleType.HEAVY_VEHICLE -> Icons.Outlined.DirectionsBus
        VehicleType.AUTO -> Icons.Outlined.ElectricRickshaw
        VehicleType.TAXI -> Icons.Outlined.LocalTaxi
        VehicleType.BUS -> Icons.Outlined.DirectionsBus
        VehicleType.WALKING -> Icons.Outlined.DirectionsWalk
        null -> Icons.Outlined.DirectionsCar
    }
}

fun purposeIconFor(purpose: TravelPurpose?): ImageVector {
    return when (purpose) {
        TravelPurpose.DAILY_COMMUTE -> Icons.Outlined.BusinessCenter
        TravelPurpose.TOURISM -> Icons.Outlined.Explore
        TravelPurpose.PILGRIMAGE -> Icons.Outlined.AccountBalance
        TravelPurpose.FAMILY_TRIP -> Icons.Outlined.Groups
        TravelPurpose.WORK -> Icons.Outlined.Apartment
        TravelPurpose.URGENT_TRAVEL -> Icons.Outlined.ErrorOutline
        TravelPurpose.NIGHT_TRAVEL -> Icons.Outlined.AccessTime
        null -> Icons.Outlined.Explore
    }
}
