import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowLeft,
  ArrowUpDown,
  LocateFixed,
  MapPin,
  Search,
  ChevronRight,
  ChevronLeft,
  Check,
  Navigation,
  Fuel,
  UtensilsCrossed,
  Hospital,
  ParkingCircle,
  History,
  X,
  Map as MapIcon,
} from 'lucide-react';
import type {
  GeocodedPlace,
  GeoPoint,
  LocationSearchTarget,
  LocationSelection,
  NearbyFacilityCategoryId,
  RecentSearchEntry,
  RouteWizardState,
  WizardRoadPreferenceId,
  WizardRoutePriorityId,
} from '../types';
import {
  WIZARD_CONTEXTS,
  WIZARD_ROAD_PREFERENCES,
  WIZARD_ROUTE_PRIORITIES,
  WIZARD_VEHICLES,
} from '../data/preferences';
import { searchLocalDirectory } from '../data/catalog';
import {
  fetchOverpassNearby,
  reverseGeocodeNominatim,
  searchPlacesPhoton,
} from '../services/providers';
import { LeafletMapView } from '../components/LeafletMapView';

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

const STEP_TITLES = [
  'Locations',
  'Context',
  'Vehicle',
  'Road Prefs',
  'Priorities',
];

const QUICK_CATEGORIES: { id: NearbyFacilityCategoryId; label: string; icon: React.ReactNode }[] = [
  { id: 'HOSPITALS', label: 'Hospitals', icon: <Hospital className="w-4 h-4" /> },
  { id: 'FUEL_STATIONS', label: 'Fuel', icon: <Fuel className="w-4 h-4" /> },
  { id: 'RESTAURANTS_FOOD', label: 'Food', icon: <UtensilsCrossed className="w-4 h-4" /> },
  { id: 'PARKING', label: 'Parking', icon: <ParkingCircle className="w-4 h-4" /> },
];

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

  const localPlaces = searchLocalDirectory(query);
  const canFindRoutes =
    Boolean(startSelection.coordinates && startSelection.label.trim()) &&
    Boolean(destinationSelection.coordinates && destinationSelection.label.trim());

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

  const handleCategorySearch = async (catId: NearbyFacilityCategoryId, catLabel: string) => {
    setActiveTarget('DESTINATION');
    setQuery(catLabel);
    setIsSearching(true);
    const ref = userGpsLocation ?? startSelection.coordinates ?? { latitude: 28.6139, longitude: 77.209 };
    const res = await fetchOverpassNearby(ref, catId);
    setIsSearching(false);
    if (res.ok && res.places.length > 0) {
      setProviderPlaces(res.places);
      setSearchNote(res.note ?? 'Overpass OpenStreetMap');
    } else {
      setProviderPlaces([]);
      setSearchNote('Nearby provider busy — try typing a city or place name.');
    }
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

  const toggleRoadPref = (id: WizardRoadPreferenceId) => {
    const exists = wizardState.roadPreferences.includes(id);
    const next = exists
      ? wizardState.roadPreferences.filter((p) => p !== id)
      : [...wizardState.roadPreferences, id];
    onUpdateWizard({ roadPreferences: next });
  };

  const togglePriority = (id: WizardRoutePriorityId) => {
    const exists = wizardState.routePriorities.includes(id);
    const next = exists
      ? wizardState.routePriorities.filter((p) => p !== id)
      : [...wizardState.routePriorities, id];
    onUpdateWizard({ routePriorities: next });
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
            <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 shadow-xl border border-[#C9D8ED] dark:border-[#25364E] space-y-3">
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
                className="w-full h-11 rounded-xl bg-[#005BDB] text-white font-semibold text-sm hover:bg-[#092C64] transition-colors cursor-pointer"
              >
                Confirm {pickerTarget === 'STARTING_LOCATION' ? 'Location' : 'Destination'}
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-3 py-3 shrink-0">
        <div className="max-w-4xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={() => (activeTarget && !destinationOnly ? setActiveTarget(null) : onBack())}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display font-semibold text-lg truncate">
              {destinationOnly
                ? 'Choose Destination'
                : activeTarget
                ? activeTarget === 'STARTING_LOCATION'
                  ? 'Starting Location'
                  : 'Destination'
                : 'Plan Your Route'}
            </h1>
          </div>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-10 space-y-5">
          {/* Active Search Sub-mode */}
          {activeTarget ? (
            <div className="space-y-4">
              <div className="flex items-center gap-2 bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] rounded-2xl px-3.5 py-2.5 shadow-sm focus-within:ring-2 focus-within:ring-[#005BDB]">
                <Search className="w-5 h-5 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
                <input
                  autoFocus
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder={
                    activeTarget === 'STARTING_LOCATION'
                      ? 'Search your starting location'
                      : 'Search destination in India'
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
                    className="min-h-[40px] px-3.5 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-[#EAF3FF] text-xs font-semibold flex items-center gap-2 cursor-pointer hover:brightness-95"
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
                  className="min-h-[40px] px-3.5 rounded-xl bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white text-xs font-semibold flex items-center gap-2 cursor-pointer hover:bg-[#EFF4FC] dark:hover:bg-[#1B293D]"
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
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6] px-1">
                  {searchNote}
                </p>
              )}

              {/* Provider Results */}
              {providerPlaces.length > 0 && (
                <section className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E] overflow-hidden">
                  {providerPlaces.map((place) => (
                    <button
                      key={place.id}
                      type="button"
                      onClick={() => handleSelectPlace(place)}
                      className="w-full px-4 py-3 flex items-start gap-3 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
                    >
                      <MapPin className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] mt-1 shrink-0" />
                      <div className="min-w-0 flex-1">
                        <p className="text-sm font-medium text-[#101C32] dark:text-white line-clamp-1">
                          {place.title}
                        </p>
                        <p className="text-xs text-[#465873] dark:text-[#BDC1C6] line-clamp-1">
                          {place.subtitle}
                        </p>
                      </div>
                    </button>
                  ))}
                </section>
              )}

              {/* Local India Directory Results */}
              <section className="space-y-2">
                <h2 className="text-xs font-semibold text-[#465873] dark:text-[#BDC1C6] px-1">
                  {query.trim().length > 0 ? 'India Directory Matches' : 'Popular Indian Destinations & Cities'}
                </h2>
                <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E] overflow-hidden">
                  {localPlaces.map((place) => (
                    <button
                      key={place.id}
                      type="button"
                      onClick={() => handleSelectPlace(place)}
                      className="w-full px-4 py-3 flex items-start gap-3 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
                    >
                      <MapPin className="w-4 h-4 text-[#465873] dark:text-[#8AB4F8] mt-1 shrink-0" />
                      <div className="min-w-0 flex-1">
                        <p className="text-sm font-medium text-[#101C32] dark:text-white line-clamp-1">
                          {place.title}
                        </p>
                        <p className="text-xs text-[#465873] dark:text-[#BDC1C6] line-clamp-1">
                          {place.subtitle} · Local demo data
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              </section>
            </div>
          ) : (
            /* 5-Step Route Planner Wizard */
            <div className="space-y-5">
              {/* Stepper Bar */}
              <div className="flex items-center gap-1 overflow-x-auto pb-1">
                {STEP_TITLES.map((title, idx) => {
                  const stepNum = idx + 1;
                  const active = wizardState.step === stepNum;
                  const done = wizardState.step > stepNum;
                  return (
                    <button
                      key={title}
                      type="button"
                      onClick={() => onUpdateWizard({ step: stepNum })}
                      className={`px-3 py-2 rounded-xl text-xs font-semibold whitespace-nowrap shrink-0 flex items-center gap-1.5 transition-colors cursor-pointer ${
                        active
                          ? 'bg-[#005BDB] text-white'
                          : done
                          ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-[#EAF3FF]'
                          : 'bg-white dark:bg-[#131E2E] text-[#465873] dark:text-[#BDC1C6] border border-[#C9D8ED] dark:border-[#25364E]'
                      }`}
                    >
                      {done ? <Check className="w-3.5 h-3.5" /> : <span>{stepNum}.</span>}
                      <span>{title}</span>
                    </button>
                  );
                })}
              </div>

              {/* Step 1: Locations */}
              {wizardState.step === 1 && (
                <div className="space-y-4">
                  <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] shadow-sm space-y-3">
                    <div className="flex items-center gap-3">
                      <div className="flex-1 space-y-2.5 min-w-0">
                        <button
                          type="button"
                          onClick={() => setActiveTarget('STARTING_LOCATION')}
                          className="w-full min-h-[48px] px-3.5 py-2.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] flex items-center gap-3 text-left hover:border-[#005BDB] transition-colors cursor-pointer"
                        >
                          <span className="w-3 h-3 rounded-full bg-[#1E8E3E] shrink-0" />
                          <div className="min-w-0 flex-1">
                            <p className="text-[11px] text-[#465873] dark:text-[#BDC1C6]">From</p>
                            <p className="text-sm font-medium text-[#101C32] dark:text-white truncate">
                              {startSelection.label || 'Search starting location'}
                            </p>
                          </div>
                        </button>

                        <button
                          type="button"
                          onClick={() => setActiveTarget('DESTINATION')}
                          className="w-full min-h-[48px] px-3.5 py-2.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] flex items-center gap-3 text-left hover:border-[#005BDB] transition-colors cursor-pointer"
                        >
                          <MapPin className="w-4 h-4 text-[#D93025] shrink-0" />
                          <div className="min-w-0 flex-1">
                            <p className="text-[11px] text-[#465873] dark:text-[#BDC1C6]">To</p>
                            <p className="text-sm font-medium text-[#101C32] dark:text-white truncate">
                              {destinationSelection.label || 'Choose destination'}
                            </p>
                          </div>
                        </button>
                      </div>

                      <button
                        type="button"
                        onClick={onSwapLocations}
                        aria-label="Swap starting location and destination"
                        className="w-11 h-11 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#005BDB] dark:text-[#8AB4F8] flex items-center justify-center shrink-0 hover:brightness-95 cursor-pointer"
                      >
                        <ArrowUpDown className="w-5 h-5" />
                      </button>
                    </div>

                    <div className="flex flex-wrap gap-2 pt-1">
                      <button
                        type="button"
                        onClick={onUseCurrentGps}
                        className="min-h-[38px] px-3 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white flex items-center gap-1.5 cursor-pointer hover:border-[#005BDB]"
                      >
                        <LocateFixed className="w-3.5 h-3.5 text-[#005BDB] dark:text-[#8AB4F8]" />
                        <span>Use GPS</span>
                      </button>
                      {QUICK_CATEGORIES.map((cat) => (
                        <button
                          key={cat.id}
                          type="button"
                          onClick={() => handleCategorySearch(cat.id, cat.label)}
                          className="min-h-[38px] px-3 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white flex items-center gap-1.5 cursor-pointer hover:border-[#005BDB]"
                        >
                          <span className="text-[#005BDB] dark:text-[#8AB4F8]">{cat.icon}</span>
                          <span>{cat.label}</span>
                        </button>
                      ))}
                    </div>
                  </div>

                  {/* Quick Recent Searches */}
                  {recentSearches.length > 0 && (
                    <section className="space-y-2">
                      <h2 className="text-xs font-semibold text-[#465873] dark:text-[#BDC1C6] px-1">
                        Recent Searches
                      </h2>
                      <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
                        {recentSearches.slice(0, 5).map((entry) => (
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
                            className="w-full px-4 py-3 flex items-center gap-3 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
                          >
                            <History className="w-4 h-4 text-[#7285A0] shrink-0" />
                            <div className="min-w-0 flex-1">
                              <p className="text-sm font-medium text-[#101C32] dark:text-white truncate">
                                {entry.primaryLabel}
                              </p>
                              <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                                {entry.secondaryLabel}
                              </p>
                            </div>
                          </button>
                        ))}
                      </div>
                    </section>
                  )}
                </div>
              )}

              {/* Step 2: Travel Context */}
              {wizardState.step === 2 && (
                <section className="space-y-3">
                  <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                    What is the context of your trip?
                  </h2>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {WIZARD_CONTEXTS.map((ctx) => {
                      const selected = wizardState.selectedContext === ctx.id;
                      return (
                        <button
                          key={ctx.id}
                          type="button"
                          onClick={() => onUpdateWizard({ selectedContext: ctx.id })}
                          className={`p-4 rounded-2xl border text-left transition-colors cursor-pointer ${
                            selected
                              ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] dark:border-[#8AB4F8]'
                              : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] hover:border-[#005BDB]'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-semibold text-sm text-[#101C32] dark:text-white">
                              {ctx.label}
                            </span>
                            {selected && <Check className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />}
                          </div>
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-1">
                            {ctx.description}
                          </p>
                        </button>
                      );
                    })}
                  </div>
                </section>
              )}

              {/* Step 3: Vehicle */}
              {wizardState.step === 3 && (
                <section className="space-y-3">
                  <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                    Select your vehicle type
                  </h2>
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
                    {WIZARD_VEHICLES.map((v) => {
                      const selected = wizardState.selectedVehicle === v.id;
                      return (
                        <button
                          key={v.id}
                          type="button"
                          onClick={() => onUpdateWizard({ selectedVehicle: v.id })}
                          className={`p-4 rounded-2xl border text-left transition-colors cursor-pointer ${
                            selected
                              ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] dark:border-[#8AB4F8]'
                              : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] hover:border-[#005BDB]'
                          }`}
                        >
                          <div className="flex items-center justify-between gap-2">
                            <span className="font-semibold text-sm text-[#101C32] dark:text-white">
                              {v.label}
                            </span>
                            {selected && <Check className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />}
                          </div>
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-1">
                            {v.description}
                          </p>
                        </button>
                      );
                    })}
                  </div>
                </section>
              )}

              {/* Step 4: Road Preferences */}
              {wizardState.step === 4 && (
                <section className="space-y-3">
                  <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                    Preferred road conditions
                  </h2>
                  <div className="space-y-2.5">
                    {WIZARD_ROAD_PREFERENCES.map((pref) => {
                      const selected = wizardState.roadPreferences.includes(pref.id);
                      return (
                        <button
                          key={pref.id}
                          type="button"
                          onClick={() => toggleRoadPref(pref.id)}
                          className={`w-full p-4 rounded-2xl border text-left flex items-center justify-between gap-3 transition-colors cursor-pointer ${
                            selected
                              ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] dark:border-[#8AB4F8]'
                              : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] hover:border-[#005BDB]'
                          }`}
                        >
                          <div className="min-w-0">
                            <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                              {pref.label}
                            </p>
                            <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-0.5">
                              {pref.description}
                            </p>
                          </div>
                          <span
                            className={`w-5 h-5 rounded-md border flex items-center justify-center shrink-0 ${
                              selected
                                ? 'bg-[#005BDB] border-[#005BDB] text-white'
                                : 'border-[#7285A0]'
                            }`}
                          >
                            {selected && <Check className="w-3.5 h-3.5" />}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </section>
              )}

              {/* Step 5: Route Priorities */}
              {wizardState.step === 5 && (
                <section className="space-y-3">
                  <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                    Choose your route priorities
                  </h2>
                  <div className="space-y-2.5">
                    {WIZARD_ROUTE_PRIORITIES.map((pri) => {
                      const selected = wizardState.routePriorities.includes(pri.id);
                      return (
                        <button
                          key={pri.id}
                          type="button"
                          onClick={() => togglePriority(pri.id)}
                          className={`w-full p-4 rounded-2xl border text-left flex items-center justify-between gap-3 transition-colors cursor-pointer ${
                            selected
                              ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] dark:border-[#8AB4F8]'
                              : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] hover:border-[#005BDB]'
                          }`}
                        >
                          <div className="min-w-0">
                            <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                              {pri.label}
                            </p>
                            <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-0.5">
                              {pri.description}
                            </p>
                          </div>
                          <span
                            className={`w-5 h-5 rounded-md border flex items-center justify-center shrink-0 ${
                              selected
                                ? 'bg-[#005BDB] border-[#005BDB] text-white'
                                : 'border-[#7285A0]'
                            }`}
                          >
                            {selected && <Check className="w-3.5 h-3.5" />}
                          </span>
                        </button>
                      );
                    })}
                  </div>
                </section>
              )}

              {/* Navigation Footer */}
              <div className="flex items-center justify-between gap-3 pt-2">
                {wizardState.step > 1 ? (
                  <button
                    type="button"
                    onClick={() => onUpdateWizard({ step: wizardState.step - 1 })}
                    className="h-12 px-5 rounded-xl bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] text-sm font-semibold text-[#101C32] dark:text-white flex items-center gap-1.5 hover:bg-[#EFF4FC] dark:hover:bg-[#1B293D] cursor-pointer"
                  >
                    <ChevronLeft className="w-4 h-4" />
                    <span>Previous</span>
                  </button>
                ) : (
                  <div />
                )}

                <div className="flex items-center gap-2.5 ml-auto">
                  {wizardState.step < 5 && (
                    <button
                      type="button"
                      onClick={() => onUpdateWizard({ step: wizardState.step + 1 })}
                      className="h-12 px-5 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-sm font-semibold text-[#092C64] dark:text-[#EAF3FF] flex items-center gap-1.5 hover:brightness-95 cursor-pointer"
                    >
                      <span>Next</span>
                      <ChevronRight className="w-4 h-4" />
                    </button>
                  )}

                  <button
                    type="button"
                    disabled={!canFindRoutes}
                    onClick={onFindRoutes}
                    className="h-12 px-6 rounded-xl bg-[#005BDB] text-white text-sm font-semibold flex items-center gap-2 hover:bg-[#092C64] disabled:opacity-45 disabled:cursor-not-allowed transition-colors cursor-pointer"
                  >
                    <Navigation className="w-4 h-4" />
                    <span>Find Routes</span>
                  </button>
                </div>
              </div>
              {!canFindRoutes && (
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6] text-right">
                  Select both a starting location and destination to calculate routes.
                </p>
              )}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
