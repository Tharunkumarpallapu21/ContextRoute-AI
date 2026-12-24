// Core data models ported from ContextRoute Android app

export type DataSourceProvenance =
  | 'ACTUAL_PROVIDER'
  | 'COMMUNITY_REPORTED'
  | 'LOCAL_DEMO'
  | 'UNAVAILABLE';

export const PROVENANCE_LABELS: Record<DataSourceProvenance, string> = {
  ACTUAL_PROVIDER: 'Provider data',
  COMMUNITY_REPORTED: 'Community-reported',
  LOCAL_DEMO: 'Local demo data',
  UNAVAILABLE: 'Unavailable',
};

export interface GeoPoint {
  latitude: number;
  longitude: number;
}

export type LocationSourceKind =
  | 'UNSET'
  | 'CURRENT_GPS'
  | 'SEARCH_RESULT'
  | 'MAP_PICKER'
  | 'LOCAL_DEMO';

export interface LocationSelection {
  label: string;
  subtitle?: string;
  coordinates: GeoPoint | null;
  sourceKind: LocationSourceKind;
  linkedDestinationId?: string;
  isGeocodedName?: boolean;
}

export type LocationSearchTarget = 'STARTING_LOCATION' | 'DESTINATION';

export interface GeocodedPlace {
  id: string;
  title: string;
  subtitle: string;
  coordinates: GeoPoint;
  provenance: DataSourceProvenance;
  linkedDestinationId?: string;
}

export interface RouteStep {
  instruction: string;
  roadName: string;
  distanceMeters: number;
  durationSeconds: number;
  maneuverLocation: GeoPoint | null;
}

export interface RouteTrafficSegment {
  points: GeoPoint[];
  trafficLevel: 'free' | 'moderate' | 'heavy' | 'severe' | 'unavailable';
}

export interface RouteAlternative {
  routeId: string;
  routeLabel: string;
  geometry: GeoPoint[];
  distanceKm: number;
  durationMinutes: number;
  characteristics: string[];
  highwayNames: string[];
  tollNote: string | null;
  roadConditionNote: string | null;
  suitabilityReasons: string[];
  preferenceCaveats: string[];
  nearbyHazards: HazardReport[];
  steps: RouteStep[];
  provenance: DataSourceProvenance;
  trafficSegments: RouteTrafficSegment[];
}

export type RoutingResult =
  | {
      status: 'success';
      routes: RouteAlternative[];
      providerName: string;
      profileUsed: string;
    }
  | {
      status: 'unavailable';
      title: string;
      reason: string;
    };

export type SearchEntryKind = 'START_LOCATION' | 'DESTINATION' | 'ROUTE_PAIR';

export interface RecentSearchEntry {
  entryId: string;
  kind: SearchEntryKind;
  primaryLabel: string;
  secondaryLabel: string;
  latitude: number | null;
  longitude: number | null;
  startLabel?: string;
  startLat?: number;
  startLon?: number;
  destinationId?: string;
  timestampMillis: number;
}

export type HazardCategory =
  | 'pothole'
  | 'damaged_road'
  | 'road_construction'
  | 'waterlogging'
  | 'accident_obstruction'
  | 'fallen_tree'
  | 'road_blockage'
  | 'congestion'
  | 'unsafe_unlit_stretch'
  | 'lane_closure'
  | 'object_on_road'
  | 'low_visibility'
  | 'other_hazard';

export type ReportSeverity = 'HIGH_RISK' | 'CAUTION' | 'CONFIRMED';

export interface HazardCategoryMeta {
  id: HazardCategory;
  label: string;
  shortLabel: string;
  shortDescription: string;
  severity: ReportSeverity;
}

export const HAZARD_CATEGORIES: HazardCategoryMeta[] = [
  { id: 'pothole', label: 'Pothole', shortLabel: 'Pothole', shortDescription: 'Deep pothole or uneven surface crater', severity: 'CAUTION' },
  { id: 'damaged_road', label: 'Damaged Road', shortLabel: 'Damaged Road', shortDescription: 'Broken asphalt, cracks, or eroded shoulder', severity: 'CAUTION' },
  { id: 'road_construction', label: 'Road Construction', shortLabel: 'Roadworks', shortDescription: 'Barricades, metro/flyover work, or lane narrowing', severity: 'CAUTION' },
  { id: 'waterlogging', label: 'Waterlogging', shortLabel: 'Flooded Road', shortDescription: 'Flooded stretch or standing rainwater', severity: 'CAUTION' },
  { id: 'accident_obstruction', label: 'Accident-related Obstruction', shortLabel: 'Crash / Obstruction', shortDescription: 'Collision debris or stalled vehicles', severity: 'HIGH_RISK' },
  { id: 'fallen_tree', label: 'Fallen Tree', shortLabel: 'Fallen Tree', shortDescription: 'Tree or branch blocking the carriageway', severity: 'CAUTION' },
  { id: 'road_blockage', label: 'Road Blockage', shortLabel: 'Road Blockage', shortDescription: 'Closed road, diversion, or blocked lane', severity: 'HIGH_RISK' },
  { id: 'congestion', label: 'Congestion', shortLabel: 'Congestion', shortDescription: 'Heavy or slow-moving traffic', severity: 'HIGH_RISK' },
  { id: 'unsafe_unlit_stretch', label: 'Unsafe / Unlit Stretch', shortLabel: 'Unsafe / Unlit', shortDescription: 'Poorly lit or unsafe road segment', severity: 'HIGH_RISK' },
  { id: 'lane_closure', label: 'Lane Closure', shortLabel: 'Lane Closure', shortDescription: 'One or more lanes closed', severity: 'CAUTION' },
  { id: 'object_on_road', label: 'Object on Road', shortLabel: 'Object on Road', shortDescription: 'Debris or an object obstructing the road', severity: 'CAUTION' },
  { id: 'low_visibility', label: 'Low Visibility', shortLabel: 'Low Visibility', shortDescription: 'Fog or other conditions reducing visibility', severity: 'CAUTION' },
  { id: 'other_hazard', label: 'Other Hazard', shortLabel: 'Other Hazard', shortDescription: 'Any other safety or road condition concern', severity: 'CAUTION' },
];

export function getHazardMeta(id: HazardCategory): HazardCategoryMeta {
  return HAZARD_CATEGORIES.find((c) => c.id === id) ?? HAZARD_CATEGORIES[HAZARD_CATEGORIES.length - 1];
}

export type HazardLocalStatus = 'SAVED_LOCALLY' | 'PENDING_SYNC' | 'FAILED';

export interface HazardReport {
  reportId: string;
  hazardType: HazardCategory;
  description: string;
  latitude: number | null;
  longitude: number | null;
  locationName: string;
  photoDataUrl: string | null;
  createdAtMillis: number;
  localStatus: HazardLocalStatus;
  syncStatusLabel: string;
}

export type ExploreCategoryId =
  | 'tourist_places'
  | 'temples_pilgrimage'
  | 'hill_stations'
  | 'beaches'
  | 'waterfalls'
  | 'historical_places'
  | 'forts_heritage'
  | 'nature_wildlife'
  | 'lakes_parks'
  | 'weekend_getaways'
  | 'family_destinations'
  | 'nearby_places';

export interface ExploreCategory {
  id: ExploreCategoryId;
  title: string;
  subtitle: string;
  bannerDescription: string;
  imageUrl: string;
}

export type IndiaRegion = 'NORTH' | 'SOUTH' | 'WEST' | 'EAST' | 'CENTRAL';

export const INDIA_REGIONS: { id: IndiaRegion; label: string }[] = [
  { id: 'NORTH', label: 'North India' },
  { id: 'SOUTH', label: 'South India' },
  { id: 'WEST', label: 'West India' },
  { id: 'EAST', label: 'East & Northeast' },
  { id: 'CENTRAL', label: 'Central India' },
];

export function getRegionLabel(region: IndiaRegion): string {
  return INDIA_REGIONS.find((r) => r.id === region)?.label ?? region;
}

export interface Destination {
  destinationId: string;
  destinationName: string;
  category: ExploreCategoryId;
  additionalCategories: ExploreCategoryId[];
  city: string;
  state: string;
  region: IndiaRegion;
  shortIntroduction: string;
  description: string;
  images: string[];
  highlights: string[];
  latitude: number;
  longitude: number;
  nearbyAttractions: string[];
  facilities?: string[];
  accessibilityInformation?: string;
  travelNotes?: string;
  isFeatured: boolean;
  isFamilyFriendly: boolean;
  isDemoData: boolean;
}

export type NearbyFacilityCategory =
  | 'ALL'
  | 'TOURIST_ATTRACTIONS'
  | 'RESTAURANTS_FOOD'
  | 'HOTELS'
  | 'HOSPITALS'
  | 'FUEL_STATIONS'
  | 'PARKING'
  | 'ATMS'
  | 'PHARMACIES'
  | 'TEMPLES'
  | 'RAILWAY_STATIONS'
  | 'BUS_STATIONS'
  | 'OTHER_FACILITIES';

export const NEARBY_FACILITY_CATEGORIES: { id: NearbyFacilityCategory; label: string }[] = [
  { id: 'ALL', label: 'All' },
  { id: 'TOURIST_ATTRACTIONS', label: 'Tourist Attractions' },
  { id: 'RESTAURANTS_FOOD', label: 'Restaurants & Food' },
  { id: 'HOTELS', label: 'Hotels' },
  { id: 'HOSPITALS', label: 'Hospitals' },
  { id: 'FUEL_STATIONS', label: 'Fuel Stations' },
  { id: 'PARKING', label: 'Parking' },
  { id: 'ATMS', label: 'ATMs & Banks' },
  { id: 'PHARMACIES', label: 'Pharmacies' },
  { id: 'TEMPLES', label: 'Temples & Worship' },
  { id: 'RAILWAY_STATIONS', label: 'Railway Stations' },
  { id: 'BUS_STATIONS', label: 'Bus Stations' },
  { id: 'OTHER_FACILITIES', label: 'Other Facilities' },
];

export interface ManualCityLocation {
  id: string;
  cityName: string;
  state: string;
  latitude: number;
  longitude: number;
}

export interface NearbyPlace {
  placeId: string;
  name: string;
  category: NearbyFacilityCategory;
  address: string;
  city: string;
  state: string;
  latitude: number;
  longitude: number;
  linkedDestinationId?: string;
  facilityNote?: string;
  isDemoData: boolean;
}

export type EmergencyFacilityType =
  | 'HOSPITALS'
  | 'EMERGENCY_MEDICAL'
  | 'POLICE_STATIONS'
  | 'OTHER';

export const EMERGENCY_FACILITY_TYPES: { id: EmergencyFacilityType; label: string }[] = [
  { id: 'HOSPITALS', label: 'Hospitals' },
  { id: 'EMERGENCY_MEDICAL', label: 'Emergency Medical Centers' },
  { id: 'POLICE_STATIONS', label: 'Police Stations' },
  { id: 'OTHER', label: 'Other Emergency Services' },
];

export interface EmergencyFacility {
  facilityId: string;
  name: string;
  type: EmergencyFacilityType;
  address: string;
  city: string;
  state: string;
  latitude: number;
  longitude: number;
  phoneNumber: string | null;
  operatingHoursNote: string | null;
  isDemoData: boolean;
}

export type AvatarGender = 'MALE' | 'FEMALE';

export interface UserProfile {
  displayName: string;
  avatarColorIndex: number; // 0 = Auto (Name-based), 1 = Male, 2 = Female
  emergencyContactName: string;
  emergencyContactPhone: string;
}

export type AppearanceMode = 'system' | 'light' | 'dark';

export interface AppSettingsState {
  appearanceMode: AppearanceMode;
  showOsmTiles: boolean;
  showMapZoomControls: boolean;
}

// Travel preferences & Wizard
export type TravelPurposeId =
  | 'daily_commute'
  | 'tourism'
  | 'pilgrimage'
  | 'family_trip'
  | 'work'
  | 'urgent_travel';

export const TRAVEL_PURPOSES: { id: TravelPurposeId; label: string }[] = [
  { id: 'daily_commute', label: 'Daily Commute' },
  { id: 'tourism', label: 'Tourism' },
  { id: 'pilgrimage', label: 'Pilgrimage' },
  { id: 'family_trip', label: 'Family Trip' },
  { id: 'work', label: 'Work' },
  { id: 'urgent_travel', label: 'Urgent Travel' },
];

export type TravellingWithId =
  | 'solo'
  | 'family'
  | 'friends'
  | 'seniors'
  | 'children'
  | 'group';

export const TRAVELLING_WITH_OPTIONS: { id: TravellingWithId; label: string }[] = [
  { id: 'solo', label: 'Solo' },
  { id: 'family', label: 'Family' },
  { id: 'friends', label: 'Friends' },
  { id: 'seniors', label: 'Seniors' },
  { id: 'children', label: 'Children' },
  { id: 'group', label: 'Group' },
];

export type AssistanceId =
  | 'accessibility'
  | 'mobility_support'
  | 'senior_support'
  | 'child_assistance'
  | 'other_support';

export const ASSISTANCE_OPTIONS: { id: AssistanceId; label: string; clarification: string }[] = [
  { id: 'accessibility', label: 'Accessibility', clarification: 'Prioritises step-free paths and accessible facilities where available.' },
  { id: 'mobility_support', label: 'Mobility Support', clarification: 'Prefers shorter walking transfers and gentle gradients.' },
  { id: 'senior_support', label: 'Senior Support', clarification: 'Highlights calmer stops and seating-friendly halts.' },
  { id: 'child_assistance', label: 'Child Assistance', clarification: 'Considers family-friendly rest areas along the journey.' },
  { id: 'other_support', label: 'Other Support', clarification: 'General journey assistance preference.' },
];

export type VehicleTypeId =
  | 'two_wheeler'
  | 'car'
  | 'auto'
  | 'taxi'
  | 'bus'
  | 'walking';

export const VEHICLE_TYPES: { id: VehicleTypeId; label: string }[] = [
  { id: 'two_wheeler', label: 'Two-Wheeler' },
  { id: 'car', label: 'Car' },
  { id: 'auto', label: 'Auto' },
  { id: 'taxi', label: 'Taxi' },
  { id: 'bus', label: 'Bus' },
  { id: 'walking', label: 'Walking' },
];

export type RoutePreferenceId =
  | 'avoid_tolls'
  | 'avoid_highways'
  | 'better_road_quality'
  | 'accessibility_support';

export const ROUTE_PREFERENCES: { id: RoutePreferenceId; label: string; clarification: string; requiresMotorVehicle: boolean }[] = [
  { id: 'avoid_tolls', label: 'Avoid Tolls', clarification: 'Prefers non-toll roads instead of ₹ toll plazas.', requiresMotorVehicle: true },
  { id: 'avoid_highways', label: 'Avoid Highways', clarification: 'Prefers city or state roads over national expressways.', requiresMotorVehicle: true },
  { id: 'better_road_quality', label: 'Better Road Quality', clarification: 'Prefers smoother paved roads and well-lit corridors.', requiresMotorVehicle: false },
  { id: 'accessibility_support', label: 'Accessibility Support', clarification: 'Highlights accessible crossings and step-free approaches.', requiresMotorVehicle: false },
];

export interface TravelPreferencesState {
  selectedPurpose: TravelPurposeId | null;
  travellingWith: TravellingWithId[];
  assistanceRequirements: AssistanceId[];
  selectedVehicle: VehicleTypeId | null;
  routePreferences: RoutePreferenceId[];
}

export type WizardTravelContextId =
  | 'daily_commute'
  | 'family_trip'
  | 'solo_travel'
  | 'emergency_urgent'
  | 'night_travel'
  | 'sightseeing';

export const WIZARD_TRAVEL_CONTEXTS: { id: WizardTravelContextId; label: string; description: string }[] = [
  { id: 'daily_commute', label: 'Daily Commute', description: 'Regular home, office, or city routine commute' },
  { id: 'family_trip', label: 'Family Trip', description: 'Travelling with family & children; prefers comfortable stops' },
  { id: 'solo_travel', label: 'Solo Travel', description: 'Independent travel with quick turnaround and flexible pace' },
  { id: 'emergency_urgent', label: 'Emergency / Urgent', description: 'Time-sensitive journey prioritising the most direct passage' },
  { id: 'night_travel', label: 'Night Travel', description: 'After-dark journey prioritising well-lit corridors & open amenities' },
  { id: 'sightseeing', label: 'Sightseeing', description: 'Leisure travel, scenic detours, and celebrated landmarks' },
];

export type WizardVehicleTypeId =
  | 'two_wheeler'
  | 'car'
  | 'suv'
  | 'auto_cab'
  | 'bus'
  | 'heavy_vehicle';

export const WIZARD_VEHICLE_TYPES: { id: WizardVehicleTypeId; label: string; description: string }[] = [
  { id: 'two_wheeler', label: 'Two-Wheeler / Bike', description: 'Motorcycles, scooters, and mopeds' },
  { id: 'car', label: 'Car / Hatchback', description: 'Sedans, hatchbacks, and compact passenger cars' },
  { id: 'suv', label: 'SUV', description: 'Compact & full-size SUVs with higher ground clearance' },
  { id: 'auto_cab', label: 'Auto / Cab', description: 'Three-wheeler autos and booked city taxis' },
  { id: 'bus', label: 'Public Bus', description: 'State transport, private coach, and city transit buses' },
  { id: 'heavy_vehicle', label: 'Heavy Vehicle', description: 'Commercial trucks, tempo travellers, and heavy haulers' },
];

export type WizardRoadPreferenceId =
  | 'highways'
  | 'smooth_paved'
  | 'avoid_narrow'
  | 'avoid_ghats'
  | 'well_lit';

export const WIZARD_ROAD_PREFERENCES: { id: WizardRoadPreferenceId; label: string; description: string }[] = [
  { id: 'highways', label: 'National Highways', description: 'Prioritise multi-lane expressways & NH corridors' },
  { id: 'smooth_paved', label: 'Smooth Paved Roads Only', description: 'Avoid rough patches, potholes & unpaved detours' },
  { id: 'avoid_narrow', label: 'Avoid Narrow / Broken Roads', description: 'Bypass narrow congested lanes and damaged shoulders' },
  { id: 'avoid_ghats', label: 'Avoid Steep Ghats', description: 'Avoid hairpin turns and steep mountain gradients' },
  { id: 'well_lit', label: 'Well-Lit Roads Only', description: 'Favour street-lit corridors and active commercial belts' },
];

export type WizardRoutePriorityId =
  | 'safest'
  | 'fastest'
  | 'avoid_traffic'
  | 'avoid_tolls'
  | 'fuel_efficient';

export const WIZARD_ROUTE_PRIORITIES: { id: WizardRoutePriorityId; label: string; description: string }[] = [
  { id: 'safest', label: 'Safest Route', description: 'Considers community reports, surface quality & road width' },
  { id: 'fastest', label: 'Fastest Route', description: 'Shortest estimated provider travel time' },
  { id: 'avoid_traffic', label: 'Avoid Heavy Traffic', description: 'Prefers bypass corridors over choked urban centers' },
  { id: 'avoid_tolls', label: 'Avoid Tolls', description: 'Prefers non-toll state and district roads' },
  { id: 'fuel_efficient', label: 'Fuel Efficient', description: 'Steady cruising speeds with fewer stop-and-go points' },
];

export interface RouteWizardState {
  step: number;
  selectedContext: WizardTravelContextId;
  selectedVehicle: WizardVehicleTypeId;
  roadPreferences: WizardRoadPreferenceId[];
  routePriorities: WizardRoutePriorityId[];
}

export function wizardToTravelPreferences(w: RouteWizardState): TravelPreferencesState {
  const purposeMap: Record<WizardTravelContextId, TravelPurposeId> = {
    daily_commute: 'daily_commute',
    family_trip: 'family_trip',
    solo_travel: 'tourism',
    emergency_urgent: 'urgent_travel',
    night_travel: 'daily_commute',
    sightseeing: 'tourism',
  };
  const companions: TravellingWithId[] =
    w.selectedContext === 'family_trip'
      ? ['family']
      : w.selectedContext === 'solo_travel'
      ? ['solo']
      : [];
  const vehicleMap: Record<WizardVehicleTypeId, VehicleTypeId> = {
    two_wheeler: 'two_wheeler',
    car: 'car',
    suv: 'car',
    heavy_vehicle: 'car',
    auto_cab: 'auto',
    bus: 'bus',
  };
  const routePrefs: RoutePreferenceId[] = [];
  if (w.routePriorities.includes('avoid_tolls')) routePrefs.push('avoid_tolls');
  if (
    w.roadPreferences.includes('smooth_paved') ||
    w.roadPreferences.includes('avoid_narrow') ||
    w.routePriorities.includes('safest')
  ) {
    routePrefs.push('better_road_quality');
  }
  if (w.routePriorities.includes('avoid_traffic')) routePrefs.push('avoid_highways');

  return {
    selectedPurpose: purposeMap[w.selectedContext],
    travellingWith: companions,
    assistanceRequirements: [],
    selectedVehicle: vehicleMap[w.selectedVehicle],
    routePreferences: routePrefs,
  };
}

export type TrafficStatus = 'LIVE' | 'LOADING' | 'STALE' | 'UNAVAILABLE';
export type GpsBannerStatus =
  | { kind: 'idle' }
  | { kind: 'ok' }
  | { kind: 'permission_denied' }
  | { kind: 'unavailable'; message: string };

export type BottomNavTab = 'HOME' | 'EXPLORE' | 'REPORT';

export type HomeRoute =
  | { screen: 'home_map' }
  | { screen: 'location_search'; destinationOnly?: boolean }
  | { screen: 'travel_context' }
  | { screen: 'route_alternatives' }
  | { screen: 'route_details' }
  | { screen: 'route_preview' }
  | { screen: 'live_navigation' }
  | { screen: 'navigation_assistance' }
  | { screen: 'emergency_assistance' }
  | { screen: 'nearby_emergency' }
  | { screen: 'profile' }
  | { screen: 'saved_places' }
  | { screen: 'recent_searches' }
  | { screen: 'vehicle_prefs' }
  | { screen: 'travel_prefs' }
  | { screen: 'settings' }
  | { screen: 'offline_data' }
  | { screen: 'help_about' };

export type ExploreRoute =
  | { screen: 'explore_home' }
  | { screen: 'category_results'; categoryId: ExploreCategoryId }
  | { screen: 'destination_details'; destinationId: string }
  | { screen: 'nearby_places' };
