// Centralized Authoritative Premium Asset Registry for ContextRoute AI.
// Single source of truth for all approved primary illustrations and isometric icons.
// Generated raster assets live exclusively inside /public/assets/premium/.

import {
  BottomNavTab,
  EmergencyFacilityType,
  HazardCategory,
  RoutePreferenceId,
  TravelPurposeId,
  TravellingWithId,
  AssistanceId,
  VehicleTypeId,
  WizardRoadPreferenceId,
  WizardRoutePriorityId,
  WizardTravelContextId,
  WizardVehicleTypeId,
} from '../types/models';

export const PREMIUM_ASSET_BASE = '/assets/premium' as const;

export const PREMIUM_RASTER_ASSETS = {
  routePlannerBanner: `${PREMIUM_ASSET_BASE}/premium_route_planner_banner.jpg`,
  travelContext: `${PREMIUM_ASSET_BASE}/premium_travel_context.jpg`,
  vehicleSelection: `${PREMIUM_ASSET_BASE}/premium_vehicle_selection.jpg`,
  routePreferences: `${PREMIUM_ASSET_BASE}/premium_route_preferences.jpg`,
  hazardReport: `${PREMIUM_ASSET_BASE}/premium_hazard_report.jpg`,
  emergencyAssist: `${PREMIUM_ASSET_BASE}/premium_emergency_assist.jpg`,
} as const;

export type PremiumRasterAssetKey = keyof typeof PREMIUM_RASTER_ASSETS;

// Preserved brand mark (original splash logo)
export const PRESERVED_BRAND_ASSETS = {
  splashLogo: '/assets/images/ic_contextroute_logo.png',
} as const;

export type PremiumIconKey =
  // Bottom Navigation
  | 'nav_home'
  | 'nav_explore'
  | 'nav_report'
  // Journey Planning Steps & Contexts
  | 'ctx_daily_commute'
  | 'ctx_family_trip'
  | 'ctx_solo_travel'
  | 'ctx_emergency_urgent'
  | 'ctx_night_travel'
  | 'ctx_sightseeing'
  | 'ctx_tourism'
  | 'ctx_pilgrimage'
  | 'ctx_work'
  | 'ctx_friends'
  | 'ctx_seniors'
  | 'ctx_children'
  | 'ctx_group'
  | 'ctx_assistance'
  // Vehicles
  | 'veh_two_wheeler'
  | 'veh_car'
  | 'veh_suv'
  | 'veh_auto_cab'
  | 'veh_bus'
  | 'veh_heavy_vehicle'
  | 'veh_walking'
  // Road Preferences
  | 'road_highways'
  | 'road_smooth_paved'
  | 'road_avoid_narrow'
  | 'road_avoid_ghats'
  | 'road_well_lit'
  // Route Priorities
  | 'prio_safest'
  | 'prio_fastest'
  | 'prio_avoid_traffic'
  | 'prio_avoid_tolls'
  | 'prio_fuel_efficient'
  | 'prio_accessibility'
  // Hazard Categories
  | 'haz_pothole'
  | 'haz_damaged_road'
  | 'haz_road_construction'
  | 'haz_waterlogging'
  | 'haz_accident_obstruction'
  | 'haz_fallen_tree'
  | 'haz_road_blockage'
  | 'haz_congestion'
  | 'haz_unsafe_unlit_stretch'
  | 'haz_lane_closure'
  | 'haz_object_on_road'
  | 'haz_low_visibility'
  | 'haz_other_hazard'
  | 'haz_confirmed'
  // Emergency Facilities
  | 'emg_hospitals'
  | 'emg_medical'
  | 'emg_police'
  | 'emg_other'
  // Profile & Settings
  | 'prof_saved'
  | 'prof_recent'
  | 'prof_context'
  | 'prof_vehicle'
  | 'prof_emergency'
  | 'prof_settings'
  | 'prof_offline'
  | 'prof_help'
  // States
  | 'state_loading'
  | 'state_offline'
  | 'state_error'
  | 'state_empty_saved'
  | 'state_empty_search'
  | 'state_empty_hazards'
  | 'state_gps_off';

export const WIZARD_STEP_ILLUSTRATION: Record<number, PremiumRasterAssetKey> = {
  1: 'routePlannerBanner',
  2: 'travelContext',
  3: 'vehicleSelection',
  4: 'routePreferences',
  5: 'routePreferences',
};

export const BOTTOM_NAV_ICON_MAP: Record<BottomNavTab, PremiumIconKey> = {
  HOME: 'nav_home',
  EXPLORE: 'nav_explore',
  REPORT: 'nav_report',
};

export const WIZARD_CONTEXT_ICON_MAP: Record<WizardTravelContextId, PremiumIconKey> = {
  daily_commute: 'ctx_daily_commute',
  family_trip: 'ctx_family_trip',
  solo_travel: 'ctx_solo_travel',
  emergency_urgent: 'ctx_emergency_urgent',
  night_travel: 'ctx_night_travel',
  sightseeing: 'ctx_sightseeing',
};

export const WIZARD_VEHICLE_ICON_MAP: Record<WizardVehicleTypeId, PremiumIconKey> = {
  two_wheeler: 'veh_two_wheeler',
  car: 'veh_car',
  suv: 'veh_suv',
  auto_cab: 'veh_auto_cab',
  bus: 'veh_bus',
  heavy_vehicle: 'veh_heavy_vehicle',
};

export const WIZARD_ROAD_ICON_MAP: Record<WizardRoadPreferenceId, PremiumIconKey> = {
  highways: 'road_highways',
  smooth_paved: 'road_smooth_paved',
  avoid_narrow: 'road_avoid_narrow',
  avoid_ghats: 'road_avoid_ghats',
  well_lit: 'road_well_lit',
};

export const WIZARD_PRIORITY_ICON_MAP: Record<WizardRoutePriorityId, PremiumIconKey> = {
  safest: 'prio_safest',
  fastest: 'prio_fastest',
  avoid_traffic: 'prio_avoid_traffic',
  avoid_tolls: 'prio_avoid_tolls',
  fuel_efficient: 'prio_fuel_efficient',
};

export const HAZARD_ICON_MAP: Record<HazardCategory, PremiumIconKey> = {
  pothole: 'haz_pothole',
  damaged_road: 'haz_damaged_road',
  road_construction: 'haz_road_construction',
  waterlogging: 'haz_waterlogging',
  accident_obstruction: 'haz_accident_obstruction',
  fallen_tree: 'haz_fallen_tree',
  road_blockage: 'haz_road_blockage',
  congestion: 'haz_congestion',
  unsafe_unlit_stretch: 'haz_unsafe_unlit_stretch',
  lane_closure: 'haz_lane_closure',
  object_on_road: 'haz_object_on_road',
  low_visibility: 'haz_low_visibility',
  other_hazard: 'haz_other_hazard',
};

export const EMERGENCY_TYPE_ICON_MAP: Record<EmergencyFacilityType, PremiumIconKey> = {
  HOSPITALS: 'emg_hospitals',
  EMERGENCY_MEDICAL: 'emg_medical',
  POLICE_STATIONS: 'emg_police',
  OTHER: 'emg_other',
};

export const TRAVEL_PURPOSE_ICON_MAP: Record<TravelPurposeId, PremiumIconKey> = {
  daily_commute: 'ctx_daily_commute',
  tourism: 'ctx_sightseeing',
  pilgrimage: 'ctx_pilgrimage',
  family_trip: 'ctx_family_trip',
  work: 'ctx_work',
  urgent_travel: 'ctx_emergency_urgent',
};

export const TRAVELLING_WITH_ICON_MAP: Record<TravellingWithId, PremiumIconKey> = {
  solo: 'ctx_solo_travel',
  family: 'ctx_family_trip',
  friends: 'ctx_friends',
  seniors: 'ctx_seniors',
  children: 'ctx_children',
  group: 'ctx_group',
};

export const ASSISTANCE_ICON_MAP: Record<AssistanceId, PremiumIconKey> = {
  accessibility: 'prio_accessibility',
  mobility_support: 'ctx_assistance',
  senior_support: 'ctx_seniors',
  child_assistance: 'ctx_children',
  other_support: 'ctx_assistance',
};

export const PREF_VEHICLE_ICON_MAP: Record<VehicleTypeId, PremiumIconKey> = {
  two_wheeler: 'veh_two_wheeler',
  car: 'veh_car',
  auto: 'veh_auto_cab',
  taxi: 'veh_auto_cab',
  bus: 'veh_bus',
  walking: 'veh_walking',
};

export const PREF_ROUTE_ICON_MAP: Record<RoutePreferenceId, PremiumIconKey> = {
  avoid_tolls: 'prio_avoid_tolls',
  avoid_highways: 'road_avoid_narrow',
  better_road_quality: 'road_smooth_paved',
  accessibility_support: 'prio_accessibility',
};

export const ALL_PREMIUM_RASTER_PATHS: string[] = Object.values(PREMIUM_RASTER_ASSETS);
