import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowUpDown,
  LocateFixed,
  MapPin,
  Search,
  Check,
  History,
  X,
  Map as MapIcon,
} from 'lucide-react';
import type {
  GeocodedPlace,
  GeoPoint,
  LocationSearchTarget,
  LocationSelection,
  RecentSearchEntry,
  RouteWizardState,
  WizardRoadPreferenceId,
  WizardRoutePriorityId,
  WizardTravelContextId,
  WizardVehicleTypeId,
} from '../types';
import {
  WIZARD_CONTEXTS,
  WIZARD_ROAD_PREFERENCES,
  WIZARD_ROUTE_PRIORITIES,
  WIZARD_VEHICLES,
} from '../data/preferences';
import { searchLocalDirectory } from '../data/catalog';
import {
  reverseGeocodeNominatim,
  searchPlacesPhoton,
} from '../services/providers';
import { LeafletMapView } from '../components/LeafletMapView';
import {
  IsoContextIcon,
  IsoPriorityIcon,
  IsoRoadIcon,
  IsoVehicleIcon,
} from '../components/IsometricIllustrations';
import { Iso3DAsset, type Iso3DAssetId } from '../data/iconRegistry';

interface LocationSearchScreenProps {
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  userGpsLocation: GeoPoint | null;
  recentSearches: RecentSearchEntry[];
  wizardState: RouteWizardState;
  showOsmTiles: boolean;
  destinationOnly?: boolean;
  onBack: () => void;
  onUpdateStart: (sel: LocationSelection) => void;
  onUpdateDestination: (sel: LocationSelection) => void;
  onSwapLocations: () => void;
  onUseCurrentGps: () => void;
  onUpdateWizard: (patch: Partial<RouteWizardState>) => void;
  onFindRoutes: () => void;
  onRecordRecentSearch: (place: GeocodedPlace, target: LocationSearchTarget) => void;
}

const STEPPER_NODES: {
  step: 1 | 2 | 3 | 4 | 5;
  label: string;
  assetId: Iso3DAssetId;
}[] = [
  { step: 1, label: 'Location', assetId: 'current_location' },
  { step: 2, label: 'Context', assetId: 'family_trip' },
  { step: 3, label: 'Vehicle', assetId: 'vehicle_car' },
  { step: 4, label: 'Road', assetId: 'road_preferences_hero' },
  { step: 5, label: 'Route', assetId: 'route_alternatives' },
];

const STEP_COPY: Record<number, { title: string; subtitle: string }> = {
  1: { title: 'Plan your journey', subtitle: 'Choose your starting point and destination.' },
  2: { title: 'Trip Purpose & Context', subtitle: 'Choose your journey purpose.' },
  3: { title: 'Vehicle Selection', subtitle: 'Select your vehicle.' },
  4: { title: 'Road Preferences', subtitle: 'Choose your road preferences.' },
  5: { title: 'Route Preferences', subtitle: 'Choose your route priorities.' },
};

const DISPLAY_CONTEXT_IDS: WizardTravelContextId[] = [
  'daily_commute',
  'family_trip',
  'solo_travel',
  'emergency_urgent',
  'night_travel',
];

const DISPLAY_VEHICLE_IDS: WizardVehicleTypeId[] = [
  'two_wheeler',
  'car',
  'suv',
  'auto_cab',
  'bus',
];

const DISPLAY_ROAD_IDS: WizardRoadPreferenceId[] = [
  'highways',
  'smooth_paved',
  'avoid_narrow',
  'avoid_ghats',
  'well_lit',
];

const DISPLAY_PRIORITY_IDS: WizardRoutePriorityId[] = [
  'safest',
  'fastest',
  'avoid_traffic',
];

const RadioBadge: React.FC<{ selected: boolean }> = ({ selected }) => (
  <span
    aria-hidden="true"
    className={`w-[26px] h-[26px] rounded-full shrink-0 flex items-center justify-center transition-colors ${
      selected
        ? 'bg-[#1A73E8] text-white shadow-xs'
        : 'bg-white dark:bg-[#1E2E45] border-2 border-[#CBD5E1] dark:border-[#365075]'
    }`}
  >
    {selected && <Check className="w-4 h-4" strokeWidth={3} />}
  </span>
);

export const LocationSearchScreen: React.FC<LocationSearchScreenProps> = ({
  startSelection,
  destinationSelection,
  userGpsLocation,
  recentSearches,
  wizardState,
  showOsmTiles,
  destinationOnly = false,
  onBack,
  onUpdateStart,
  onUpdateDestination,
  onSwapLocations,
  onUseCurrentGps,
  onUpdateWizard,
  onFindRoutes,
  onRecordRecentSearch,
}) => {
  const [activeTarget, setActiveTarget] = useState<LocationSearchTarget | null>(
    destinationOnly ? 'DESTINATION' : null
  );
  const [query, setQuery] = useState('');
  const [isSearching, setIsSearching] = useState(false);
  const [providerPlaces, setProviderPlaces] = useState<GeocodedPlace[]>([]);
  const [searchNote, setSearchNote] = useState<string | null>(null);
  const [pickerTarget, setPickerTarget] = useState<LocationSearchTarget | null>(null);
  const [pickerCenter, setPickerCenter] = useState<GeoPoint>(
    userGpsLocation ?? { latitude: 22.5937, longitude: 78.9629 }
  );
  const [pickerLabel, setPickerLabel] = useState<string>('Move map to pick location');
  const [pickerSub, setPickerSub] = useState<string>('');
  const [isReversing, setIsReversing] = useState(false);
  const reverseTimerRef = useRef<number | null>(null);

  const step = Math.min(5, Math.max(1, wizardState.step));
  const localPlaces = searchLocalDirectory(query);
  const hasStart = Boolean(startSelection.coordinates && startSelection.label.trim());
  const hasDest = Boolean(destinationSelection.coordinates && destinationSelection.label.trim());
  const canProceedFromStep1 = hasStart && hasDest;

  // Debounced Photon autocomplete
  useEffect(() => {
    if (!activeTarget) return;
    if (query.trim().length < 2) {
      setProviderPlaces([]);
      setSearchNote(null);
      return;
    }
    const timer = window.setTimeout(async () => {
      setIsSearching(true);
      const res = await searchPlacesPhoton(query, userGpsLocation);
      setProviderPlaces(res.places);
      setSearchNote(res.error ?? res.note ?? null);
      setIsSearching(false);
    }, 350);
    return () => window.clearTimeout(timer);
  }, [query, activeTarget, userGpsLocation]);

  const handleSelectPlace = (place: GeocodedPlace) => {
    const target = activeTarget ?? 'DESTINATION';
    const sel: LocationSelection = {
      label: place.title,
      subtitle: place.subtitle,
      coordinates: place.coordinates,
      sourceKind: place.provenance === 'LOCAL_DEMO' ? 'LOCAL_DEMO' : 'SEARCH_RESULT',
      linkedDestinationId: place.linkedDestinationId ?? null,
    };
    if (target === 'STARTING_LOCATION') {
      onUpdateStart(sel);
    } else {
      onUpdateDestination(sel);
    }
    onRecordRecentSearch(place, target);
    setActiveTarget(null);
    setQuery('');
    setProviderPlaces([]);
    if (destinationOnly) onBack();
  };

  const handlePickerMove = (center: GeoPoint) => {
    setPickerCenter(center);
    if (reverseTimerRef.current) window.clearTimeout(reverseTimerRef.current);
    reverseTimerRef.current = window.setTimeout(async () => {
      setIsReversing(true);
      const res = await reverseGeocodeNominatim(center);
      setPickerLabel(res.displayName);
      setPickerSub(res.subtitle);
      setIsReversing(false);
    }, 450);
  };

  const handleConfirmPicker = () => {
    if (!pickerTarget) return;
    const sel: LocationSelection = {
      label: pickerLabel || `Pin (${pickerCenter.latitude.toFixed(4)}, ${pickerCenter.longitude.toFixed(4)})`,
      subtitle: pickerSub || `${pickerCenter.latitude.toFixed(5)}, ${pickerCenter.longitude.toFixed(5)}`,
      coordinates: pickerCenter,
      sourceKind: 'MAP_PICKER',
    };
    if (pickerTarget === 'STARTING_LOCATION') onUpdateStart(sel);
    else onUpdateDestination(sel);
    setPickerTarget(null);
    setActiveTarget(null);
    if (destinationOnly) onBack();
  };

  // Interactive Map Picker Sub-view
  if (pickerTarget) {
    return (
      <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
        <header className="cr-premium-header text-white px-3 py-3 flex items-center gap-3 shrink-0">
          <button
            type="button"
            onClick={() => setPickerTarget(null)}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display font-semibold text-base truncate">
              Pick {pickerTarget === 'STARTING_LOCATION' ? 'Starting Location' : 'Destination'}
            </h1>
            <p className="text-xs text-[#EAF3FF] truncate">Pan or click map to place pin</p>
          </div>
        </header>

        <div className="relative flex-1 min-h-0">
          <LeafletMapView
            center={pickerCenter}
            zoom={userGpsLocation ? 14 : 6}
            userGpsLocation={userGpsLocation}
            showOsmTiles={showOsmTiles}
            pickerMode
            onViewportChanged={(c) => handlePickerMove(c)}
            onMapClick={(pt) => handlePickerMove(pt)}
          />
          <div className="absolute bottom-4 inset-x-4 max-w-lg mx-auto z-[500]">
            <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 shadow-xl border border-[#DCE6F3] dark:border-[#25364E] space-y-3">
              <div>
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                  {isReversing ? 'Looking up address...' : 'Selected point'}
                </p>
                <p className="font-semibold text-sm text-[#101C32] dark:text-white line-clamp-2">
                  {pickerLabel}
                </p>
                {pickerSub && (
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate mt-0.5">
                    {pickerSub}
                  </p>
                )}
              </div>
              <button
                type="button"
                onClick={handleConfirmPicker}
                className="w-full h-12 rounded-xl bg-[#005BDB] text-white font-semibold text-sm hover:bg-[#0D47A1] transition-colors cursor-pointer"
              >
                Confirm {pickerTarget === 'STARTING_LOCATION' ? 'Location' : 'Destination'}
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  // Active Search Sub-view (for picking Start or Destination)
  if (activeTarget) {
    return (
      <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
        <header className="cr-premium-header text-white px-3 py-3 shrink-0">
          <div className="max-w-3xl mx-auto flex items-center gap-3">
            <button
              type="button"
              onClick={() => (destinationOnly ? onBack() : setActiveTarget(null))}
              aria-label="Back"
              className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <h1 className="font-display font-semibold text-lg truncate">
              {activeTarget === 'STARTING_LOCATION' ? 'Set Starting Location' : 'Search Destination'}
            </h1>
          </div>
        </header>

        <div className="flex-1 overflow-y-auto cr-scroll">
          <div className="max-w-3xl mx-auto p-4 pb-8 space-y-4">
            <div className="flex items-center gap-2.5 bg-white dark:bg-[#131E2E] border-2 border-[#005BDB]/30 dark:border-[#25364E] rounded-full px-4 py-3 shadow-sm focus-within:border-[#005BDB]">
              <Search className="w-5 h-5 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
              <input
                autoFocus
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder={
                  activeTarget === 'STARTING_LOCATION'
                    ? 'Search your starting location'
                    : 'Search destinations or places'
                }
                className="flex-1 bg-transparent text-sm text-[#101C32] dark:text-white placeholder:text-[#7285A0] focus:outline-none"
              />
              {query && (
                <button
                  type="button"
                  onClick={() => setQuery('')}
                  aria-label="Clear"
                  className="p-1 text-[#7285A0] hover:text-[#101C32] dark:hover:text-white cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              {activeTarget === 'STARTING_LOCATION' && (
                <button
                  type="button"
                  onClick={() => {
                    onUseCurrentGps();
                    setActiveTarget(null);
                  }}
                  className="min-h-[42px] px-4 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-[#EAF3FF] text-xs font-semibold flex items-center gap-2 cursor-pointer"
                >
                  <LocateFixed className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />
                  <span>Use current GPS</span>
                </button>
              )}
              <button
                type="button"
                onClick={() => {
                  setPickerCenter(
                    (activeTarget === 'STARTING_LOCATION'
                      ? startSelection.coordinates
                      : destinationSelection.coordinates) ??
                      userGpsLocation ?? { latitude: 22.5937, longitude: 78.9629 }
                  );
                  setPickerTarget(activeTarget);
                }}
                className="min-h-[42px] px-4 rounded-xl bg-white dark:bg-[#131E2E] border border-[#DCE6F3] dark:border-[#25364E] text-[#101C32] dark:text-white text-xs font-semibold flex items-center gap-2 cursor-pointer shadow-xs"
              >
                <MapIcon className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />
                <span>Choose from map</span>
              </button>
            </div>

            {isSearching && (
              <p className="text-xs text-[#465873] dark:text-[#BDC1C6] px-1">
                Searching locations...
              </p>
            )}
            {searchNote && !isSearching && (
              <p className="text-xs text-[#465873] dark:text-[#BDC1C6] px-1">{searchNote}</p>
            )}

            {providerPlaces.length > 0 && (
              <section className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#DCE6F3] dark:border-[#25364E] divide-y divide-[#EDF2F8] dark:divide-[#25364E] overflow-hidden shadow-xs">
                {providerPlaces.map((place) => (
                  <button
                    key={place.id}
                    type="button"
                    onClick={() => handleSelectPlace(place)}
                    className="w-full px-4 py-3.5 flex items-start gap-3 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
                  >
                    <MapPin className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] mt-1 shrink-0" />
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-[#101C32] dark:text-white line-clamp-1">
                        {place.title}
                      </p>
                      <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6] line-clamp-1">
                        {place.subtitle}
                      </p>
                    </div>
                  </button>
                ))}
              </section>
            )}

            <section className="space-y-2">
              <h2 className="text-xs font-semibold text-[#5F6F87] dark:text-[#BDC1C6] px-1">
                {query.trim().length > 0
                  ? 'Directory Matches'
                  : 'Popular Destinations & Cities'}
              </h2>
              <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#DCE6F3] dark:border-[#25364E] divide-y divide-[#EDF2F8] dark:divide-[#25364E] overflow-hidden shadow-xs">
                {localPlaces.map((place) => (
                  <button
                    key={place.id}
                    type="button"
                    onClick={() => handleSelectPlace(place)}
                    className="w-full px-4 py-3.5 flex items-start gap-3 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
                  >
                    <MapPin className="w-4 h-4 text-[#465873] dark:text-[#8AB4F8] mt-1 shrink-0" />
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-[#101C32] dark:text-white line-clamp-1">
                        {place.title}
                      </p>
                      <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6] line-clamp-1">
                        {place.subtitle}
                      </p>
                    </div>
                  </button>
                ))}
              </div>
            </section>
          </div>
        </div>
      </div>
    );
  }

  // Labels for Journey Summary (Step 5)
  const selectedContextDef = WIZARD_CONTEXTS.find((c) => c.id === wizardState.selectedContext);
  const selectedVehicleDef = WIZARD_VEHICLES.find((v) => v.id === wizardState.selectedVehicle);
  const currentRoadId: WizardRoadPreferenceId = wizardState.roadPreferences[0] ?? 'smooth_paved';
  const currentPriorityId: WizardRoutePriorityId = wizardState.routePriorities[0] ?? 'fastest';
  const copy = STEP_COPY[step];

  return (
    <div className="flex flex-col h-full bg-[#F4F6FA] dark:bg-[#0D1520]">
      {/* Seamless Continuous Royal Blue Gradient Header + 5-Node Stepper */}
      <div className="cr-wizard-header text-white shrink-0 px-4 pt-4 pb-8">
        <div className="max-w-xl mx-auto space-y-4">
          {/* Top Bar */}
          <div className="flex items-center justify-between gap-2">
            <div className="flex items-center gap-2 min-w-0">
              <button
                type="button"
                onClick={() => (step > 1 ? onUpdateWizard({ step: step - 1 }) : onBack())}
                aria-label="Back"
                className="w-9 h-9 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0 -ml-1"
              >
                <ArrowLeft className="w-5 h-5" />
              </button>
              <span className="font-display font-medium text-[19px] tracking-tight truncate">
                Plan your journey
              </span>
            </div>

            <span className="shrink-0 px-3.5 py-1.5 rounded-full bg-white/18 border border-white/25 text-xs font-medium text-white backdrop-blur-xs tabular-nums">
              Step {step} of 5
            </span>
          </div>

          {/* Horizontal 5-Node Stepper */}
          <div className="flex items-start justify-between gap-1 pt-1">
            {STEPPER_NODES.map((node, idx) => {
              const isCompleted = step > node.step;
              const isActive = step === node.step;
              return (
                <React.Fragment key={node.step}>
                  <button
                    type="button"
                    onClick={() => {
                      if (node.step === 1 || canProceedFromStep1) {
                        onUpdateWizard({ step: node.step });
                      }
                    }}
                    className="flex flex-col items-center gap-1.5 shrink-0 cursor-pointer focus:outline-none"
                  >
                    <div className="relative">
                      <div
                        className={`w-[52px] h-[52px] rounded-full flex items-center justify-center transition-all ${
                          isActive
                            ? 'bg-white shadow-[0_6px_16px_rgba(9,44,100,0.28)] ring-2 ring-white/80'
                            : isCompleted
                            ? 'bg-white/18 border border-white/30'
                            : 'bg-[#173A7A]/50 border border-white/15'
                        }`}
                      >
                        <Iso3DAsset id={node.assetId} size={42} />
                      </div>
                      {isCompleted && (
                        <span className="absolute -bottom-0.5 -right-0.5 w-5 h-5 rounded-full bg-[#2E7D32] border-2 border-[#1565C0] flex items-center justify-center text-white shadow-xs">
                          <Check className="w-3 h-3" strokeWidth={3.2} />
                        </span>
                      )}
                    </div>
                    <span
                      className={`text-[11px] leading-tight ${
                        isActive ? 'font-semibold text-white' : 'font-normal text-white/85'
                      }`}
                    >
                      {node.label}
                    </span>
                  </button>
                  {idx < STEPPER_NODES.length - 1 && (
                    <div className="flex-1 flex items-center pt-[24px] px-0.5">
                      <div
                        className={`w-full h-[2.5px] rounded-full transition-colors ${
                          step > node.step ? 'bg-white' : 'bg-white/30'
                        }`}
                      />
                    </div>
                  )}
                </React.Fragment>
              );
            })}
          </div>

          {/* Step Heading + Hero Illustration */}
          <div className="flex items-center justify-between gap-3 pt-2 pb-1">
            <div className="min-w-0">
              <h1 className="font-display font-medium text-[26px] leading-tight tracking-tight text-white">
                {copy.title}
              </h1>
              <p className="text-[14px] text-[#EAF3FF] mt-1 leading-snug">
                {copy.subtitle}
              </p>
            </div>
            <div className="shrink-0 -mr-1">
              {step === 5 ? (
                <Iso3DAsset id="route_alternatives" size={96} />
              ) : step === 4 ? (
                <Iso3DAsset id="road_preferences_hero" size={92} />
              ) : step === 3 ? (
                wizardState.selectedVehicle === 'two_wheeler' ? (
                  <Iso3DAsset id="vehicle_two_wheeler" size={96} />
                ) : wizardState.selectedVehicle === 'car' ? (
                  <Iso3DAsset id="vehicle_car" size={96} />
                ) : wizardState.selectedVehicle === 'auto_cab' ? (
                  <Iso3DAsset id="vehicle_auto" size={96} />
                ) : wizardState.selectedVehicle === 'suv' ? (
                  <Iso3DAsset id="vehicle_suv" size={96} />
                ) : wizardState.selectedVehicle === 'bus' ? (
                  <Iso3DAsset id="vehicle_bus" size={96} />
                ) : (
                  <Iso3DAsset id="vehicles_hero" size={92} />
                )
              ) : step === 2 ? (
                wizardState.selectedContext === 'daily_commute' ? (
                  <Iso3DAsset id="daily_commute" size={94} />
                ) : wizardState.selectedContext === 'family_trip' ? (
                  <Iso3DAsset id="family_trip" size={92} />
                ) : wizardState.selectedContext === 'solo_travel' ? (
                  <Iso3DAsset id="solo_travel" size={94} />
                ) : wizardState.selectedContext === 'emergency_urgent' ? (
                  <Iso3DAsset id="emergency_urgent" size={94} />
                ) : wizardState.selectedContext === 'night_travel' ? (
                  <Iso3DAsset id="night_travel" size={94} />
                ) : wizardState.selectedContext === 'sightseeing' ? (
                  <Iso3DAsset id="sightseeing" size={94} />
                ) : (
                  <IsoContextIcon id={wizardState.selectedContext} size={86} />
                )
              ) : (
                <Iso3DAsset id="location_select" size={94} />
              )}
            </div>
          </div>
        </div>
      </div>

      {/* Main White Card Sheet Container */}
      <div className="flex-1 overflow-y-auto cr-scroll px-4 pb-5 -mt-4">
        <div className="max-w-xl mx-auto bg-white dark:bg-[#131E2E] rounded-[24px] p-4 shadow-[0_8px_28px_rgba(9,44,100,0.08)] border border-[#E6EDF7] dark:border-[#25364E] space-y-3">
          {/* Step 1: Location */}
          {step === 1 && (
            <div className="space-y-4">
              <div className="flex items-center gap-3">
                <div className="flex-1 space-y-3 min-w-0">
                  <button
                    type="button"
                    onClick={() => setActiveTarget('STARTING_LOCATION')}
                    className={`w-full p-3.5 rounded-2xl border-2 flex items-center gap-3 text-left transition-colors cursor-pointer ${
                      hasStart
                        ? 'border-[#005BDB] bg-[#F5F9FF] dark:bg-[#172844]'
                        : 'border-[#E2EBF6] dark:border-[#25364E] bg-[#F9FBFD] dark:bg-[#172233] hover:border-[#005BDB]/50'
                    }`}
                  >
                    <Iso3DAsset id="starting_point" size={46} />
                    <div className="min-w-0 flex-1">
                      <p className="font-display font-semibold text-[15px] text-[#101C32] dark:text-white truncate">
                        {hasStart ? startSelection.label : 'Your location'}
                      </p>
                      <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6] truncate mt-0.5">
                        {hasStart
                          ? startSelection.subtitle || 'Starting point selected'
                          : 'Tap to set starting location'}
                      </p>
                    </div>
                  </button>

                  <button
                    type="button"
                    onClick={() => setActiveTarget('DESTINATION')}
                    className={`w-full p-3.5 rounded-2xl border-2 flex items-center gap-3 text-left transition-colors cursor-pointer ${
                      hasDest
                        ? 'border-[#005BDB] bg-[#F5F9FF] dark:bg-[#172844]'
                        : 'border-[#E2EBF6] dark:border-[#25364E] bg-[#F9FBFD] dark:bg-[#172233] hover:border-[#005BDB]/50'
                    }`}
                  >
                    <Iso3DAsset id="destination_pin" size={46} />
                    <div className="min-w-0 flex-1">
                      <p className="font-display font-semibold text-[15px] text-[#101C32] dark:text-white truncate">
                        {hasDest ? destinationSelection.label : 'Choose destination'}
                      </p>
                      <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6] truncate mt-0.5">
                        {hasDest
                          ? destinationSelection.subtitle || 'Destination selected'
                          : 'Tap to search destination'}
                      </p>
                    </div>
                  </button>
                </div>

                <button
                  type="button"
                  onClick={onSwapLocations}
                  aria-label="Swap starting location and destination"
                  className="w-11 h-11 rounded-2xl bg-[#EAF3FF] dark:bg-[#1B293D] border border-[#CFE0F6] dark:border-[#25364E] text-[#005BDB] dark:text-[#8AB4F8] flex items-center justify-center shrink-0 hover:bg-[#DCEBFE] cursor-pointer"
                >
                  <ArrowUpDown className="w-5 h-5" />
                </button>
              </div>

              <div className="flex flex-wrap gap-2">
                <button
                  type="button"
                  onClick={onUseCurrentGps}
                  className="px-3.5 py-2 rounded-xl bg-[#EAF3FF] dark:bg-[#1B293D] text-xs font-semibold text-[#005BDB] dark:text-[#8AB4F8] inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <LocateFixed className="w-3.5 h-3.5" /> Use GPS
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setPickerCenter(
                      destinationSelection.coordinates ??
                        userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 }
                    );
                    setPickerTarget('DESTINATION');
                  }}
                  className="px-3.5 py-2 rounded-xl bg-[#F5F8FC] dark:bg-[#172233] border border-[#DCE6F3] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white inline-flex items-center gap-1.5 cursor-pointer"
                >
                  <MapIcon className="w-3.5 h-3.5 text-[#005BDB]" /> Pick on map
                </button>
              </div>

              {recentSearches.length > 0 && (
                <div className="pt-1 space-y-1.5">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-[#5F6F87] dark:text-[#94A3B8] px-1">
                    Recent Searches
                  </p>
                  <div className="divide-y divide-[#EDF2F8] dark:divide-[#25364E] rounded-2xl border border-[#E6EDF7] dark:border-[#25364E] overflow-hidden">
                    {recentSearches.slice(0, 3).map((entry) => (
                      <button
                        key={entry.entryId}
                        type="button"
                        onClick={() => {
                          if (entry.latitude != null && entry.longitude != null) {
                            onUpdateDestination({
                              label: entry.primaryLabel,
                              subtitle: entry.secondaryLabel,
                              coordinates: { latitude: entry.latitude, longitude: entry.longitude },
                              sourceKind: 'SEARCH_RESULT',
                              linkedDestinationId: entry.destinationId ?? null,
                            });
                          }
                        }}
                        className="w-full px-3.5 py-2.5 flex items-center gap-2.5 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] cursor-pointer"
                      >
                        <History className="w-4 h-4 text-[#7285A0] shrink-0" />
                        <div className="min-w-0 flex-1">
                          <p className="text-xs font-semibold text-[#101C32] dark:text-white truncate">
                            {entry.primaryLabel}
                          </p>
                          <p className="text-[11px] text-[#5F6F87] dark:text-[#94A3B8] truncate">
                            {entry.secondaryLabel}
                          </p>
                        </div>
                      </button>
                    ))}
                  </div>
                </div>
              )}
            </div>
          )}

          {/* Step 2: Trip Purpose & Context */}
          {step === 2 &&
            DISPLAY_CONTEXT_IDS.map((id) => {
              const ctx = WIZARD_CONTEXTS.find((c) => c.id === id);
              if (!ctx) return null;
              const selected = wizardState.selectedContext === ctx.id;
              return (
                <button
                  key={ctx.id}
                  type="button"
                  onClick={() => onUpdateWizard({ selectedContext: ctx.id })}
                  className={`w-full p-3.5 rounded-[16px] flex items-center gap-3.5 text-left transition-all cursor-pointer ${
                    selected
                      ? 'border-2 border-[#1A73E8] bg-[#EBF3FF] dark:bg-[#162B4D] shadow-[0_4px_16px_rgba(26,115,232,0.12)]'
                      : 'border border-[#E2EBF6] dark:border-[#25364E] bg-white dark:bg-[#131E2E] shadow-[0_4px_16px_rgba(0,0,0,0.04)] hover:border-[#B4CBE8]'
                  }`}
                >
                  {ctx.id === 'daily_commute' ? (
                    <Iso3DAsset id="daily_commute" size={58} />
                  ) : ctx.id === 'family_trip' ? (
                    <Iso3DAsset id="family_trip" size={58} />
                  ) : ctx.id === 'solo_travel' ? (
                    <Iso3DAsset id="solo_travel" size={58} />
                  ) : ctx.id === 'emergency_urgent' ? (
                    <Iso3DAsset id="emergency_urgent" size={58} />
                  ) : ctx.id === 'night_travel' ? (
                    <Iso3DAsset id="night_travel" size={58} />
                  ) : ctx.id === 'sightseeing' ? (
                    <Iso3DAsset id="sightseeing" size={58} />
                  ) : (
                    <IsoContextIcon id={ctx.id} size={52} />
                  )}
                  <div className="min-w-0 flex-1">
                    <p className="font-display font-semibold text-[16px] text-[#101C32] dark:text-white leading-snug">
                      {ctx.label}
                    </p>
                    <p className="text-[13px] text-[#5F6368] dark:text-[#BDC1C6] leading-snug mt-0.5">
                      {ctx.description}
                    </p>
                  </div>
                  <RadioBadge selected={selected} />
                </button>
              );
            })}

          {/* Step 3: Vehicle Selection */}
          {step === 3 &&
            DISPLAY_VEHICLE_IDS.map((id) => {
              const v = WIZARD_VEHICLES.find((item) => item.id === id);
              if (!v) return null;
              const selected = wizardState.selectedVehicle === v.id;
              return (
                <button
                  key={v.id}
                  type="button"
                  onClick={() => onUpdateWizard({ selectedVehicle: v.id })}
                  className={`w-full p-3.5 rounded-[16px] flex items-center gap-3.5 text-left transition-all cursor-pointer ${
                    selected
                      ? 'border-2 border-[#1A73E8] bg-[#EBF3FF] dark:bg-[#162B4D] shadow-[0_4px_16px_rgba(26,115,232,0.14)]'
                      : 'border border-[#E2EBF6] dark:border-[#25364E] bg-white dark:bg-[#131E2E] shadow-[0_4px_16px_rgba(0,0,0,0.04)] hover:border-[#B4CBE8]'
                  }`}
                >
                  {v.id === 'two_wheeler' ? (
                    <Iso3DAsset id="vehicle_two_wheeler" size={58} />
                  ) : v.id === 'car' ? (
                    <Iso3DAsset id="vehicle_car" size={58} />
                  ) : v.id === 'suv' ? (
                    <Iso3DAsset id="vehicle_suv" size={58} />
                  ) : v.id === 'auto_cab' ? (
                    <Iso3DAsset id="vehicle_auto" size={58} />
                  ) : v.id === 'bus' ? (
                    <Iso3DAsset id="vehicle_bus" size={58} />
                  ) : (
                    <IsoVehicleIcon id={v.id} size={54} />
                  )}
                  <div className="min-w-0 flex-1">
                    <p className={`font-display text-[16px] leading-snug ${selected ? 'font-bold text-[#0D47A1] dark:text-white' : 'font-semibold text-[#101C32] dark:text-white'}`}>
                      {v.label}
                    </p>
                    <p className="text-[13px] text-[#5F6368] dark:text-[#BDC1C6] leading-snug mt-0.5">
                      {v.description}
                    </p>
                  </div>
                  <RadioBadge selected={selected} />
                </button>
              );
            })}

          {/* Step 4: Road Preferences */}
          {step === 4 &&
            DISPLAY_ROAD_IDS.map((id) => {
              const pref = WIZARD_ROAD_PREFERENCES.find((item) => item.id === id);
              if (!pref) return null;
              const selected = currentRoadId === pref.id;
              return (
                <button
                  key={pref.id}
                  type="button"
                  onClick={() => onUpdateWizard({ roadPreferences: [pref.id] })}
                  className={`w-full p-3.5 rounded-2xl flex items-center gap-3.5 text-left transition-all cursor-pointer ${
                    selected
                      ? 'border-2 border-[#005BDB] bg-white dark:bg-[#162742] shadow-[0_4px_14px_rgba(0,91,219,0.10)]'
                      : 'border border-[#E2EBF6] dark:border-[#25364E] bg-white dark:bg-[#131E2E] hover:border-[#B4CBE8]'
                  }`}
                >
                  {pref.id === 'highways' ? (
                    <Iso3DAsset id="road_highways" size={58} />
                  ) : pref.id === 'smooth_paved' ? (
                    <Iso3DAsset id="road_smooth_paved" size={58} />
                  ) : pref.id === 'avoid_narrow' ? (
                    <Iso3DAsset id="road_avoid_narrow" size={58} />
                  ) : pref.id === 'avoid_ghats' ? (
                    <Iso3DAsset id="road_avoid_ghats" size={58} />
                  ) : pref.id === 'well_lit' ? (
                    <Iso3DAsset id="road_well_lit" size={58} />
                  ) : (
                    <IsoRoadIcon id={pref.id} size={52} />
                  )}
                  <div className="min-w-0 flex-1">
                    <p className="font-display font-semibold text-[16px] text-[#101C32] dark:text-white leading-snug">
                      {pref.label}
                    </p>
                    <p className="text-[13px] text-[#5F6F87] dark:text-[#BDC1C6] leading-snug mt-0.5">
                      {pref.description}
                    </p>
                  </div>
                  <RadioBadge selected={selected} />
                </button>
              );
            })}

          {/* Step 5: Route Preferences */}
          {step === 5 && (
            <>
              {/* Compact Journey Summary Card */}
              <div className="rounded-2xl border border-[#CFE0F6] dark:border-[#2C4466] bg-[#F8FBFF] dark:bg-[#172844] p-4 space-y-1.5">
                <p className="font-display font-semibold text-[14px] text-[#005BDB] dark:text-[#8AB4F8]">
                  Journey Summary
                </p>
                <p className="text-[13.5px] text-[#101C32] dark:text-white truncate">
                  <span className="font-medium text-[#334155] dark:text-[#CBD5E1]">From:</span>{' '}
                  {startSelection.label || 'Not set'}
                </p>
                <p className="text-[13.5px] text-[#101C32] dark:text-white truncate">
                  <span className="font-medium text-[#334155] dark:text-[#CBD5E1]">To:</span>{' '}
                  {destinationSelection.label || 'Not set'}
                </p>
                <div className="grid grid-cols-2 gap-2 pt-0.5 text-[12.5px] text-[#465873] dark:text-[#CBD5E1]">
                  <p className="truncate">
                    <span className="font-medium">Context:</span>{' '}
                    {selectedContextDef?.label ?? 'Daily Commute'}
                  </p>
                  <p className="truncate">
                    <span className="font-medium">Vehicle:</span>{' '}
                    {selectedVehicleDef?.label ?? 'Car / Hatchback'}
                  </p>
                </div>
              </div>

              {DISPLAY_PRIORITY_IDS.map((id) => {
                const pri = WIZARD_ROUTE_PRIORITIES.find((item) => item.id === id);
                if (!pri) return null;
                const selected = currentPriorityId === pri.id;
                return (
                  <button
                    key={pri.id}
                    type="button"
                    onClick={() => onUpdateWizard({ routePriorities: [pri.id] })}
                    className={`w-full p-3.5 rounded-2xl flex items-center gap-3.5 text-left transition-all cursor-pointer ${
                      selected
                        ? 'border-2 border-[#005BDB] bg-white dark:bg-[#162742] shadow-[0_4px_14px_rgba(0,91,219,0.10)]'
                        : 'border border-[#E2EBF6] dark:border-[#25364E] bg-white dark:bg-[#131E2E] hover:border-[#B4CBE8]'
                    }`}
                  >
                    {pri.id === 'safest' ? (
                      <Iso3DAsset id="priority_safest" size={58} />
                    ) : pri.id === 'fastest' ? (
                      <Iso3DAsset id="priority_fastest" size={58} />
                    ) : pri.id === 'fuel_efficient' ? (
                      <Iso3DAsset id="fuel_efficient" size={58} />
                    ) : pri.id === 'avoid_traffic' ? (
                      <Iso3DAsset id="hazard_congestion" size={58} />
                    ) : pri.id === 'avoid_tolls' ? (
                      <Iso3DAsset id="priority_avoid_tolls" size={58} />
                    ) : (
                      <IsoPriorityIcon id={pri.id} size={52} />
                    )}
                    <div className="min-w-0 flex-1">
                      <p className="font-display font-semibold text-[16px] text-[#101C32] dark:text-white leading-snug">
                        {pri.label}
                      </p>
                      <p className="text-[13px] text-[#5F6F87] dark:text-[#BDC1C6] leading-snug mt-0.5">
                        {pri.description}
                      </p>
                    </div>
                    <RadioBadge selected={selected} />
                  </button>
                );
              })}
            </>
          )}
        </div>
      </div>

      {/* Bottom Action Bar */}
      <div className="shrink-0 bg-white dark:bg-[#131E2E] border-t border-[#E6EDF7] dark:border-[#25364E] px-4 py-3">
        <div className="max-w-xl mx-auto flex items-center gap-3">
          {step === 1 ? (
            <button
              type="button"
              disabled={!canProceedFromStep1}
              onClick={() => onUpdateWizard({ step: 2 })}
              className="w-full h-[50px] rounded-xl bg-[#005BDB] hover:bg-[#0D47A1] disabled:bg-[#CBD5E1] dark:disabled:bg-[#25364E] disabled:text-[#64748B] text-white font-display font-semibold text-[15px] shadow-sm transition-colors cursor-pointer disabled:cursor-not-allowed"
            >
              Next: Travel Context
            </button>
          ) : (
            <>
              <button
                type="button"
                onClick={() => onUpdateWizard({ step: step - 1 })}
                className="flex-none min-w-[106px] h-[50px] px-5 rounded-xl bg-white dark:bg-[#172233] border border-[#CFE0F6] dark:border-[#2C4466] text-[#005BDB] dark:text-[#8AB4F8] font-display font-semibold text-[15px] hover:bg-[#F5F9FF] cursor-pointer"
              >
                Back
              </button>
              <button
                type="button"
                onClick={() => {
                  if (step < 5) {
                    onUpdateWizard({ step: step + 1 });
                  } else {
                    onFindRoutes();
                  }
                }}
                disabled={step === 5 && !canProceedFromStep1}
                className="flex-1 h-[50px] px-5 rounded-xl bg-[#005BDB] hover:bg-[#0D47A1] disabled:opacity-45 text-white font-display font-semibold text-[15px] shadow-sm transition-colors cursor-pointer disabled:cursor-not-allowed"
              >
                {step === 2 && 'Next: Vehicle Type'}
                {step === 3 && 'Next: Road Preferences'}
                {step === 4 && 'Next: Route Preferences'}
                {step === 5 && 'Find Routes'}
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
};
