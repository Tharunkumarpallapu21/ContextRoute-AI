package com.example.ui.assets

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.example.R

/**
 * Native Android registry for the 59 premium ContextRoute 3D illustrations.
 * Asset filenames and descriptive metadata are preserved from the web registry.
 */
enum class PremiumAsset(
    val id: String,
    @DrawableRes val drawableRes: Int,
    val alt: String,
    val sourceFile: String,
    val reusableFor: List<String>,
) {
    EMERGENCY_HELP(
        id = "emergency_help",
        drawableRes = R.drawable.ic_3d_emergency_help,
        alt = "Emergency assistance ambulance, medical shield, siren beacon, and call pin",
        sourceFile = "WhatsApp_Image_2026-12-24_at_10.16.32_PM_bf30ccd9.jpeg",
        reusableFor = listOf("Emergency Help alert card", "Emergency Assistance hero"),
    ),
    ROAD_PREFERENCES_HERO(
        id = "road_preferences_hero",
        drawableRes = R.drawable.ic_3d_road_preferences_hero,
        alt = "3D illustration for road preferences hero banner",
        sourceFile = "ic_3d_road_preferences_hero.webp",
        reusableFor = listOf("Road Preferences header", "Route Wizard road options"),
    ),
    VEHICLES_HERO(
        id = "vehicles_hero",
        drawableRes = R.drawable.ic_3d_vehicles_hero,
        alt = "3D illustration representing vehicle choices",
        sourceFile = "ic_3d_vehicles_hero.webp",
        reusableFor = listOf("Vehicle Selection hero", "Transport Mode wizard"),
    ),
    DAILY_COMMUTE(
        id = "daily_commute",
        drawableRes = R.drawable.ic_3d_daily_commute,
        alt = "3D illustration representing daily office and urban commute",
        sourceFile = "ic_3d_daily_commute.webp",
        reusableFor = listOf("Daily Commute preference card", "Workplace commute selector"),
    ),
    COLLEGE_COMMUTE(
        id = "college_commute",
        drawableRes = R.drawable.ic_3d_college_commute,
        alt = "3D illustration for student and college campus commute",
        sourceFile = "ic_3d_college_commute.webp",
        reusableFor = listOf("College Commute preference card", "Student travel options"),
    ),
    WEEKEND_TRIP(
        id = "weekend_trip",
        drawableRes = R.drawable.ic_3d_weekend_trip,
        alt = "3D illustration for weekend getaway trips",
        sourceFile = "ic_3d_weekend_trip.webp",
        reusableFor = listOf("Weekend Getaways category", "Short trips planner"),
    ),
    FAMILY_TRIP(
        id = "family_trip",
        drawableRes = R.drawable.ic_3d_family_trip,
        alt = "3D illustration for family vacations and group trips",
        sourceFile = "ic_3d_family_trip.webp",
        reusableFor = listOf("Family Trip preference", "Group travel selector"),
    ),
    PILGRIMAGE_FAMILY(
        id = "pilgrimage_family",
        drawableRes = R.drawable.ic_3d_pilgrimage_family,
        alt = "3D illustration for religious pilgrimage and temple trips",
        sourceFile = "ic_3d_pilgrimage_family.webp",
        reusableFor = listOf("Temples & Pilgrimage category", "Spiritual journey travel preference"),
    ),
    SIGHTSEEING(
        id = "sightseeing",
        drawableRes = R.drawable.ic_3d_sightseeing,
        alt = "3D illustration for tourist sightseeing and exploration",
        sourceFile = "ic_3d_sightseeing.webp",
        reusableFor = listOf("Tourist Places category", "Sightseeing travel preference"),
    ),
    ECO_TRAVEL(
        id = "eco_travel",
        drawableRes = R.drawable.ic_3d_eco_travel,
        alt = "3D illustration for eco-friendly and green travel",
        sourceFile = "ic_3d_eco_travel.webp",
        reusableFor = listOf("Eco Travel preference card", "Green routing options"),
    ),
    NIGHT_TRAVEL(
        id = "night_travel",
        drawableRes = R.drawable.ic_3d_night_travel,
        alt = "3D illustration for late night travel and safe routing",
        sourceFile = "ic_3d_night_travel.webp",
        reusableFor = listOf("Night Travel preference card", "Safety routing options"),
    ),
    SOLO_TRAVEL(
        id = "solo_travel",
        drawableRes = R.drawable.ic_3d_solo_travel,
        alt = "3D illustration for solo traveler routes",
        sourceFile = "ic_3d_solo_travel.webp",
        reusableFor = listOf("Solo Travel preference card", "Independent trip planner"),
    ),
    VEHICLE_CAR(
        id = "vehicle_car",
        drawableRes = R.drawable.ic_3d_vehicle_car,
        alt = "3D illustration of a personal car",
        sourceFile = "ic_3d_vehicle_car.webp",
        reusableFor = listOf("Car Vehicle selection card", "Drive mode option"),
    ),
    VEHICLE_TWO_WHEELER(
        id = "vehicle_two_wheeler",
        drawableRes = R.drawable.ic_3d_vehicle_two_wheeler,
        alt = "3D illustration of a motorcycle or scooter two-wheeler",
        sourceFile = "ic_3d_vehicle_two_wheeler.webp",
        reusableFor = listOf("Two Wheeler Vehicle selection card", "Bike mode option"),
    ),
    VEHICLE_AUTO(
        id = "vehicle_auto",
        drawableRes = R.drawable.ic_3d_vehicle_auto,
        alt = "3D illustration of an auto rickshaw",
        sourceFile = "ic_3d_vehicle_auto.webp",
        reusableFor = listOf("Auto Rickshaw Vehicle selection card", "Local transit option"),
    ),
    VEHICLE_BUS(
        id = "vehicle_bus",
        drawableRes = R.drawable.ic_3d_vehicle_bus,
        alt = "3D illustration of a passenger bus",
        sourceFile = "ic_3d_vehicle_bus.webp",
        reusableFor = listOf("Bus Transit Vehicle selection card", "Public transport option"),
    ),
    VEHICLE_SUV(
        id = "vehicle_suv",
        drawableRes = R.drawable.ic_3d_vehicle_suv,
        alt = "3D illustration of a sport utility vehicle SUV",
        sourceFile = "ic_3d_vehicle_suv.webp",
        reusableFor = listOf("SUV Vehicle selection card", "Heavy vehicle option"),
    ),
    PRIORITY_FASTEST(
        id = "priority_fastest",
        drawableRes = R.drawable.ic_3d_priority_fastest,
        alt = "3D illustration for fastest time route priority",
        sourceFile = "ic_3d_priority_fastest.webp",
        reusableFor = listOf("Fastest Route preference card", "Priority selection wizard"),
    ),
    PRIORITY_SAFEST(
        id = "priority_safest",
        drawableRes = R.drawable.ic_3d_priority_safest,
        alt = "3D illustration for safest route priority",
        sourceFile = "ic_3d_priority_safest.webp",
        reusableFor = listOf("Safest Route preference card", "Priority selection wizard"),
    ),
    PRIORITY_AVOID_TOLLS(
        id = "priority_avoid_tolls",
        drawableRes = R.drawable.ic_3d_priority_avoid_tolls,
        alt = "3D illustration for toll-free route preference",
        sourceFile = "ic_3d_priority_avoid_tolls.webp",
        reusableFor = listOf("Avoid Tolls preference card", "Budget route selector"),
    ),
    FUEL_EFFICIENT(
        id = "fuel_efficient",
        drawableRes = R.drawable.ic_3d_fuel_efficient,
        alt = "3D illustration for fuel efficient eco routing",
        sourceFile = "ic_3d_fuel_efficient.webp",
        reusableFor = listOf("Fuel Efficient preference card", "Eco routing selector"),
    ),
    ROAD_SMOOTH_PAVED(
        id = "road_smooth_paved",
        drawableRes = R.drawable.ic_3d_road_smooth_paved,
        alt = "3D illustration for smooth paved road preference",
        sourceFile = "ic_3d_road_smooth_paved.webp",
        reusableFor = listOf("Smooth Roads preference card", "Road quality filter"),
    ),
    ROAD_WELL_LIT(
        id = "road_well_lit",
        drawableRes = R.drawable.ic_3d_road_well_lit,
        alt = "3D illustration for well-lit street routing",
        sourceFile = "ic_3d_road_well_lit.webp",
        reusableFor = listOf("Well Lit Roads preference card", "Night travel safety filter"),
    ),
    ROAD_HIGHWAYS(
        id = "road_highways",
        drawableRes = R.drawable.ic_3d_road_highways,
        alt = "3D illustration for multi-lane national highways",
        sourceFile = "ic_3d_road_highways.webp",
        reusableFor = listOf("Prefer Highways option", "Expressway route filter"),
    ),
    ROAD_AVOID_GHATS(
        id = "road_avoid_ghats",
        drawableRes = R.drawable.ic_3d_road_avoid_ghats,
        alt = "3D illustration for avoiding steep mountain ghat roads",
        sourceFile = "ic_3d_road_avoid_ghats.webp",
        reusableFor = listOf("Avoid Ghats preference card", "Mountain safety filter"),
    ),
    ROAD_AVOID_NARROW(
        id = "road_avoid_narrow",
        drawableRes = R.drawable.ic_3d_road_avoid_narrow,
        alt = "3D illustration for avoiding narrow city lanes",
        sourceFile = "ic_3d_road_avoid_narrow.webp",
        reusableFor = listOf("Avoid Narrow Roads preference card", "Wide road routing filter"),
    ),
    STARTING_POINT(
        id = "starting_point",
        drawableRes = R.drawable.ic_3d_starting_point,
        alt = "3D illustration for journey starting location pin",
        sourceFile = "ic_3d_starting_point.webp",
        reusableFor = listOf("Origin location picker", "Route Wizard start pin"),
    ),
    DESTINATION_PIN(
        id = "destination_pin",
        drawableRes = R.drawable.ic_3d_destination_pin,
        alt = "3D illustration for destination map pin",
        sourceFile = "ic_3d_destination_pin.webp",
        reusableFor = listOf("Destination location picker", "Route Details target pin"),
    ),
    CURRENT_LOCATION(
        id = "current_location",
        drawableRes = R.drawable.ic_3d_current_location,
        alt = "3D illustration for GPS current location target",
        sourceFile = "ic_3d_current_location.webp",
        reusableFor = listOf("GPS locate button", "My Location indicator"),
    ),
    RECENT_SEARCHES(
        id = "recent_searches",
        drawableRes = R.drawable.ic_3d_recent_searches,
        alt = "3D illustration for recent search history",
        sourceFile = "ic_3d_recent_searches.webp",
        reusableFor = listOf("Recent Searches section header", "Search history card"),
    ),
    PLAN_JOURNEY(
        id = "plan_journey",
        drawableRes = R.drawable.ic_3d_plan_journey,
        alt = "3D illustration for planning a new trip journey",
        sourceFile = "ic_3d_plan_journey.webp",
        reusableFor = listOf("Plan Journey action card", "Route Planner home banner"),
    ),
    SAVED_HOME(
        id = "saved_home",
        drawableRes = R.drawable.ic_3d_saved_home,
        alt = "3D illustration for saved Home address",
        sourceFile = "ic_3d_saved_home.webp",
        reusableFor = listOf("Saved Home quick button", "Profile saved places"),
    ),
    SAVED_OFFICE(
        id = "saved_office",
        drawableRes = R.drawable.ic_3d_saved_office,
        alt = "3D illustration for saved Work or Office location",
        sourceFile = "ic_3d_saved_office.webp",
        reusableFor = listOf("Saved Work quick button", "Profile saved places"),
    ),
    SAVED_FAVOURITE(
        id = "saved_favourite",
        drawableRes = R.drawable.ic_3d_saved_favourite,
        alt = "3D illustration for favorite places star bookmark",
        sourceFile = "ic_3d_saved_favourite.webp",
        reusableFor = listOf("Favorite places list item", "Saved destinations card"),
    ),
    EMERGENCY_URGENT(
        id = "emergency_urgent",
        drawableRes = R.drawable.ic_3d_emergency_urgent,
        alt = "3D illustration for urgent SOS emergency alert",
        sourceFile = "ic_3d_emergency_urgent.webp",
        reusableFor = listOf("Urgent SOS button", "Emergency Hub priority card"),
    ),
    HELPLINE_112(
        id = "helpline_112",
        drawableRes = R.drawable.ic_3d_helpline_112,
        alt = "3D illustration for National Emergency Helpline 112",
        sourceFile = "ic_3d_helpline_112.webp",
        reusableFor = listOf("112 Emergency Helpline card", "National emergency dialer"),
    ),
    HELPLINE_108(
        id = "helpline_108",
        drawableRes = R.drawable.ic_3d_helpline_108,
        alt = "3D illustration for Medical Ambulance Helpline 108",
        sourceFile = "ic_3d_helpline_108.webp",
        reusableFor = listOf("108 Ambulance Helpline card", "Medical emergency dialer"),
    ),
    HELPLINE_1033(
        id = "helpline_1033",
        drawableRes = R.drawable.ic_3d_helpline_1033,
        alt = "3D illustration for National Highway Helpline 1033",
        sourceFile = "ic_3d_helpline_1033.webp",
        reusableFor = listOf("1033 Highway Helpline card", "Roadside assistance dialer"),
    ),
    HOSPITAL_BUILDING(
        id = "hospital_building",
        drawableRes = R.drawable.ic_3d_hospital_building,
        alt = "3D illustration for hospital building and medical center",
        sourceFile = "ic_3d_hospital_building.webp",
        reusableFor = listOf("Nearby Hospitals search item", "Emergency medical facility card"),
    ),
    POLICE_STATION(
        id = "police_station",
        drawableRes = R.drawable.ic_3d_police_station,
        alt = "3D illustration for police station building",
        sourceFile = "ic_3d_police_station.webp",
        reusableFor = listOf("Nearby Police Stations item", "Emergency safety facility card"),
    ),
    LOCATION_SELECT(
        id = "location_select",
        drawableRes = R.drawable.ic_3d_location_select,
        alt = "3D illustration for map location selector",
        sourceFile = "ic_3d_location_select.webp",
        reusableFor = listOf("Interactive Map location selection", "Address picker card"),
    ),
    NEARBY_RESTAURANT(
        id = "nearby_restaurant",
        drawableRes = R.drawable.ic_3d_nearby_restaurant,
        alt = "3D illustration for restaurants and food dining stops",
        sourceFile = "ic_3d_nearby_restaurant.webp",
        reusableFor = listOf("Nearby Food & Dining category", "Highway restaurant stop"),
    ),
    FUEL_EV_STATION(
        id = "fuel_ev_station",
        drawableRes = R.drawable.ic_3d_fuel_ev_station,
        alt = "3D illustration for fuel pump and EV charging station",
        sourceFile = "ic_3d_fuel_ev_station.webp",
        reusableFor = listOf("Fuel & EV Charging category", "Highway refueling stop"),
    ),
    NEARBY_PARKING(
        id = "nearby_parking",
        drawableRes = R.drawable.ic_3d_nearby_parking,
        alt = "3D illustration for public vehicle parking space",
        sourceFile = "ic_3d_nearby_parking.webp",
        reusableFor = listOf("Nearby Parking category", "Destination parking facility"),
    ),
    OFFLINE_NO_ROUTE(
        id = "offline_no_route",
        drawableRes = R.drawable.ic_3d_offline_no_route,
        alt = "3D illustration for offline status or no route found",
        sourceFile = "ic_3d_offline_no_route.webp",
        reusableFor = listOf("Offline mode empty state", "No routes available error screen"),
    ),
    ROUTE_ALTERNATIVES(
        id = "route_alternatives",
        drawableRes = R.drawable.ic_3d_route_alternatives,
        alt = "3D illustration for multiple route alternatives comparison",
        sourceFile = "ic_3d_route_alternatives.webp",
        reusableFor = listOf("Route Alternatives banner", "Route comparison card"),
    ),
    HAZARD_ACCIDENT(
        id = "hazard_accident",
        drawableRes = R.drawable.ic_3d_hazard_accident,
        alt = "3D illustration for road accident hazard report",
        sourceFile = "ic_3d_hazard_accident.webp",
        reusableFor = listOf("Accident report option", "Live road hazard marker"),
    ),
    HAZARD_CONGESTION(
        id = "hazard_congestion",
        drawableRes = R.drawable.ic_3d_hazard_congestion,
        alt = "3D illustration for heavy traffic congestion hazard",
        sourceFile = "ic_3d_hazard_congestion.webp",
        reusableFor = listOf("Traffic Congestion report option", "Live traffic warning"),
    ),
    HAZARD_WATERLOGGING(
        id = "hazard_waterlogging",
        drawableRes = R.drawable.ic_3d_hazard_waterlogging,
        alt = "3D illustration for monsoon waterlogging hazard",
        sourceFile = "ic_3d_hazard_waterlogging.webp",
        reusableFor = listOf("Waterlogging report option", "Flood hazard warning"),
    ),
    HAZARD_POTHOLE(
        id = "hazard_pothole",
        drawableRes = R.drawable.ic_3d_hazard_pothole,
        alt = "3D illustration for deep road pothole hazard",
        sourceFile = "ic_3d_hazard_pothole.webp",
        reusableFor = listOf("Pothole report option", "Road condition warning"),
    ),
    HAZARD_DAMAGED_ROAD(
        id = "hazard_damaged_road",
        drawableRes = R.drawable.ic_3d_hazard_damaged_road,
        alt = "3D illustration for severely damaged or broken road surface hazard",
        sourceFile = "ic_3d_hazard_damaged_road.webp",
        reusableFor = listOf("Damaged Road report option", "Unpaved stretch warning"),
    ),
    HAZARD_LANE_CLOSURE(
        id = "hazard_lane_closure",
        drawableRes = R.drawable.ic_3d_hazard_lane_closure,
        alt = "3D illustration for closed road lane hazard",
        sourceFile = "ic_3d_hazard_lane_closure.webp",
        reusableFor = listOf("Lane Closure report option", "Highway restriction marker"),
    ),
    HAZARD_ROADWORKS(
        id = "hazard_roadworks",
        drawableRes = R.drawable.ic_3d_hazard_roadworks,
        alt = "3D illustration for ongoing construction and roadwork hazard",
        sourceFile = "ic_3d_hazard_roadworks.webp",
        reusableFor = listOf("Roadworks report option", "Construction area marker"),
    ),
    HAZARD_ROAD_BLOCKAGE(
        id = "hazard_road_blockage",
        drawableRes = R.drawable.ic_3d_hazard_road_blockage,
        alt = "3D illustration for complete road blockage or barricade hazard",
        sourceFile = "ic_3d_hazard_road_blockage.webp",
        reusableFor = listOf("Road Blockage report option", "Route blocked alert"),
    ),
    HAZARD_FALLEN_TREE(
        id = "hazard_fallen_tree",
        drawableRes = R.drawable.ic_3d_hazard_fallen_tree,
        alt = "3D illustration for fallen tree hazard obstructing the road",
        sourceFile = "ic_3d_hazard_fallen_tree.webp",
        reusableFor = listOf("Fallen Tree report option", "Storm damage road alert"),
    ),
    HAZARD_UNLIT_STRETCH(
        id = "hazard_unlit_stretch",
        drawableRes = R.drawable.ic_3d_hazard_unlit_stretch,
        alt = "3D illustration for dark unlit road stretch hazard",
        sourceFile = "ic_3d_hazard_unlit_stretch.webp",
        reusableFor = listOf("Unlit Stretch report option", "Night driving safety warning"),
    ),
    HAZARD_LOW_VISIBILITY(
        id = "hazard_low_visibility",
        drawableRes = R.drawable.ic_3d_hazard_low_visibility,
        alt = "3D illustration for heavy fog or low visibility hazard",
        sourceFile = "ic_3d_hazard_low_visibility.webp",
        reusableFor = listOf("Low Visibility report option", "Fog alert warning"),
    ),
    HAZARD_OBJECT_ON_ROAD(
        id = "hazard_object_on_road",
        drawableRes = R.drawable.ic_3d_hazard_object_on_road,
        alt = "3D illustration for dangerous object or debris on the road hazard",
        sourceFile = "ic_3d_hazard_object_on_road.webp",
        reusableFor = listOf("Object on Road report option", "Obstruction alert"),
    ),
    HAZARD_OTHER(
        id = "hazard_other",
        drawableRes = R.drawable.ic_3d_hazard_other,
        alt = "3D illustration for general or unspecified road hazard report",
        sourceFile = "ic_3d_hazard_other.webp",
        reusableFor = listOf("Other Hazard report option", "General road warning"),
    );

    companion object {
        fun fromId(id: String): PremiumAsset? {
            return entries.find { it.id.equals(id, ignoreCase = true) }
        }
    }
}

/**
 * Renders a 3D illustration using native Jetpack Compose Image and painterResource.
 */
@Composable
fun PremiumImage(
    asset: PremiumAsset,
    modifier: Modifier = Modifier,
    contentDescription: String? = asset.alt,
    contentScale: ContentScale = ContentScale.Fit,
    size: Dp? = null
) {
    val finalModifier = if (size != null) modifier.size(size) else modifier
    Image(
        painter = painterResource(id = asset.drawableRes),
        contentDescription = contentDescription,
        modifier = finalModifier,
        contentScale = contentScale
    )
}

/**
 * Overload allowing PremiumImage rendering directly by string asset ID.
 */
@Composable
fun PremiumImage(
    assetId: String,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Fit,
    size: Dp? = null
) {
    val asset = PremiumAsset.fromId(assetId)
    if (asset != null) {
        PremiumImage(
            asset = asset,
            modifier = modifier,
            contentDescription = contentDescription ?: asset.alt,
            contentScale = contentScale,
            size = size
        )
    } else if (size != null) {
        androidx.compose.foundation.layout.Box(modifier = modifier.size(size))
    }
}
