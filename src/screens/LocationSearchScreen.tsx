import { useEffect, useState } from 'react';
import {
  ArrowUpDown,
  Check,
  Crosshair,
  Fuel,
  Hospital,
  Hotel,
  Map as MapIcon,
  MapPin,
  ParkingSquare,
  Search,
  Utensils,
  X,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import {
  GeocodedPlace,
  GeoPoint,
  LocationSearchTarget,
  NearbyFacilityCategory,
  WIZARD_ROAD_PREFERENCES,
  WIZARD_ROUTE_PRIORITIES,
  WIZARD_TRAVEL_CONTEXTS,
  WIZARD_VEHICLE_TYPES,
  wizardToTravelPreferences,
} from '../types/models';
import {
  WIZARD_CONTEXT_ICON_MAP,
  WIZARD_PRIORITY_ICON_MAP,
  WIZARD_ROAD_ICON_MAP,
  WIZARD_STEP_ILLUSTRATION,
  WIZARD_VEHICLE_ICON_MAP,
} from '../assets/premiumAssets';
import { PremiumIllustration, PremiumIsometricIcon } from '../components/PremiumIcons';
import {
  OptionRow,
  PrimaryButton,
  ScreenHeader,
  SecondaryButton,
  StickyBottomBar,
  SurfaceCard,
} from '../components/DesignSystem';
import { reverseGeocode, searchNearbyCategoryPois, searchPlaces } from '../lib/providers';
import { MANUAL_CITIES } from '../data/nearbyEmergencyData';
import { ContextRouteMap } from '../components/ContextRouteMap';

const QUICK_CATEGORIES: { id: NearbyFacilityCategory; label: string; icon: typeof Hospital }[] = [
  { id: 'HOSPITALS', label: 'Hospitals', icon: Hospital },
  { id: 'RESTAURANTS_FOOD', label: 'Food', icon: Utensils },
  { id: 'FUEL_STATIONS', label: 'Fuel', icon: Fuel },
  { id: 'HOTELS', label: 'Hotels', icon: Hotel },
  { id: 'PARKING', label: 'Parking', icon: ParkingSquare },
];

const STEP_META = [
  {
    step: 1,
    title: 'Plan Your Route',
    short: 'Locations',
    subtitle: 'Choose your starting point and destination to begin.',
  },
  {
    step: 2,
    title: 'Travel Context',
    short: 'Context',
    subtitle: 'Tell us the purpose of your journey for context-aware routing.',
  },
  {
    step: 3,
    title: 'Vehicle Selection',
    short: 'Vehicle',
    subtitle: 'Select the vehicle you are travelling in.',
  },
  {
    step: 4,
    title: 'Road Preferences',
    short: 'Road Quality',
    subtitle: 'Pick road surface and corridor preferences.',
  },
  {
    step: 5,
    title: 'Route Preferences',
    short: 'Priorities',
    subtitle: 'Choose your routing priorities and review your trip summary.',
  },
];

export function LocationSearchScreen() {
  const {
    startSelection,
    destinationSelection,
    setStartSelection,
    setDestinationSelection,
    swapLocations,
    selectGeocodedPlace,
    userGpsLocation,
    refreshGpsLocation,
    wizard,
    setWizard,
    executeFindRoutes,
    popHome,
    pushHome,
    mapCenter,
    mapZoom,
    settings,
  } = useApp();

  const [activeSearchTarget, setActiveSearchTarget] = useState<LocationSearchTarget | null>(null);
  const [pickerTarget, setPickerTarget] = useState<LocationSearchTarget | null>(null);
  const [pickerCenter, setPickerCenter] = useState<GeoPoint>(
    userGpsLocation ?? {
      latitude: mapCenter.latitude || 20.5937,
      longitude: mapCenter.longitude || 78.9629,
    }
  );
  const [pickerZoom, setPickerZoom] = useState<number>(userGpsLocation ? 14 : Math.max(mapZoom, 5));
  const [pickerLabel, setPickerLabel] = useState<string>('Move map to pick a location');
  const [pickerSubtitle, setPickerSubtitle] = useState<string>('');
  const [pickerLoading, setPickerLoading] = useState(false);

  const [query, setQuery] = useState('');
  const [results, setResults] = useState<GeocodedPlace[]>([]);
  const [searching, setSearching] = useState(false);

  // Debounced Photon autocomplete
  useEffect(() => {
    if (!activeSearchTarget) return;
    if (query.trim().length < 2) {
      setResults([]);
      setSearching(false);
      return;
    }
    let cancelled = false;
    setSearching(true);
    const t = setTimeout(async () => {
      const places = await searchPlaces(query, userGpsLocation ?? mapCenter);
      if (!cancelled) {
        setResults(places);
        setSearching(false);
      }
    }, 280);
    return () => {
      cancelled = true;
      clearTimeout(t);
    };
  }, [query, activeSearchTarget, userGpsLocation, mapCenter]);

  // Reverse geocode picker center
  useEffect(() => {
    if (!pickerTarget) return;
    let cancelled = false;
    setPickerLoading(true);
    const t = setTimeout(async () => {
      const info = await reverseGeocode(pickerCenter);
      if (!cancelled) {
        setPickerLabel(info.displayName);
        setPickerSubtitle(info.subtitle);
        setPickerLoading(false);
      }
    }, 350);
    return () => {
      cancelled = true;
      clearTimeout(t);
    };
  }, [pickerCenter, pickerTarget]);

  const handleUseGps = (target: LocationSearchTarget) => {
    if (userGpsLocation) {
      const sel = {
        label: 'Current GPS Location',
        subtitle: `${userGpsLocation.latitude.toFixed(4)}, ${userGpsLocation.longitude.toFixed(4)}`,
        coordinates: userGpsLocation,
        sourceKind: 'CURRENT_GPS' as const,
      };
      if (target === 'STARTING_LOCATION') setStartSelection(sel);
      else setDestinationSelection(sel);
      setActiveSearchTarget(null);
    } else {
      refreshGpsLocation(true, target === 'STARTING_LOCATION');
      const fallback = {
        label: 'New Delhi (Default)',
        subtitle: 'Delhi — grant GPS permission for live location',
        coordinates: { latitude: 28.6139, longitude: 77.209 },
        sourceKind: 'LOCAL_DEMO' as const,
      };
      if (target === 'STARTING_LOCATION') setStartSelection(fallback);
      else setDestinationSelection(fallback);
      setActiveSearchTarget(null);
    }
  };

  const handleCategoryQuick = async (category: NearbyFacilityCategory) => {
    setSearching(true);
    const center = userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 };
    const pois = await searchNearbyCategoryPois(center, category);
    setResults(pois);
    setSearching(false);
  };

  // Interactive Map Picker view
  if (pickerTarget) {
    return (
      <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
        <ScreenHeader
          title={pickerTarget === 'STARTING_LOCATION' ? 'Pick Starting Location' : 'Pick Destination'}
          subtitle="Drag the map under the pin to choose exact coordinates"
          onBack={() => setPickerTarget(null)}
        />

        <div className="relative flex-1 min-h-[260px]">
          <ContextRouteMap
            center={pickerCenter}
            zoom={pickerZoom}
            userGpsLocation={userGpsLocation}
            showOsmTiles={settings.showOsmTiles}
            isPickerMode
            onViewportChanged={(c, z) => {
              setPickerCenter(c);
              setPickerZoom(z);
            }}
          />
        </div>

        <div className="border-t border-[#e3e8f0] dark:border-[#1f2e42] bg-white dark:bg-[#111b29] cr-shadow-sheet">
          <div className="max-w-3xl mx-auto p-4 sm:p-5 flex flex-col gap-3.5">
            <div className="flex items-start gap-3">
              <div className="w-10 h-10 rounded-xl bg-[#e8f0fe] dark:bg-[#1a73e8]/20 flex items-center justify-center shrink-0">
                <MapPin className="w-5 h-5 text-[#1a73e8] dark:text-[#8ab4f8]" />
              </div>
              <div className="min-w-0 flex-1">
                <p className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] truncate">
                  {pickerLoading ? 'Resolving address...' : pickerLabel}
                </p>
                <p className="text-xs text-[#566070] dark:text-[#aeb8c7] truncate tabular-nums mt-0.5">
                  {pickerSubtitle ||
                    `${pickerCenter.latitude.toFixed(4)}, ${pickerCenter.longitude.toFixed(4)}`}
                </p>
              </div>
            </div>
            <PrimaryButton
              onClick={() => {
                const sel = {
                  label: pickerLabel,
                  subtitle:
                    pickerSubtitle ||
                    `${pickerCenter.latitude.toFixed(4)}, ${pickerCenter.longitude.toFixed(4)}`,
                  coordinates: pickerCenter,
                  sourceKind: 'MAP_PICKER' as const,
                  isGeocodedName: true,
                };
                if (pickerTarget === 'STARTING_LOCATION') setStartSelection(sel);
                else setDestinationSelection(sel);
                setPickerTarget(null);
                setActiveSearchTarget(null);
              }}
              className="w-full"
            >
              {pickerTarget === 'STARTING_LOCATION' ? 'Confirm Starting Point' : 'Confirm Destination'}
            </PrimaryButton>
          </div>
        </div>
      </div>
    );
  }

  // Focused Search view
  if (activeSearchTarget) {
    const isStart = activeSearchTarget === 'STARTING_LOCATION';
    return (
      <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
        <ScreenHeader
          title={isStart ? 'Starting Location' : 'Choose Destination'}
          subtitle="Search places, pick a city, or pin directly on the map"
          onBack={() => {
            setActiveSearchTarget(null);
            setQuery('');
            setResults([]);
          }}
        />

        <div className="flex-1 overflow-y-auto cr-scroll">
          <div className="max-w-3xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
            <div className="relative">
              <Search className="w-5 h-5 text-[#1a73e8] dark:text-[#8ab4f8] absolute left-4 top-1/2 -translate-y-1/2" />
              <input
                autoFocus
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder={isStart ? 'Search your starting location' : 'Search destination in India'}
                className="w-full h-12 pl-12 pr-11 rounded-2xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-white dark:bg-[#111b29] text-sm cr-shadow-sm focus:border-[#1a73e8] dark:focus:border-[#8ab4f8]"
              />
              {query && (
                <button
                  type="button"
                  onClick={() => setQuery('')}
                  aria-label="Clear search"
                  className="absolute right-2 top-1/2 -translate-y-1/2 w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cursor-pointer"
                >
                  <X className="w-4 h-4" />
                </button>
              )}
            </div>

            <div className="flex flex-wrap gap-2">
              {isStart && (
                <SecondaryButton
                  onClick={() => handleUseGps(activeSearchTarget)}
                  className="h-10 px-3.5 text-xs"
                >
                  <Crosshair className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8]" />
                  Use current GPS
                </SecondaryButton>
              )}
              <SecondaryButton
                onClick={() => {
                  setPickerCenter(userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 });
                  setPickerTarget(activeSearchTarget);
                }}
                className="h-10 px-3.5 text-xs"
              >
                <MapIcon className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8]" />
                Choose from map
              </SecondaryButton>
            </div>

            <div className="flex gap-2 overflow-x-auto pb-1 cr-scroll">
              {QUICK_CATEGORIES.map(({ id, label, icon: Icon }) => (
                <button
                  key={id}
                  type="button"
                  onClick={() => handleCategoryQuick(id)}
                  className="min-h-[38px] px-3.5 rounded-xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] text-xs font-semibold text-[#566070] dark:text-[#aeb8c7] hover:text-[#1a73e8] hover:border-[#1a73e8] flex items-center gap-1.5 whitespace-nowrap shrink-0 cr-press cursor-pointer"
                >
                  <Icon className="w-3.5 h-3.5" />
                  {label}
                </button>
              ))}
            </div>

            {searching && (
              <div className="py-8 flex items-center justify-center gap-2.5 text-sm text-[#566070] dark:text-[#aeb8c7]">
                <PremiumIsometricIcon icon="state_loading" size={28} className="animate-spin" />
                Searching places...
              </div>
            )}

            {!searching && results.length > 0 && (
              <SurfaceCard padding="p-0" className="overflow-hidden divide-y divide-[#edf2f9] dark:divide-[#1f2e42]">
                {results.map((place) => (
                  <button
                    key={place.id}
                    type="button"
                    onClick={() => {
                      selectGeocodedPlace(activeSearchTarget, place);
                      setActiveSearchTarget(null);
                      setQuery('');
                      setResults([]);
                    }}
                    className="w-full px-4 py-3.5 flex items-start gap-3 text-left hover:bg-[#f4f7fc] dark:hover:bg-[#162233] transition-colors cursor-pointer"
                  >
                    <div className="w-9 h-9 rounded-xl bg-[#e8f0fe] dark:bg-[#1a73e8]/20 flex items-center justify-center shrink-0 mt-0.5">
                      <MapPin className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8]" />
                    </div>
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb] truncate">
                        {place.title}
                      </p>
                      <p className="text-xs text-[#566070] dark:text-[#aeb8c7] truncate mt-0.5">
                        {place.subtitle}
                      </p>
                    </div>
                  </button>
                ))}
              </SurfaceCard>
            )}

            {!searching && query.trim().length < 2 && results.length === 0 && (
              <div className="flex flex-col gap-2.5">
                <p className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                  Popular Indian Cities
                </p>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {MANUAL_CITIES.map((c) => (
                    <button
                      key={c.id}
                      type="button"
                      onClick={() => {
                        selectGeocodedPlace(activeSearchTarget, {
                          id: c.id,
                          title: c.cityName,
                          subtitle: c.state,
                          coordinates: { latitude: c.latitude, longitude: c.longitude },
                          provenance: 'LOCAL_DEMO',
                        });
                        setActiveSearchTarget(null);
                      }}
                      className="p-3.5 rounded-2xl border border-[#e3e8f0] dark:border-[#1f2e42] bg-white dark:bg-[#111b29] hover:border-[#1a73e8] dark:hover:border-[#8ab4f8] cr-shadow-sm cr-press text-left cursor-pointer"
                    >
                      <p className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                        {c.cityName}
                      </p>
                      <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">{c.state}</p>
                    </button>
                  ))}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    );
  }

  // 5-Step Route Planning Wizard
  const currentMeta = STEP_META[wizard.step - 1];
  const stepRaster = WIZARD_STEP_ILLUSTRATION[wizard.step] ?? 'routePlannerBanner';
  const canProceedStep1 = Boolean(destinationSelection.coordinates);
  const setStep = (s: number) => setWizard((prev) => ({ ...prev, step: s }));

  const handleFindRoutes = () => {
    const prefs = wizardToTravelPreferences(wizard);
    executeFindRoutes(prefs);
    pushHome({ screen: 'route_alternatives' });
  };

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title={currentMeta.title}
        subtitle={`Step ${wizard.step} of 5 · ${wizard.step * 20}% complete`}
        progress={(wizard.step / 5) * 100}
        onBack={() => (wizard.step > 1 ? setStep(wizard.step - 1) : popHome())}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 sm:p-6">
          <div className="grid grid-cols-1 lg:grid-cols-[310px_1fr] gap-6 items-start">
            {/* Desktop Step Visual Rail */}
            <aside className="hidden lg:flex flex-col gap-4 lg:sticky lg:top-6">
              <SurfaceCard padding="p-4" className="flex flex-col gap-4">
                <PremiumIllustration
                  asset={stepRaster}
                  alt={currentMeta.title}
                  aspectClass={wizard.step === 1 ? 'aspect-[16/10]' : 'aspect-square'}
                  containerClassName="w-full"
                />

                <div className="flex flex-col gap-1">
                  {STEP_META.map((s) => {
                    const isCurrent = s.step === wizard.step;
                    const isDone = s.step < wizard.step;
                    const locked = s.step > 1 && !canProceedStep1;
                    return (
                      <button
                        key={s.step}
                        type="button"
                        disabled={locked}
                        onClick={() => setStep(s.step)}
                        className={`w-full px-3 py-2 rounded-xl flex items-center gap-3 text-left transition-colors ${
                          isCurrent
                            ? 'bg-[#e8f0fe] dark:bg-[#1a73e8]/20 text-[#0b3b8c] dark:text-[#dce8ff]'
                            : locked
                            ? 'opacity-45 cursor-not-allowed text-[#566070]'
                            : 'hover:bg-[#f4f7fc] dark:hover:bg-[#162233] text-[#566070] dark:text-[#aeb8c7] cursor-pointer'
                        }`}
                      >
                        <span
                          className={`w-6 h-6 rounded-full text-[11px] font-bold flex items-center justify-center shrink-0 tabular-nums ${
                            isCurrent
                              ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c]'
                              : isDone
                              ? 'bg-[#16a34a] text-white'
                              : 'bg-[#edf2f9] dark:bg-[#1c2b40] text-[#566070] dark:text-[#aeb8c7]'
                          }`}
                        >
                          {isDone ? <Check className="w-3.5 h-3.5 stroke-[2.8]" /> : s.step}
                        </span>
                        <span className="text-xs font-semibold truncate">{s.title}</span>
                      </button>
                    );
                  })}
                </div>
              </SurfaceCard>
            </aside>

            {/* Main Interactive Step Panel */}
            <div className="flex flex-col gap-4 min-w-0">
              {/* Mobile Step Visual Header */}
              <div className="lg:hidden">
                {wizard.step === 1 ? (
                  <PremiumIllustration
                    asset={stepRaster}
                    alt="Indian highway navigation route planner"
                    aspectClass="aspect-[16/7]"
                    containerClassName="w-full cr-shadow-sm"
                  />
                ) : (
                  <SurfaceCard padding="p-3.5" className="flex items-center gap-3.5">
                    <PremiumIllustration
                      asset={stepRaster}
                      alt={currentMeta.title}
                      aspectClass="aspect-square"
                      containerClassName="w-20 h-20 shrink-0"
                    />
                    <div className="min-w-0 flex-1">
                      <h2 className="text-lg font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] leading-tight">
                        {currentMeta.title}
                      </h2>
                      <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-1 leading-relaxed">
                        {currentMeta.subtitle}
                      </p>
                    </div>
                  </SurfaceCard>
                )}
              </div>

              <div className={wizard.step === 1 ? '' : 'hidden lg:block'}>
                <h2 className="text-[22px] font-bold font-display tracking-[-0.015em] text-[#0f1e36] dark:text-[#f3f6fb]">
                  {currentMeta.title}
                </h2>
                <p className="text-sm text-[#566070] dark:text-[#aeb8c7] mt-1">
                  {currentMeta.subtitle}
                </p>
              </div>

              {wizard.step === 1 && (
                <div className="flex flex-col gap-4">
                  <SurfaceCard padding="p-3.5" className="flex items-center gap-2.5">
                    <div className="flex flex-col items-center gap-1 py-3 px-0.5 shrink-0">
                      <span className="w-2.5 h-2.5 rounded-full bg-[#16a34a]" />
                      <span className="w-px h-7 border-l border-dashed border-[#cfd8e3] dark:border-[#2c3d54]" />
                      <span className="w-2.5 h-2.5 rounded-full bg-[#d32f2f]" />
                    </div>

                    <div className="flex-1 flex flex-col gap-2.5 min-w-0">
                      <button
                        type="button"
                        onClick={() => setActiveSearchTarget('STARTING_LOCATION')}
                        className="w-full h-12 px-3.5 rounded-xl bg-[#f4f7fc] dark:bg-[#162233] border border-[#e3e8f0] dark:border-[#1f2e42] hover:border-[#1a73e8] flex items-center text-left cr-press cursor-pointer"
                      >
                        <span
                          className={`text-sm truncate ${
                            startSelection.label
                              ? 'text-[#0f1e36] dark:text-[#f3f6fb] font-semibold'
                              : 'text-[#566070] dark:text-[#aeb8c7]'
                          }`}
                        >
                          {startSelection.label || 'Starting location (GPS or search)'}
                        </span>
                      </button>

                      <button
                        type="button"
                        onClick={() => setActiveSearchTarget('DESTINATION')}
                        className="w-full h-12 px-3.5 rounded-xl bg-[#f4f7fc] dark:bg-[#162233] border border-[#e3e8f0] dark:border-[#1f2e42] hover:border-[#1a73e8] flex items-center text-left cr-press cursor-pointer"
                      >
                        <span
                          className={`text-sm truncate ${
                            destinationSelection.label
                              ? 'text-[#0f1e36] dark:text-[#f3f6fb] font-semibold'
                              : 'text-[#566070] dark:text-[#aeb8c7]'
                          }`}
                        >
                          {destinationSelection.label || 'Choose destination'}
                        </span>
                      </button>
                    </div>

                    <button
                      type="button"
                      onClick={swapLocations}
                      aria-label="Swap starting location and destination"
                      className="w-11 h-11 rounded-full bg-[#f4f7fc] dark:bg-[#162233] border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center justify-center text-[#1a73e8] dark:text-[#8ab4f8] hover:bg-[#e8f0fe] dark:hover:bg-[#1a73e8]/20 shrink-0 cr-press cursor-pointer"
                    >
                      <ArrowUpDown className="w-4 h-4" />
                    </button>
                  </SurfaceCard>

                  <div className="flex flex-wrap gap-2.5">
                    <SecondaryButton
                      onClick={() => handleUseGps('STARTING_LOCATION')}
                      className="h-10 px-4 text-xs"
                    >
                      <Crosshair className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8]" />
                      Use current GPS as start
                    </SecondaryButton>
                    <SecondaryButton
                      onClick={() => {
                        setPickerCenter(userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 });
                        setPickerTarget('DESTINATION');
                      }}
                      className="h-10 px-4 text-xs"
                    >
                      <MapIcon className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8]" />
                      Pick destination on map
                    </SecondaryButton>
                  </div>
                </div>
              )}

              {wizard.step === 2 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  {WIZARD_TRAVEL_CONTEXTS.map((opt) => (
                    <OptionRow
                      key={opt.id}
                      icon={WIZARD_CONTEXT_ICON_MAP[opt.id]}
                      title={opt.label}
                      description={opt.description}
                      selected={wizard.selectedContext === opt.id}
                      trailing="check"
                      onClick={() => setWizard((p) => ({ ...p, selectedContext: opt.id }))}
                    />
                  ))}
                </div>
              )}

              {wizard.step === 3 && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
                  {WIZARD_VEHICLE_TYPES.map((opt) => (
                    <OptionRow
                      key={opt.id}
                      icon={WIZARD_VEHICLE_ICON_MAP[opt.id]}
                      title={opt.label}
                      description={opt.description}
                      selected={wizard.selectedVehicle === opt.id}
                      trailing="check"
                      onClick={() => setWizard((p) => ({ ...p, selectedVehicle: opt.id }))}
                    />
                  ))}
                </div>
              )}

              {wizard.step === 4 && (
                <div className="flex flex-col gap-2.5">
                  {WIZARD_ROAD_PREFERENCES.map((opt) => {
                    const selected = wizard.roadPreferences.includes(opt.id);
                    return (
                      <OptionRow
                        key={opt.id}
                        icon={WIZARD_ROAD_ICON_MAP[opt.id]}
                        title={opt.label}
                        description={opt.description}
                        selected={selected}
                        trailing="check"
                        onClick={() =>
                          setWizard((p) => ({
                            ...p,
                            roadPreferences: selected
                              ? p.roadPreferences.filter((x) => x !== opt.id)
                              : [...p.roadPreferences, opt.id],
                          }))
                        }
                      />
                    );
                  })}
                </div>
              )}

              {wizard.step === 5 && (
                <div className="flex flex-col gap-4">
                  <div className="flex flex-col gap-2.5">
                    {WIZARD_ROUTE_PRIORITIES.map((opt) => {
                      const selected = wizard.routePriorities.includes(opt.id);
                      return (
                        <OptionRow
                          key={opt.id}
                          icon={WIZARD_PRIORITY_ICON_MAP[opt.id]}
                          title={opt.label}
                          description={opt.description}
                          selected={selected}
                          trailing="check"
                          onClick={() =>
                            setWizard((p) => ({
                              ...p,
                              routePriorities: selected
                                ? p.routePriorities.filter((x) => x !== opt.id)
                                : [...p.routePriorities, opt.id],
                            }))
                          }
                        />
                      );
                    })}
                  </div>

                  <SurfaceCard
                    padding="p-4"
                    className="bg-[#f4f7fc] dark:bg-[#162233] flex flex-col gap-1.5 text-xs text-[#566070] dark:text-[#aeb8c7]"
                  >
                    <p className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                      Trip Summary
                    </p>
                    <p>
                      <strong className="text-[#1c2431] dark:text-[#edf1f7]">From:</strong>{' '}
                      {startSelection.label || 'Current / Default Location'}
                    </p>
                    <p>
                      <strong className="text-[#1c2431] dark:text-[#edf1f7]">To:</strong>{' '}
                      {destinationSelection.label || 'Not selected'}
                    </p>
                    <p>
                      <strong className="text-[#1c2431] dark:text-[#edf1f7]">Profile:</strong>{' '}
                      {WIZARD_TRAVEL_CONTEXTS.find((c) => c.id === wizard.selectedContext)?.label} ·{' '}
                      {WIZARD_VEHICLE_TYPES.find((v) => v.id === wizard.selectedVehicle)?.label}
                    </p>
                  </SurfaceCard>
                </div>
              )}
            </div>
          </div>
        </div>
      </div>

      <StickyBottomBar>
        {wizard.step > 1 && (
          <SecondaryButton onClick={() => setStep(wizard.step - 1)} className="flex-[0.65] sm:flex-none sm:min-w-[120px]">
            Back
          </SecondaryButton>
        )}
        <PrimaryButton
          disabled={wizard.step === 1 && !canProceedStep1}
          onClick={() => {
            if (wizard.step < 5) setStep(wizard.step + 1);
            else handleFindRoutes();
          }}
          className="flex-1 sm:ml-auto sm:flex-none sm:min-w-[200px]"
        >
          {wizard.step < 5 ? 'Continue' : 'Find Routes'}
        </PrimaryButton>
      </StickyBottomBar>
    </div>
  );
}
