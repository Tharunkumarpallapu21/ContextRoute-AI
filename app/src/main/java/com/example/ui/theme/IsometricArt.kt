package com.example.ui.theme

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import com.example.R

/** A single visual family for semantic choices; small functional controls remain standard glyphs. */
@DrawableRes
internal fun isometricResource(key: String): Int? = when (key) {
    "location" -> R.drawable.iso_location
    "destination" -> R.drawable.iso_destination
    "context" -> R.drawable.iso_context
    "vehicle" -> R.drawable.iso_vehicle
    "road" -> R.drawable.iso_road
    "route" -> R.drawable.iso_route
    "commute" -> R.drawable.iso_commute
    "family" -> R.drawable.iso_family
    "solo" -> R.drawable.iso_solo
    "urgent" -> R.drawable.iso_urgent
    "night" -> R.drawable.iso_night
    "sightseeing" -> R.drawable.iso_sightseeing
    "bike" -> R.drawable.iso_bike
    "hatchback" -> R.drawable.iso_hatchback
    "suv" -> R.drawable.iso_suv
    "auto" -> R.drawable.iso_auto
    "bus" -> R.drawable.iso_bus
    "truck" -> R.drawable.iso_truck
    "highway" -> R.drawable.iso_highway
    "smooth" -> R.drawable.iso_smooth
    "broken" -> R.drawable.iso_broken
    "ghat" -> R.drawable.iso_ghat
    "lit" -> R.drawable.iso_lit
    "safe" -> R.drawable.iso_safe
    "fast" -> R.drawable.iso_fast
    "traffic" -> R.drawable.iso_traffic
    "toll" -> R.drawable.iso_toll
    "fuel" -> R.drawable.iso_fuel
    "home" -> R.drawable.iso_home
    "explore" -> R.drawable.iso_explore
    "report" -> R.drawable.iso_report
    "ambulance" -> R.drawable.iso_ambulance
    "hospital" -> R.drawable.iso_hospital
    "police" -> R.drawable.iso_police
    "contacts" -> R.drawable.iso_contacts
    "bookmark" -> R.drawable.iso_bookmark
    "history" -> R.drawable.iso_history
    "settings" -> R.drawable.iso_settings
    "help" -> R.drawable.iso_help
    "storage" -> R.drawable.iso_storage
    "walking" -> R.drawable.iso_walking
    "pilgrimage" -> R.drawable.iso_pilgrimage
    "access" -> R.drawable.iso_access
    "searching" -> R.drawable.iso_searching
    "offline" -> R.drawable.iso_offline
    else -> null
}

internal fun isometricKey(iconName: String, label: String = ""): String? {
    val name = iconName.substringAfterLast('.')
    val text = label.lowercase()
    // Labels distinguish options that used to share the same Material icon.
    if (text.contains("suv")) return "suv"
    if (text.contains("hatchback")) return "hatchback"
    if (text.contains("auto / cab") || text.contains("rickshaw")) return "auto"
    if (text.contains("heavy vehicle")) return "truck"
    return when (name) {
        "MyLocation" -> "location"
        "LocationOn" -> "destination"
        "Map" -> "route"
        "BusinessCenter", "Work" -> "commute"
        "Groups", "PeopleOutline", "ChildCare", "ChildFriendly" -> "family"
        "Person" -> "solo"
        "DirectionsWalk" -> "walking"
        "ErrorOutline", "Emergency", "WarningAmber", "Report" -> "urgent"
        "DarkMode" -> "night"
        "Explore" -> "sightseeing"
        "TwoWheeler" -> "bike"
        "DirectionsCar" -> "hatchback"
        "LocalTaxi", "ElectricRickshaw" -> "auto"
        "DirectionsBus" -> "bus"
        "LocalShipping" -> "truck"
        "AltRoute" -> "highway"
        "AddRoad" -> "smooth"
        "Construction" -> "broken"
        "Terrain" -> "ghat"
        "Lightbulb" -> "lit"
        "Security", "Verified", "Shield" -> "safe"
        "Timer" -> "fast"
        "Traffic" -> "traffic"
        "MoneyOff", "CurrencyRupee" -> "toll"
        "LocalGasStation" -> "fuel"
        "Home" -> "home"
        "LocalHospital" -> "hospital"
        "MedicalServices" -> "ambulance"
        "LocalPolice" -> "police"
        "Contacts", "PersonSearch" -> "contacts"
        "Bookmark", "BookmarkBorder" -> "bookmark"
        "History" -> "history"
        "Settings", "Tune" -> "settings"
        "HelpOutline", "Info" -> "help"
        "Storage" -> "storage"
        "AccountBalance" -> "pilgrimage"
        "Apartment" -> "commute"
        "Accessible", "VolunteerActivism" -> "access"
        "Directions", "Route" -> "route"
        else -> null
    }
}

@Composable
fun IsometricArt(key: String, modifier: Modifier = Modifier, contentDescription: String? = null) {
    val res = requireNotNull(isometricResource(key)) { "Unknown illustration: $key" }
    Image(painterResource(res), contentDescription, modifier, contentScale = ContentScale.Fit)
}

@Composable
fun SemanticIllustration(icon: ImageVector, modifier: Modifier = Modifier, label: String = "") {
    val key = isometricKey(icon.name, label)
    if (key != null) IsometricArt(key, modifier)
    else Icon(icon, contentDescription = null, modifier = modifier)
}
