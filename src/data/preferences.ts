import type {
  AssistanceRequirementId,
  RoutePreferenceId,
  RouteWizardState,
  TravelPreferencesState,
  TravelPurposeId,
  TravellingWithId,
  VehicleTypeId,
  WizardRoadPreferenceId,
  WizardRoutePriorityId,
  WizardTravelContextId,
  WizardVehicleTypeId,
} from '../types';

export const TRAVEL_PURPOSES: { id: TravelPurposeId; label: string }[] = [
  { id: 'daily_commute', label: 'Daily Commute' },
  { id: 'tourism', label: 'Tourism' },
  { id: 'pilgrimage', label: 'Pilgrimage' },
  { id: 'family_trip', label: 'Family Trip' },
  { id: 'work', label: 'Work' },
  { id: 'urgent_travel', label: 'Urgent Travel' },
];

export const TRAVELLING_WITH_OPTIONS: { id: TravellingWithId; label: string }[] = [
  { id: 'solo', label: 'Solo' },
  { id: 'family', label: 'Family' },
  { id: 'friends', label: 'Friends' },
  { id: 'seniors', label: 'Seniors' },
  { id: 'children', label: 'Children' },
  { id: 'group', label: 'Group' },
];

export const ASSISTANCE_REQUIREMENTS: {
  id: AssistanceRequirementId;
  label: string;
  clarification: string;
}[] = [
  { id: 'accessibility', label: 'Accessibility', clarification: 'Prioritises step-free paths and accessible facilities where available.' },
  { id: 'mobility_support', label: 'Mobility Support', clarification: 'Prefers shorter walking transfers and gentle gradients.' },
  { id: 'senior_support', label: 'Senior Support', clarification: 'Highlights calmer stops and seating-friendly halts.' },
  { id: 'child_assistance', label: 'Child Assistance', clarification: 'Considers family-friendly rest areas along the journey.' },
  { id: 'other_support', label: 'Other Support', clarification: 'General journey assistance preference.' },
];

export const VEHICLE_TYPES: { id: VehicleTypeId; label: string; description: string }[] = [
  { id: 'two_wheeler', label: 'Two-Wheeler', description: 'Motorcycles, scooters, and mopeds' },
  { id: 'car', label: 'Car', description: 'Hatchbacks, sedans, and compact SUVs' },
  { id: 'auto', label: 'Auto', description: 'Three-wheeler city auto-rickshaws' },
  { id: 'taxi', label: 'Taxi', description: 'City cabs and intercity taxis' },
  { id: 'bus', label: 'Bus', description: 'City and state transport buses' },
  { id: 'walking', label: 'Walking', description: 'Pedestrian routes and footpaths' },
];

export const ROUTE_PREFERENCE_OPTIONS: {
  id: RoutePreferenceId;
  label: string;
  clarification: string;
  requiresMotorVehicle: boolean;
}[] = [
  { id: 'avoid_tolls', label: 'Avoid Tolls', clarification: 'Prefers non-toll roads instead of ₹ toll plazas.', requiresMotorVehicle: true },
  { id: 'avoid_highways', label: 'Avoid Highways', clarification: 'Prefers city or state roads over national expressways.', requiresMotorVehicle: true },
  { id: 'better_road_quality', label: 'Better Road Quality', clarification: 'Prefers smoother paved roads and well-lit corridors.', requiresMotorVehicle: false },
  { id: 'accessibility_support', label: 'Accessibility Support', clarification: 'Highlights accessible crossings and step-free approaches.', requiresMotorVehicle: false },
];

export const WIZARD_CONTEXTS: {
  id: WizardTravelContextId;
  label: string;
  description: string;
}[] = [
  { id: 'daily_commute', label: 'Daily Commute', description: 'Regular home, office, or city routine commute' },
  { id: 'family_trip', label: 'Family Trip', description: 'Travelling with family & children; prefers comfortable stops' },
  { id: 'solo_travel', label: 'Solo Travel', description: 'Independent travel with quick turnaround and flexible pace' },
  { id: 'emergency_urgent', label: 'Emergency / Urgent', description: 'Time-sensitive journey prioritising the most direct passage' },
  { id: 'night_travel', label: 'Night Travel', description: 'After-dark journey prioritising well-lit corridors & open amenities' },
  { id: 'sightseeing', label: 'Sightseeing', description: 'Leisure travel, scenic detours, and celebrated landmarks' },
];

export const WIZARD_VEHICLES: {
  id: WizardVehicleTypeId;
  label: string;
  description: string;
}[] = [
  { id: 'two_wheeler', label: 'Two-Wheeler / Bike', description: 'Motorcycles, scooters, and mopeds' },
  { id: 'car', label: 'Car / Hatchback', description: 'Sedans, hatchbacks, and compact passenger cars' },
  { id: 'suv', label: 'SUV', description: 'Compact & full-size SUVs with higher ground clearance' },
  { id: 'auto_cab', label: 'Auto / Cab', description: 'Three-wheeler autos and booked city taxis' },
  { id: 'bus', label: 'Public Bus', description: 'State transport, private coach, and city transit buses' },
  { id: 'heavy_vehicle', label: 'Heavy Vehicle', description: 'Commercial trucks, tempo travellers, and heavy haulers' },
];

export const WIZARD_ROAD_PREFERENCES: {
  id: WizardRoadPreferenceId;
  label: string;
  description: string;
}[] = [
  { id: 'highways', label: 'National Highways', description: 'Prioritise multi-lane expressways & NH corridors' },
  { id: 'smooth_paved', label: 'Smooth Paved Roads Only', description: 'Avoid rough patches, potholes & unpaved detours' },
  { id: 'avoid_narrow', label: 'Avoid Narrow / Broken Roads', description: 'Bypass narrow congested lanes and damaged shoulders' },
  { id: 'avoid_ghats', label: 'Avoid Steep Ghats', description: 'Avoid hairpin turns and steep mountain gradients' },
  { id: 'well_lit', label: 'Well-Lit Roads Only', description: 'Favour street-lit corridors and active commercial belts' },
];

export const WIZARD_ROUTE_PRIORITIES: {
  id: WizardRoutePriorityId;
  label: string;
  description: string;
}[] = [
  { id: 'safest', label: 'Safest Route', description: 'Considers community reports, surface quality & road width' },
  { id: 'fastest', label: 'Fastest Route', description: 'Shortest estimated provider travel time' },
  { id: 'avoid_traffic', label: 'Avoid Heavy Traffic', description: 'Prefers bypass corridors over choked urban centers' },
  { id: 'avoid_tolls', label: 'Avoid Tolls', description: 'Prefers non-toll state and district roads' },
  { id: 'fuel_efficient', label: 'Fuel Efficient', description: 'Steady cruising speeds with fewer stop-and-go points' },
];

export const DEFAULT_WIZARD_STATE: RouteWizardState = {
  step: 1,
  selectedContext: 'daily_commute',
  selectedVehicle: 'car',
  roadPreferences: ['smooth_paved'],
  routePriorities: ['fastest'],
};

export function wizardToTravelPreferences(wizard: RouteWizardState): TravelPreferencesState {
  const purposeMap: Record<WizardTravelContextId, TravelPurposeId> = {
    daily_commute: 'daily_commute',
    family_trip: 'family_trip',
    solo_travel: 'tourism',
    emergency_urgent: 'urgent_travel',
    night_travel: 'daily_commute',
    sightseeing: 'tourism',
  };

  const travellingWith: TravellingWithId[] =
    wizard.selectedContext === 'family_trip'
      ? ['family']
      : wizard.selectedContext === 'solo_travel'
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

  const routePreferences: RoutePreferenceId[] = [];
  if (wizard.routePriorities.includes('avoid_tolls')) {
    routePreferences.push('avoid_tolls');
  }
  if (
    wizard.roadPreferences.includes('smooth_paved') ||
    wizard.roadPreferences.includes('avoid_narrow') ||
    wizard.routePriorities.includes('safest')
  ) {
    routePreferences.push('better_road_quality');
  }
  if (wizard.routePriorities.includes('avoid_traffic')) {
    routePreferences.push('avoid_highways');
  }

  return {
    selectedPurpose: purposeMap[wizard.selectedContext],
    travellingWith,
    assistanceRequirements: [],
    selectedVehicle: vehicleMap[wizard.selectedVehicle],
    routePreferences,
  };
}
