export type DataSourceProvenance =
  | 'ACTUAL_PROVIDER'
  | 'COMMUNITY_REPORTED'
  | 'LOCAL_DEMO'
  | 'UNAVAILABLE';

export const PROVENANCE_LABEL: Record<DataSourceProvenance, string> = {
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
  subtitle?: string | null;
  coordinates: GeoPoint | null;
  sourceKind: LocationSourceKind;
  linkedDestinationId?: string | null;
  isGeocodedName?: boolean;
}

export type LocationSearchTarget = 'STARTING_LOCATION' | 'DESTINATION';

export interface GeocodedPlace {
  id: string;
  title: string;
  subtitle: string;
  coordinates: GeoPoint;
  provenance: DataSourceProvenance;
  linkedDestinationId?: string | null;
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

export interface HazardReport {
  reportId: string;
  hazardType: HazardCategoryId;
  description: string;
  latitude: number | null;
  longitude: number | null;
  locationName: string;
  photoDataUrl?: string | null;
  createdAtMillis: number;
  localStatus: 'SAVED_LOCALLY' | 'PENDING_SYNC' | 'FAILED';
  syncStatusLabel: string;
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
  trafficSegments?: RouteTrafficSegment[];
}

export type RoutingResult =
  | {
      status: 'SUCCESS';
      routes: RouteAlternative[];
      providerName: string;
      profileUsed: string;
      isCached?: boolean;
    }
  | {
      status: 'UNAVAILABLE';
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
  startLabel?: string | null;
  startLat?: number | null;
  startLon?: number | null;
  destinationId?: string | null;
  timestampMillis: number;
}

export type HazardCategoryId =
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

export interface HazardCategoryDef {
  id: HazardCategoryId;
  label: string;
  shortLabel: string;
  shortDescription: string;
  severity: 'HIGH_RISK' | 'CAUTION' | 'CONFIRMED';
  color: string;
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

export interface ExploreCategoryDef {
  id: ExploreCategoryId;
  title: string;
  subtitle: string;
  bannerDescription: string;
  imageUrl: string;
}

export type IndiaRegion = 'NORTH' | 'SOUTH' | 'WEST' | 'EAST' | 'CENTRAL';

export const INDIA_REGION_LABEL: Record<IndiaRegion, string> = {
  NORTH: 'North India',
  SOUTH: 'South India',
  WEST: 'West India',
  EAST: 'East & Northeast',
  CENTRAL: 'Central India',
};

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
  travelNotes?: string;
  isFeatured?: boolean;
  isFamilyFriendly?: boolean;
  isDemoData?: boolean;
}

export type NearbyFacilityCategoryId =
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
  category: NearbyFacilityCategoryId;
  address: string;
  city: string;
  state: string;
  latitude: number;
  longitude: number;
  linkedDestinationId?: string;
  facilityNote?: string;
  isDemoData?: boolean;
}

export type EmergencyFacilityType =
  | 'HOSPITALS'
  | 'EMERGENCY_MEDICAL'
  | 'POLICE_STATIONS'
  | 'OTHER';

export interface EmergencyFacility {
  facilityId: string;
  name: string;
  type: EmergencyFacilityType;
  address: string;
  city: string;
  state: string;
  latitude: number;
  longitude: number;
  phoneNumber?: string | null;
  operatingHoursNote?: string | null;
  isDemoData?: boolean;
}

export type TravelPurposeId =
  | 'daily_commute'
  | 'tourism'
  | 'pilgrimage'
  | 'family_trip'
  | 'work'
  | 'urgent_travel';

export type TravellingWithId =
  | 'solo'
  | 'family'
  | 'friends'
  | 'seniors'
  | 'children'
  | 'group';

export type AssistanceRequirementId =
  | 'accessibility'
  | 'mobility_support'
  | 'senior_support'
  | 'child_assistance'
  | 'other_support';

export type VehicleTypeId =
  | 'two_wheeler'
  | 'car'
  | 'auto'
  | 'taxi'
  | 'bus'
  | 'walking';

export type RoutePreferenceId =
  | 'avoid_tolls'
  | 'avoid_highways'
  | 'better_road_quality'
  | 'accessibility_support';

export interface TravelPreferencesState {
  selectedPurpose: TravelPurposeId | null;
  travellingWith: TravellingWithId[];
  assistanceRequirements: AssistanceRequirementId[];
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

export type WizardVehicleTypeId =
  | 'two_wheeler'
  | 'car'
  | 'suv'
  | 'auto_cab'
  | 'bus'
  | 'heavy_vehicle';

export type WizardRoadPreferenceId =
  | 'highways'
  | 'smooth_paved'
  | 'avoid_narrow'
  | 'avoid_ghats'
  | 'well_lit';

export type WizardRoutePriorityId =
  | 'safest'
  | 'fastest'
  | 'avoid_traffic'
  | 'avoid_tolls'
  | 'fuel_efficient';

export interface RouteWizardState {
  step: number;
  selectedContext: WizardTravelContextId;
  selectedVehicle: WizardVehicleTypeId;
  roadPreferences: WizardRoadPreferenceId[];
  routePriorities: WizardRoutePriorityId[];
}

export type AvatarGender = 'MALE' | 'FEMALE';

export interface UserProfile {
  displayName: string;
  avatarColorIndex: number; // 0 = Auto, 1 = Male, 2 = Female
  emergencyContactName: string;
  emergencyContactPhone: string;
  photoDataUrl: string;
}

export type AppearanceMode = 'system' | 'light' | 'dark';

export interface AppSettingsState {
  appearanceMode: AppearanceMode;
  showOsmTiles: boolean;
  showMapZoomControls: boolean;
}

export type TrafficStatus = 'LIVE' | 'LOADING' | 'STALE' | 'UNAVAILABLE';

export type BottomNavTab = 'HOME' | 'EXPLORE' | 'REPORT';

export type ScreenRoute =
  | { name: 'HOME_MAP' }
  | { name: 'LOCATION_SEARCH'; destinationOnly?: boolean }
  | { name: 'TRAVEL_CONTEXT' }
  | { name: 'ROUTE_ALTERNATIVES' }
  | { name: 'ROUTE_DETAILS' }
  | { name: 'ROUTE_PREVIEW' }
  | { name: 'LIVE_NAVIGATION' }
  | { name: 'NAVIGATION_ASSISTANCE' }
  | { name: 'EMERGENCY_ASSISTANCE' }
  | { name: 'NEARBY_EMERGENCY_FACILITIES' }
  | { name: 'PROFILE' }
  | { name: 'SAVED_PLACES' }
  | { name: 'RECENT_SEARCHES' }
  | { name: 'VEHICLE_PREFERENCES' }
  | { name: 'TRAVEL_PREFERENCES' }
  | { name: 'SETTINGS' }
  | { name: 'OFFLINE_DATA' }
  | { name: 'HELP_ABOUT' }
  | { name: 'EXPLORE_HOME' }
  | { name: 'CATEGORY_RESULTS'; categoryId: ExploreCategoryId }
  | { name: 'DESTINATION_DETAILS'; destinationId: string }
  | { name: 'NEARBY_PLACES' }
  | { name: 'REPORT_HAZARD' };
