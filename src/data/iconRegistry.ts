import React from 'react';

export type Iso3DAssetId =
  | 'emergency_help'
  | 'road_preferences_hero'
  | 'route_alternatives'
  | 'location_select'
  | 'family_trip'
  | 'vehicles_hero'
  | 'recent_searches'
  | 'saved_office'
  | 'plan_journey'
  | 'current_location'
  | 'starting_point'
  | 'saved_home'
  | 'eco_travel'
  | 'weekend_trip'
  | 'pilgrimage_family'
  | 'college_commute'
  | 'emergency_urgent'
  | 'daily_commute'
  | 'fuel_efficient'
  | 'fuel_ev_station'
  | 'vehicle_two_wheeler'
  | 'vehicle_bus'
  | 'vehicle_car'
  | 'vehicle_auto'
  | 'destination_pin'
  | 'saved_favourite'
  | 'road_highways'
  | 'road_smooth_paved'
  | 'priority_safest'
  | 'sightseeing'
  | 'road_avoid_narrow'
  | 'hospital_building'
  | 'police_station'
  | 'hazard_roadworks'
  | 'hazard_congestion'
  | 'offline_no_route'
  | 'solo_travel'
  | 'night_travel'
  | 'vehicle_suv'
  | 'road_avoid_ghats'
  | 'road_well_lit'
  | 'priority_fastest'
  | 'priority_avoid_tolls'
  | 'helpline_112'
  | 'helpline_108'
  | 'helpline_1033'
  | 'nearby_parking'
  | 'nearby_restaurant'
  | 'hazard_pothole'
  | 'hazard_damaged_road'
  | 'hazard_waterlogging'
  | 'hazard_accident'
  | 'hazard_fallen_tree'
  | 'hazard_road_blockage'
  | 'hazard_lane_closure'
  | 'hazard_unlit_stretch'
  | 'hazard_low_visibility'
  | 'hazard_object_on_road'
  | 'hazard_other';

export interface Iso3DAssetEntry {
  id: Iso3DAssetId;
  src: string;
  alt: string;
  sourceFile: string;
  reusableFor: string[];
}

export const CONTEXT_ROUTE_ICON_REGISTRY: Record<Iso3DAssetId, Iso3DAssetEntry> = {
  emergency_help: {
    id: 'emergency_help',
    src: '/assets/ic_3d/ic_3d_emergency_help.webp',
    alt: 'Emergency assistance ambulance, medical shield, siren beacon, and call pin',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.32_PM_bf30ccd9.jpeg',
    reusableFor: ['Emergency Help alert card', 'Emergency Assistance hero'],
  },
  road_preferences_hero: {
    id: 'road_preferences_hero',
    src: '/assets/ic_3d/ic_3d_road_preferences_hero.webp',
    alt: 'Potholed road transitioning into a smooth paved highway with safe shield',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.33_PM_6f4ab028.jpeg',
    reusableFor: ['Road Preferences Step 4 hero', 'Smooth Paved Roads Only option'],
  },
  route_alternatives: {
    id: 'route_alternatives',
    src: '/assets/ic_3d/ic_3d_route_alternatives.webp',
    alt: 'Three branching route alternatives highlighting a safe green corridor',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.34_PM_eabbfeb6.jpeg',
    reusableFor: ['Route Preferences Step 5 hero', 'Safest Route option', 'Route Alternatives header'],
  },
  location_select: {
    id: 'location_select',
    src: '/assets/ic_3d/ic_3d_location_select.webp',
    alt: 'Map location pin over an Indian street scene with temple and auto-rickshaw',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.35_PM_1a4b331e.jpeg',
    reusableFor: ['Plan your journey Step 1 Location hero'],
  },
  family_trip: {
    id: 'family_trip',
    src: '/assets/ic_3d/ic_3d_family_trip.webp',
    alt: 'Blue hatchback on a curved road beside a family with luggage resting under a shade tree beneath a gold-and-blue family travel badge',
    sourceFile: 'image_7d78f968.png',
    reusableFor: ['Family Trip context card', 'Step 2 hero when Family Trip is selected'],
  },
  vehicles_hero: {
    id: 'vehicles_hero',
    src: '/assets/ic_3d/ic_3d_vehicles_hero.webp',
    alt: 'Auto-rickshaw, motorcycle, scooter, car, and city bus on a road',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.36_PM__1__40e0e90c.jpeg',
    reusableFor: ['Vehicle Selection Step 3 hero'],
  },
  recent_searches: {
    id: 'recent_searches',
    src: '/assets/ic_3d/ic_3d_recent_searches.webp',
    alt: 'Royal blue location pin paired with clock and dashed route history trail',
    sourceFile: 'image_791a0186.png',
    reusableFor: ['Recent Searches screen empty state'],
  },
  saved_office: {
    id: 'saved_office',
    src: '/assets/ic_3d/ic_3d_saved_office.webp',
    alt: 'Modern office building marked with a red saved location pin',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.36_PM__3__a1659226.jpeg',
    reusableFor: ['Saved Work / Office placement'],
  },
  plan_journey: {
    id: 'plan_journey',
    src: '/assets/ic_3d/ic_3d_plan_journey.webp',
    alt: 'Car following a glowing blue route toward a destination pin and map signpost',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.37_PM_cfb5d7b3.jpeg',
    reusableFor: ['Finding your routes loading illustration'],
  },
  current_location: {
    id: 'current_location',
    src: '/assets/ic_3d/ic_3d_current_location.webp',
    alt: 'Royal blue location pin pulsing a cyan GPS target ring at a crosswalk intersection',
    sourceFile: 'image_6d4d381f.png',
    reusableFor: ['Emergency Your location card', 'Current GPS indicator'],
  },
  starting_point: {
    id: 'starting_point',
    src: '/assets/ic_3d/ic_3d_starting_point.webp',
    alt: 'Red starting pin with green flag and glowing blue route arrow',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.37_PM__2__379c3d39.jpeg',
    reusableFor: ['Location Search Step 1 Starting Location card'],
  },
  saved_home: {
    id: 'saved_home',
    src: '/assets/ic_3d/ic_3d_saved_home.webp',
    alt: 'Modern Indian house with solar heater, scooter, courtyard, and blue location pin',
    sourceFile: 'image_79f744b3.png',
    reusableFor: ['Saved Place: Home shortcut'],
  },
  eco_travel: {
    id: 'eco_travel',
    src: '/assets/ic_3d/ic_3d_eco_travel.webp',
    alt: 'Blue hatchback on a solar-streetlit road beside an EV charging canopy and eco leaf emblem',
    sourceFile: 'image_31c827e9.png',
    reusableFor: ['Eco-Friendly Travel', 'Eco-Friendly Route'],
  },
  weekend_trip: {
    id: 'weekend_trip',
    src: '/assets/ic_3d/ic_3d_weekend_trip.webp',
    alt: 'Family in a white SUV loaded with luggage on a winding green hill road with clock and map',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.38_PM__2__b297683e.jpeg',
    reusableFor: ['Weekend Trip / Long Road Trip'],
  },
  pilgrimage_family: {
    id: 'pilgrimage_family',
    src: '/assets/ic_3d/ic_3d_pilgrimage_family.webp',
    alt: 'Family waving from a blue SUV driving toward a temple marked with a red location pin',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.38_PM__3__ba362c71.jpeg',
    reusableFor: ['Pilgrimage / Temple Family Trip'],
  },
  college_commute: {
    id: 'college_commute',
    src: '/assets/ic_3d/ic_3d_college_commute.webp',
    alt: 'Student walking past a parked scooter toward a college building marked with a graduation cap and red pin',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.39_PM_715f4a95.jpeg',
    reusableFor: ['College / Campus Commute'],
  },
  emergency_urgent: {
    id: 'emergency_urgent',
    src: '/assets/ic_3d/ic_3d_emergency_urgent.webp',
    alt: 'Speeding ambulance with flashing siren lights, blue forward arrows, and red warning triangle',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.39_PM__1__a83b7fe3.jpeg',
    reusableFor: ['Step 2 Emergency / Urgent option card and hero'],
  },
  daily_commute: {
    id: 'daily_commute',
    src: '/assets/ic_3d/ic_3d_daily_commute.webp',
    alt: 'Commuter on a blue scooter riding toward an office building past a clock and city traffic',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.39_PM__2__179a4418.jpeg',
    reusableFor: ['Step 2 Daily Commute option card and hero'],
  },
  fuel_efficient: {
    id: 'fuel_efficient',
    src: '/assets/ic_3d/ic_3d_fuel_efficient.webp',
    alt: 'Blue sedan beside a petrol pump, green fuel-efficiency gauge, eco leaf badge, and route map',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.40_PM_5644db05.jpeg',
    reusableFor: ['Step 5 Fuel Efficient route priority'],
  },
  fuel_ev_station: {
    id: 'fuel_ev_station',
    src: '/assets/ic_3d/ic_3d_fuel_ev_station.webp',
    alt: 'Blue hatchback parked at a dual petrol pump and EV charging canopy station',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.40_PM__1__e70a56d0.jpeg',
    reusableFor: ['Nearby Fuel & EV Charging stations'],
  },
  vehicle_two_wheeler: {
    id: 'vehicle_two_wheeler',
    src: '/assets/ic_3d/ic_3d_vehicle_two_wheeler.webp',
    alt: 'Red and black commuter motorcycle on a road beside a bus shelter and milestone',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.40_PM__2__a6452d7b.jpeg',
    reusableFor: ['Step 3 Two-Wheeler / Bike card and hero'],
  },
  vehicle_bus: {
    id: 'vehicle_bus',
    src: '/assets/ic_3d/ic_3d_vehicle_bus.webp',
    alt: 'Blue, white, and red Indian public city bus passing a bus stop shelter',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.41_PM_3fb2c9a7.jpeg',
    reusableFor: ['Step 3 Public Bus card and hero'],
  },
  vehicle_car: {
    id: 'vehicle_car',
    src: '/assets/ic_3d/ic_3d_vehicle_car.webp',
    alt: 'Blue compact hatchback car driving along a tree-lined street',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.41_PM__1__b4671f24.jpeg',
    reusableFor: ['Step 3 Car / Hatchback card and hero'],
  },
  vehicle_auto: {
    id: 'vehicle_auto',
    src: '/assets/ic_3d/ic_3d_vehicle_auto.webp',
    alt: 'Green and yellow Indian auto-rickshaw beside a terracotta bus shelter',
    sourceFile: 'WhatsApp_Image_2026-12-24_at_10.16.41_PM__2__af6b0d64.jpeg',
    reusableFor: ['Step 3 Auto / Cab card and hero'],
  },
  destination_pin: {
    id: 'destination_pin',
    src: '/assets/ic_3d/ic_3d_destination_pin.webp',
    alt: 'Red destination pin with checkered finish flag and glowing blue route arrow',
    sourceFile: 'image_2ff468f0.png',
    reusableFor: ['Location Search Step 1 Destination card'],
  },
  saved_favourite: {
    id: 'saved_favourite',
    src: '/assets/ic_3d/ic_3d_saved_favourite.webp',
    alt: 'Royal blue location pin paired with a glowing golden star on a road',
    sourceFile: 'image_67129705.png',
    reusableFor: ['Saved Places screen empty state', 'Favourite / Starred place'],
  },
  road_highways: {
    id: 'road_highways',
    src: '/assets/ic_3d/ic_3d_road_highways.webp',
    alt: 'Multi-lane elevated national highway overpass with overhead blue gantry lane signs',
    sourceFile: 'image_11d4a66d.png',
    reusableFor: ['Location Search Step 4 National Highways option card'],
  },
  road_smooth_paved: {
    id: 'road_smooth_paved',
    src: '/assets/ic_3d/ic_3d_road_smooth_paved.webp',
    alt: 'Blue hatchback taking a smooth guarded paved lane bypassing a potholed dirt road',
    sourceFile: 'image_9fef8f27.png',
    reusableFor: ['Location Search Step 4 Smooth Paved Roads Only option card'],
  },
  priority_safest: {
    id: 'priority_safest',
    src: '/assets/ic_3d/ic_3d_priority_safest.webp',
    alt: 'Blue hatchback on a lit curved road passing through a royal blue safety shield with green checkmark',
    sourceFile: 'image_c367b160.png',
    reusableFor: ['Location Search Step 5 Safest Route option card'],
  },
  sightseeing: {
    id: 'sightseeing',
    src: '/assets/ic_3d/ic_3d_sightseeing.webp',
    alt: 'Blue hatchback driving along a scenic winding hill road past a waterfall bridge, viewpoint deck with binoculars, and red destination pin',
    sourceFile: 'image_6fd75f4c.png',
    reusableFor: ['Location Search Step 2 Sightseeing context hero and option card'],
  },
  road_avoid_narrow: {
    id: 'road_avoid_narrow',
    src: '/assets/ic_3d/ic_3d_road_avoid_narrow.webp',
    alt: 'Blue hatchback approaching a warning triangle sign, striped barrier, cones, and cracked road debris',
    sourceFile: 'image_09af9e56.png',
    reusableFor: ['Location Search Step 4 Avoid Narrow / Broken Roads option card'],
  },
  hospital_building: {
    id: 'hospital_building',
    src: '/assets/ic_3d/ic_3d_hospital_building.webp',
    alt: 'Blue and cream hospital building with red crosses, Indian flag, and ambulance parked under the entrance portico',
    sourceFile: 'image_15f1769f.png',
    reusableFor: ['Emergency Help hospitals and trauma care cards', 'Nearby Emergency Facilities hospital cards'],
  },
  police_station: {
    id: 'police_station',
    src: '/assets/ic_3d/ic_3d_police_station.webp',
    alt: 'Police station building with Indian flag, parked police SUV with flashing light bar, and floating gold police badge',
    sourceFile: 'image_b552f4f7.png',
    reusableFor: ['Emergency Help Police helpline row (100)', 'Nearby Emergency Facilities police station cards'],
  },
  hazard_roadworks: {
    id: 'hazard_roadworks',
    src: '/assets/ic_3d/ic_3d_hazard_roadworks.webp',
    alt: 'Blue hatchback passing a yellow excavator, road roller, cones, striped barriers, and roadworks warning sign',
    sourceFile: 'image_105cd280.png',
    reusableFor: ['Report Road Hazard roadworks category card', 'Route hazard badges for road construction'],
  },
  hazard_congestion: {
    id: 'hazard_congestion',
    src: '/assets/ic_3d/ic_3d_hazard_congestion.webp',
    alt: 'Bumper-to-bumper cars and auto-rickshaw queued beneath a traffic congestion warning sign',
    sourceFile: 'image_f8b10d13.png',
    reusableFor: ['Report Road Hazard congestion category card', 'Route hazard badges for congestion', 'Location Search Step 5 Avoid Heavy Traffic option'],
  },
  offline_no_route: {
    id: 'offline_no_route',
    src: '/assets/ic_3d/ic_3d_offline_no_route.webp',
    alt: 'Blue hatchback stopped at a barricaded road end beneath crossed-out Wi-Fi and no-connection badges',
    sourceFile: 'iso_offline_no_route_1798170700103.jpg',
    reusableFor: ['Route Alternatives offline empty state card'],
  },
  solo_travel: {
    id: 'solo_travel',
    src: '/assets/ic_3d/ic_3d_solo_travel.webp',
    alt: 'Solo driver in a blue hatchback with backpack beneath a gold-and-blue solo traveler compass badge',
    sourceFile: 'iso_solo_travel_1798170697944.jpg',
    reusableFor: ['Location Search Step 2 Solo Travel card and hero'],
  },
  night_travel: {
    id: 'night_travel',
    src: '/assets/ic_3d/ic_3d_night_travel.webp',
    alt: 'Blue hatchback driving on a lamp-lit road at night beneath a glowing golden crescent moon and star emblem',
    sourceFile: 'iso_night_travel_1798170698041.jpg',
    reusableFor: ['Location Search Step 2 Night Travel card and hero'],
  },
  vehicle_suv: {
    id: 'vehicle_suv',
    src: '/assets/ic_3d/ic_3d_vehicle_suv.webp',
    alt: 'Royal blue compact SUV on a gravel trail shoulder beneath a gold-and-blue off-road SUV badge',
    sourceFile: 'iso_vehicle_suv_1798170700192.jpg',
    reusableFor: ['Location Search Step 3 SUV card and hero'],
  },
  road_avoid_ghats: {
    id: 'road_avoid_ghats',
    src: '/assets/ic_3d/ic_3d_road_avoid_ghats.webp',
    alt: 'Prohibited steep hairpin ghat road bypassed by a smooth flat valley route with a blue car',
    sourceFile: 'iso_road_avoid_ghats_1798170700189.jpg',
    reusableFor: ['Location Search Step 4 Avoid Steep Ghats option card'],
  },
  road_well_lit: {
    id: 'road_well_lit',
    src: '/assets/ic_3d/ic_3d_road_well_lit.webp',
    alt: 'Brightly lit road with double-arm LED streetlamps and a golden shield light bulb emblem above a blue hatchback',
    sourceFile: 'iso_road_well_lit_1798170701740.jpg',
    reusableFor: ['Location Search Step 4 Well-Lit Roads Only option card'],
  },
  priority_fastest: {
    id: 'priority_fastest',
    src: '/assets/ic_3d/ic_3d_priority_fastest.webp',
    alt: 'Blue hatchback speeding along an arrow-lit express highway beneath a royal blue and gold stopwatch',
    sourceFile: 'iso_priority_fastest_1798171270098.jpg',
    reusableFor: ['Location Search Step 5 Fastest Route priority card'],
  },
  priority_avoid_tolls: {
    id: 'priority_avoid_tolls',
    src: '/assets/ic_3d/ic_3d_priority_avoid_tolls.webp',
    alt: 'Blue hatchback bypassing a highway toll booth beneath a green-and-blue coin bypass shield',
    sourceFile: 'iso_priority_avoid_tolls_1798171273446.jpg',
    reusableFor: ['Location Search Step 5 Avoid Tolls priority card'],
  },
  helpline_112: {
    id: 'helpline_112',
    src: '/assets/ic_3d/ic_3d_helpline_112.webp',
    alt: 'Crimson emergency rescue shield with cross and phone handset beside an orange SOS pillar and patrol SUV',
    sourceFile: 'iso_helpline_112_1798171273253.jpg',
    reusableFor: ['Emergency Help National emergency 112 helpline row'],
  },
  helpline_108: {
    id: 'helpline_108',
    src: '/assets/ic_3d/ic_3d_helpline_108.webp',
    alt: 'White-and-red Indian ambulance beneath a crimson medical shield with cross and phone handset beside an SOS pillar',
    sourceFile: 'iso_helpline_108_1798171273790.jpg',
    reusableFor: ['Emergency Help Ambulance 108 helpline row'],
  },
  helpline_1033: {
    id: 'helpline_1033',
    src: '/assets/ic_3d/ic_3d_helpline_1033.webp',
    alt: 'Crimson-orange highway rescue shield with phone and road symbol beside an SOS pillar and highway patrol SUV',
    sourceFile: 'iso_helpline_1033_1798171276450.jpg',
    reusableFor: ['Emergency Help Highway helpline 1033 row'],
  },
  nearby_parking: {
    id: 'nearby_parking',
    src: '/assets/ic_3d/ic_3d_nearby_parking.webp',
    alt: 'Open-air parking lot with cars, auto-rickshaw, barrier gate, and a royal blue P location pin',
    sourceFile: 'iso_nearby_parking_1798171274816.jpg',
    reusableFor: ['Explore NearbyPlacesScreen PARKING rows'],
  },
  nearby_restaurant: {
    id: 'nearby_restaurant',
    src: '/assets/ic_3d/ic_3d_nearby_restaurant.webp',
    alt: 'Roadside Indian restaurant and rest stop with terracotta roof, patio umbrellas, and red fork-and-spoon map pin',
    sourceFile: 'iso_nearby_restaurant_1798172094174.jpg',
    reusableFor: ['Explore NearbyPlacesScreen RESTAURANTS_FOOD rows'],
  },
  hazard_pothole: {
    id: 'hazard_pothole',
    src: '/assets/ic_3d/ic_3d_hazard_pothole.webp',
    alt: 'Deep circular road pothole ringed by traffic cones with a cyan exclamation alert bubble beside a blue hatchback',
    sourceFile: 'iso_hazard_pothole_1798172092796.jpg',
    reusableFor: ['Report Road Hazard pothole card', 'Route hazard badges for pothole'],
  },
  hazard_damaged_road: {
    id: 'hazard_damaged_road',
    src: '/assets/ic_3d/ic_3d_hazard_damaged_road.webp',
    alt: 'Cracked crumbled asphalt road with warning triangle sign, cones, and striped barricade as a blue hatchback brakes',
    sourceFile: 'iso_hazard_damaged_road_1798172092958.jpg',
    reusableFor: ['Report Road Hazard damaged road card', 'Route hazard badges for damaged road'],
  },
  hazard_waterlogging: {
    id: 'hazard_waterlogging',
    src: '/assets/ic_3d/ic_3d_hazard_waterlogging.webp',
    alt: 'Flooded monsoon road with auto-rickshaw and blue hatchback wading through water under an amber alert beacon',
    sourceFile: 'iso_hazard_waterlogging_1798172096132.jpg',
    reusableFor: ['Report Road Hazard flooded/waterlogging card', 'Route hazard badges for waterlogging'],
  },
  hazard_accident: {
    id: 'hazard_accident',
    src: '/assets/ic_3d/ic_3d_hazard_accident.webp',
    alt: 'Minor collision between a blue hatchback and white sedan cordoned by cones with patrol SUV and flashing siren',
    sourceFile: 'iso_hazard_accident_1798172096046.jpg',
    reusableFor: ['Report Road Hazard crash/obstruction card', 'Route hazard badges for accident obstruction'],
  },
  hazard_fallen_tree: {
    id: 'hazard_fallen_tree',
    src: '/assets/ic_3d/ic_3d_hazard_fallen_tree.webp',
    alt: 'Uprooted neem tree blocking one lane with warning cones, yellow caution sign, amber beacon, and stopped blue hatchback',
    sourceFile: 'iso_hazard_fallen_tree_1798172100617.jpg',
    reusableFor: ['Report Road Hazard fallen tree card', 'Route hazard badges for fallen tree'],
  },
  hazard_road_blockage: {
    id: 'hazard_road_blockage',
    src: '/assets/ic_3d/ic_3d_hazard_road_blockage.webp',
    alt: 'Red-and-white barricades and no-entry sign blocking a road with a stopped blue hatchback',
    sourceFile: 'iso_hazard_road_blockage_1798172527674.jpg',
    reusableFor: ['Report Road Hazard road blockage card', 'Route hazard badges for road blockage'],
  },
  hazard_lane_closure: {
    id: 'hazard_lane_closure',
    src: '/assets/ic_3d/ic_3d_hazard_lane_closure.webp',
    alt: 'Single road lane closed off with orange cones, chevron merge sign, and striped barriers as a blue hatchback merges',
    sourceFile: 'iso_hazard_lane_closure_1798172528910.jpg',
    reusableFor: ['Report Road Hazard lane closure card', 'Route hazard badges for lane closure'],
  },
  hazard_unlit_stretch: {
    id: 'hazard_unlit_stretch',
    src: '/assets/ic_3d/ic_3d_hazard_unlit_stretch.webp',
    alt: 'Dark unlit road stretch with unpowered streetlamps and a blue hatchback using bright headlights under a caution alert',
    sourceFile: 'iso_hazard_unlit_stretch_1798172530569.jpg',
    reusableFor: ['Report Road Hazard unsafe/unlit stretch card', 'Route hazard badges for unlit stretch'],
  },
  hazard_low_visibility: {
    id: 'hazard_low_visibility',
    src: '/assets/ic_3d/ic_3d_hazard_low_visibility.webp',
    alt: 'Foggy low-visibility road stretch with thick mist clouds and a blue hatchback driving cautiously with glowing fog lamps',
    sourceFile: 'iso_hazard_low_visibility_1798172533253.jpg',
    reusableFor: ['Report Road Hazard low visibility card', 'Route hazard badges for fog/low visibility'],
  },
  hazard_object_on_road: {
    id: 'hazard_object_on_road',
    src: '/assets/ic_3d/ic_3d_hazard_object_on_road.webp',
    alt: 'Fallen crate and road debris blocking a lane beside cones and a warning triangle as a blue hatchback slows down',
    sourceFile: 'iso_hazard_object_on_road_1798172532405.jpg',
    reusableFor: ['Report Road Hazard object on road card', 'Route hazard badges for object on road'],
  },
  hazard_other: {
    id: 'hazard_other',
    src: '/assets/ic_3d/ic_3d_hazard_other.webp',
    alt: 'General road hazard warning triangle with exclamation mark, traffic cones, and amber beacon beside a blue hatchback',
    sourceFile: 'iso_hazard_other_1798172534378.jpg',
    reusableFor: ['Report Road Hazard other hazard card', 'Route hazard badges for other hazard'],
  },
};

export const Iso3DAsset: React.FC<{
  id: Iso3DAssetId;
  size?: number;
  alt?: string;
  className?: string;
}> = ({ id, size = 64, alt, className = '' }) => {
  const entry = CONTEXT_ROUTE_ICON_REGISTRY[id];
  return React.createElement('img', {
    src: entry.src,
    alt: alt ?? entry.alt,
    width: size,
    height: size,
    style: { width: size, height: size },
    className: `object-contain shrink-0 select-none pointer-events-none ${className}`,
    draggable: false,
  });
};
