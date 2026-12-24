import { createContext, ReactNode, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import {
  AppSettingsState,
  BottomNavTab,
  Destination,
  EmergencyFacility,
  ExploreRoute,
  GeocodedPlace,
  GeoPoint,
  GpsBannerStatus,
  HazardCategory,
  HazardReport,
  HomeRoute,
  LocationSearchTarget,
  LocationSelection,
  NearbyPlace,
  RecentSearchEntry,
  RouteAlternative,
  RouteWizardState,
  RoutingResult,
  TrafficStatus,
  TravelPreferencesState,
  UserProfile,
  wizardToTravelPreferences,
} from '../types/models';
import { storage } from '../lib/storage';
import { findRoutes } from '../lib/providers';
import { getDestinationCityState } from '../data/exploreData';

const DEFAULT_INDIA_CENTER: GeoPoint = { latitude: 20.5937, longitude: 78.9629 };
const DEFAULT_CENTER_DELHI: GeoPoint = { latitude: 28.6139, longitude: 77.209 };

export interface AppContextValue {
  // Navigation
  activeTab: BottomNavTab;
  setActiveTab: (tab: BottomNavTab) => void;
  homeStack: HomeRoute[];
  currentHome: HomeRoute;
  pushHome: (route: HomeRoute) => void;
  popHome: () => void;
  resetHomeTo: (route: HomeRoute) => void;
  exploreStack: ExploreRoute[];
  currentExplore: ExploreRoute;
  pushExplore: (route: ExploreRoute) => void;
  popExplore: () => void;
  openDestinationDetails: (destinationId: string) => void;
  openProfile: () => void;
  showToast: (msg: string) => void;
  toastMessage: string | null;

  // Map & GPS
  mapCenter: GeoPoint;
  mapZoom: number;
  setMapViewport: (center: GeoPoint, zoom: number) => void;
  userGpsLocation: GeoPoint | null;
  gpsStatus: GpsBannerStatus;
  refreshGpsLocation: (centerIfIdle?: boolean, setStartIfUnset?: boolean) => void;
  trafficStatus: TrafficStatus;
  showLiveTraffic: boolean;

  // Route planning
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  setStartSelection: (sel: LocationSelection) => void;
  setDestinationSelection: (sel: LocationSelection) => void;
  swapLocations: () => void;
  wizard: RouteWizardState;
  setWizard: (updater: (prev: RouteWizardState) => RouteWizardState) => void;
  resetWizardToStep1: () => void;
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  setSelectedRouteIndex: (idx: number) => void;
  selectedRoute: RouteAlternative | null;
  isLoadingRoutes: boolean;
  cacheStatusMessage: string | null;
  executeFindRoutes: (prefsOverride?: TravelPreferencesState) => Promise<void>;
  planRouteToDestination: (dest: Destination) => void;
  planRouteToNearbyPlace: (place: NearbyPlace) => void;
  planRouteToEmergencyFacility: (facility: EmergencyFacility) => void;
  reuseRecentSearch: (entry: RecentSearchEntry) => void;
  selectGeocodedPlace: (target: LocationSearchTarget, place: GeocodedPlace) => void;

  // Live Navigation
  isNavigating: boolean;
  currentStepIndex: number;
  setCurrentStepIndex: (idx: number) => void;
  startNavigation: () => void;
  endNavigation: () => void;

  // Persisted data
  profile: UserProfile;
  updateProfile: (p: UserProfile) => void;
  settings: AppSettingsState;
  updateSettings: (s: AppSettingsState) => void;
  travelPrefs: TravelPreferencesState;
  updateTravelPrefs: (updater: (prev: TravelPreferencesState) => TravelPreferencesState) => void;
  savedDestIds: string[];
  toggleSavedDestination: (id: string) => void;
  clearSavedDestinations: () => void;
  recentSearches: RecentSearchEntry[];
  removeRecentSearch: (id: string) => void;
  clearRecentSearches: () => void;
  hazards: HazardReport[];
  addHazardReport: (report: Omit<HazardReport, 'reportId' | 'createdAtMillis' | 'localStatus' | 'syncStatusLabel'>) => void;
  submitQuickHazard: (category: HazardCategory, point: GeoPoint) => void;
  updateHazardDescription: (reportId: string, description: string) => void;
  deleteHazardReport: (reportId: string) => void;
  clearHazardReports: () => void;
  storageBytes: number;
  refreshStorageBytes: () => void;
}

const AppContext = createContext<AppContextValue | null>(null);

export function AppProvider({ children }: { children: ReactNode }) {
  const [activeTab, setActiveTabState] = useState<BottomNavTab>('HOME');
  const [homeStack, setHomeStack] = useState<HomeRoute[]>([{ screen: 'home_map' }]);
  const [exploreStack, setExploreStack] = useState<ExploreRoute[]>([{ screen: 'explore_home' }]);
  const [toastMessage, setToastMessage] = useState<string | null>(null);

  const [mapCenter, setMapCenter] = useState<GeoPoint>(DEFAULT_INDIA_CENTER);
  const [mapZoom, setMapZoom] = useState<number>(5);
  const [userGpsLocation, setUserGpsLocation] = useState<GeoPoint | null>(null);
  const [gpsStatus, setGpsStatus] = useState<GpsBannerStatus>({ kind: 'idle' });
  const [trafficStatus] = useState<TrafficStatus>('LIVE');
  const [showLiveTraffic] = useState<boolean>(true);

  const [startSelection, setStartSelection] = useState<LocationSelection>({
    label: '',
    coordinates: null,
    sourceKind: 'UNSET',
  });
  const [destinationSelection, setDestinationSelection] = useState<LocationSelection>({
    label: '',
    coordinates: null,
    sourceKind: 'UNSET',
  });

  const [wizard, setWizardState] = useState<RouteWizardState>({
    step: 1,
    selectedContext: 'daily_commute',
    selectedVehicle: 'car',
    roadPreferences: ['smooth_paved'],
    routePriorities: ['fastest'],
  });

  const [routingResult, setRoutingResult] = useState<RoutingResult | null>(null);
  const [selectedRouteIndex, setSelectedRouteIndex] = useState<number>(0);
  const [isLoadingRoutes, setIsLoadingRoutes] = useState<boolean>(false);
  const [cacheStatusMessage, setCacheStatusMessage] = useState<string | null>(null);

  const [isNavigating, setIsNavigating] = useState<boolean>(false);
  const [currentStepIndex, setCurrentStepIndex] = useState<number>(0);

  const [profile, setProfile] = useState<UserProfile>(() => storage.getProfile());
  const [settings, setSettings] = useState<AppSettingsState>(() => storage.getSettings());
  const [travelPrefs, setTravelPrefs] = useState<TravelPreferencesState>(() => storage.getTravelPrefs());
  const [savedDestIds, setSavedDestIds] = useState<string[]>(() => storage.getSavedIds());
  const [recentSearches, setRecentSearches] = useState<RecentSearchEntry[]>(() => storage.getRecentSearches());
  const [hazards, setHazards] = useState<HazardReport[]>(() => storage.getHazards());
  const [storageBytes, setStorageBytes] = useState<number>(() => storage.estimateStorageBytes());

  // Apply light/dark theme to <html>
  useEffect(() => {
    const root = document.documentElement;
    const apply = () => {
      const prefersDark = window.matchMedia('(prefers-color-scheme: dark)').matches;
      const isDark =
        settings.appearanceMode === 'dark' ||
        (settings.appearanceMode === 'system' && prefersDark);
      root.classList.toggle('dark', isDark);
    };
    apply();
    const mq = window.matchMedia('(prefers-color-scheme: dark)');
    mq.addEventListener('change', apply);
    return () => mq.removeEventListener('change', apply);
  }, [settings.appearanceMode]);

  const showToast = useCallback((msg: string) => {
    setToastMessage(msg);
  }, []);

  useEffect(() => {
    if (!toastMessage) return;
    const t = setTimeout(() => setToastMessage(null), 2800);
    return () => clearTimeout(t);
  }, [toastMessage]);

  const refreshStorageBytes = useCallback(() => {
    setStorageBytes(storage.estimateStorageBytes());
  }, []);

  const refreshGpsLocation = useCallback(
    (centerIfIdle = true, setStartIfUnset = false) => {
      if (!navigator.geolocation) {
        setGpsStatus({ kind: 'unavailable', message: 'Geolocation is not supported in this browser.' });
        return;
      }
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const pt: GeoPoint = {
            latitude: pos.coords.latitude,
            longitude: pos.coords.longitude,
          };
          setUserGpsLocation(pt);
          setGpsStatus({ kind: 'ok' });
          if (centerIfIdle) {
            setMapCenter(pt);
            setMapZoom(13);
          }
          if (setStartIfUnset) {
            setStartSelection((prev) =>
              prev.coordinates
                ? prev
                : {
                    label: 'Current GPS Location',
                    subtitle: `${pt.latitude.toFixed(4)}, ${pt.longitude.toFixed(4)}`,
                    coordinates: pt,
                    sourceKind: 'CURRENT_GPS',
                  }
            );
          }
        },
        (err) => {
          if (err.code === err.PERMISSION_DENIED) {
            setGpsStatus({ kind: 'permission_denied' });
          } else {
            setGpsStatus({ kind: 'unavailable', message: 'Could not acquire GPS fix. You can pick a city manually.' });
          }
        },
        { enableHighAccuracy: true, timeout: 8000 }
      );
    },
    []
  );

  const pushHome = useCallback((route: HomeRoute) => {
    setHomeStack((prev) => [...prev, route]);
  }, []);

  const popHome = useCallback(() => {
    setHomeStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  }, []);

  const resetHomeTo = useCallback((route: HomeRoute) => {
    setHomeStack(route.screen === 'home_map' ? [{ screen: 'home_map' }] : [{ screen: 'home_map' }, route]);
  }, []);

  const pushExplore = useCallback((route: ExploreRoute) => {
    setExploreStack((prev) => [...prev, route]);
  }, []);

  const popExplore = useCallback(() => {
    setExploreStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  }, []);

  const setActiveTab = useCallback(
    (tab: BottomNavTab) => {
      if (tab === 'HOME' && activeTab === 'HOME') {
        setHomeStack([{ screen: 'home_map' }]);
      } else if (tab === 'EXPLORE' && activeTab === 'EXPLORE') {
        setExploreStack([{ screen: 'explore_home' }]);
      }
      setActiveTabState(tab);
    },
    [activeTab]
  );

  const openDestinationDetails = useCallback((destinationId: string) => {
    setActiveTabState('EXPLORE');
    setExploreStack([{ screen: 'explore_home' }, { screen: 'destination_details', destinationId }]);
  }, []);

  const openProfile = useCallback(() => {
    setActiveTabState('HOME');
    setHomeStack([{ screen: 'home_map' }, { screen: 'profile' }]);
  }, []);

  const addRecentEntry = useCallback((entry: Omit<RecentSearchEntry, 'entryId' | 'timestampMillis'>) => {
    setRecentSearches((prev) => {
      const next: RecentSearchEntry[] = [
        {
          ...entry,
          entryId: `rs_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
          timestampMillis: Date.now(),
        },
        ...prev.filter(
          (e) => !(e.primaryLabel === entry.primaryLabel && e.kind === entry.kind)
        ),
      ].slice(0, 30);
      storage.setRecentSearches(next);
      return next;
    });
    refreshStorageBytes();
  }, [refreshStorageBytes]);

  const selectGeocodedPlace = useCallback(
    (target: LocationSearchTarget, place: GeocodedPlace) => {
      const sel: LocationSelection = {
        label: place.title,
        subtitle: place.subtitle,
        coordinates: place.coordinates,
        sourceKind: 'SEARCH_RESULT',
        linkedDestinationId: place.linkedDestinationId,
        isGeocodedName: true,
      };
      if (target === 'STARTING_LOCATION') {
        setStartSelection(sel);
        addRecentEntry({
          kind: 'START_LOCATION',
          primaryLabel: place.title,
          secondaryLabel: place.subtitle,
          latitude: place.coordinates.latitude,
          longitude: place.coordinates.longitude,
          destinationId: place.linkedDestinationId,
        });
      } else {
        setDestinationSelection(sel);
        addRecentEntry({
          kind: 'DESTINATION',
          primaryLabel: place.title,
          secondaryLabel: place.subtitle,
          latitude: place.coordinates.latitude,
          longitude: place.coordinates.longitude,
          destinationId: place.linkedDestinationId,
        });
      }
      setMapCenter(place.coordinates);
      setMapZoom(12);
    },
    [addRecentEntry]
  );

  const swapLocations = useCallback(() => {
    setStartSelection(destinationSelection);
    setDestinationSelection(startSelection);
  }, [startSelection, destinationSelection]);

  const setWizard = useCallback((updater: (prev: RouteWizardState) => RouteWizardState) => {
    setWizardState(updater);
  }, []);

  const resetWizardToStep1 = useCallback(() => {
    setWizardState((prev) => ({ ...prev, step: 1 }));
  }, []);

  const executeFindRoutes = useCallback(
    async (prefsOverride?: TravelPreferencesState) => {
      const startPt = startSelection.coordinates ?? userGpsLocation ?? DEFAULT_CENTER_DELHI;
      const destPt = destinationSelection.coordinates;
      if (!destPt) {
        setRoutingResult({
          status: 'unavailable',
          title: 'Destination required',
          reason: 'Please select a destination before searching for routes.',
        });
        return;
      }

      const prefs = prefsOverride ?? wizardToTravelPreferences(wizard);
      setIsLoadingRoutes(true);
      setCacheStatusMessage(null);
      setSelectedRouteIndex(0);

      const res = await findRoutes(startPt, destPt, prefs, hazards);
      setRoutingResult(res);
      if (res.status === 'success' && res.providerName.includes('Offline')) {
        setCacheStatusMessage('Live routing server unavailable — showing estimated offline corridor.');
      } else if (res.status === 'success') {
        setCacheStatusMessage(`Fetched live routes via ${res.providerName}.`);
      }

      addRecentEntry({
        kind: 'ROUTE_PAIR',
        primaryLabel: destinationSelection.label || 'Destination',
        secondaryLabel: `From ${startSelection.label || 'Current Location'}`,
        latitude: destPt.latitude,
        longitude: destPt.longitude,
        startLabel: startSelection.label || 'Current Location',
        startLat: startPt.latitude,
        startLon: startPt.longitude,
        destinationId: destinationSelection.linkedDestinationId,
      });

      setIsLoadingRoutes(false);
    },
    [startSelection, destinationSelection, userGpsLocation, wizard, hazards, addRecentEntry]
  );

  const planRouteToDestination = useCallback(
    (dest: Destination) => {
      setDestinationSelection({
        label: dest.destinationName,
        subtitle: getDestinationCityState(dest),
        coordinates: { latitude: dest.latitude, longitude: dest.longitude },
        sourceKind: 'LOCAL_DEMO',
        linkedDestinationId: dest.destinationId,
      });
      if (!startSelection.coordinates && userGpsLocation) {
        setStartSelection({
          label: 'Current GPS Location',
          subtitle: `${userGpsLocation.latitude.toFixed(4)}, ${userGpsLocation.longitude.toFixed(4)}`,
          coordinates: userGpsLocation,
          sourceKind: 'CURRENT_GPS',
        });
      }
      resetWizardToStep1();
      setActiveTabState('HOME');
      setHomeStack([{ screen: 'home_map' }, { screen: 'location_search' }]);
    },
    [startSelection.coordinates, userGpsLocation, resetWizardToStep1]
  );

  const planRouteToNearbyPlace = useCallback(
    (place: NearbyPlace) => {
      setDestinationSelection({
        label: place.name,
        subtitle: `${place.address}, ${place.city}`,
        coordinates: { latitude: place.latitude, longitude: place.longitude },
        sourceKind: 'LOCAL_DEMO',
        linkedDestinationId: place.linkedDestinationId,
      });
      resetWizardToStep1();
      setActiveTabState('HOME');
      setHomeStack([{ screen: 'home_map' }, { screen: 'location_search' }]);
    },
    [resetWizardToStep1]
  );

  const planRouteToEmergencyFacility = useCallback(
    (facility: EmergencyFacility) => {
      setDestinationSelection({
        label: facility.name,
        subtitle: `${facility.address}, ${facility.city}`,
        coordinates: { latitude: facility.latitude, longitude: facility.longitude },
        sourceKind: 'LOCAL_DEMO',
      });
      resetWizardToStep1();
      setActiveTabState('HOME');
      setHomeStack([{ screen: 'home_map' }, { screen: 'location_search' }]);
    },
    [resetWizardToStep1]
  );

  const reuseRecentSearch = useCallback((entry: RecentSearchEntry) => {
    if (entry.kind === 'START_LOCATION' && entry.latitude != null && entry.longitude != null) {
      setStartSelection({
        label: entry.primaryLabel,
        subtitle: entry.secondaryLabel,
        coordinates: { latitude: entry.latitude, longitude: entry.longitude },
        sourceKind: 'SEARCH_RESULT',
      });
    } else {
      if (entry.latitude != null && entry.longitude != null) {
        setDestinationSelection({
          label: entry.primaryLabel,
          subtitle: entry.secondaryLabel,
          coordinates: { latitude: entry.latitude, longitude: entry.longitude },
          sourceKind: 'SEARCH_RESULT',
          linkedDestinationId: entry.destinationId,
        });
      }
      if (entry.startLat != null && entry.startLon != null && entry.startLabel) {
        setStartSelection({
          label: entry.startLabel,
          coordinates: { latitude: entry.startLat, longitude: entry.startLon },
          sourceKind: 'SEARCH_RESULT',
        });
      }
    }
    resetWizardToStep1();
    setActiveTabState('HOME');
    setHomeStack([{ screen: 'home_map' }, { screen: 'location_search' }]);
  }, [resetWizardToStep1]);

  const startNavigation = useCallback(() => {
    setIsNavigating(true);
    setCurrentStepIndex(0);
    pushHome({ screen: 'live_navigation' });
  }, [pushHome]);

  const endNavigation = useCallback(() => {
    setIsNavigating(false);
    setCurrentStepIndex(0);
    setHomeStack([{ screen: 'home_map' }]);
  }, []);

  const updateProfile = useCallback((p: UserProfile) => {
    setProfile(p);
    storage.setProfile(p);
    refreshStorageBytes();
  }, [refreshStorageBytes]);

  const updateSettings = useCallback((s: AppSettingsState) => {
    setSettings(s);
    storage.setSettings(s);
  }, []);

  const updateTravelPrefs = useCallback(
    (updater: (prev: TravelPreferencesState) => TravelPreferencesState) => {
      setTravelPrefs((prev) => {
        const next = updater(prev);
        storage.setTravelPrefs(next);
        return next;
      });
    },
    []
  );

  const toggleSavedDestination = useCallback(
    (id: string) => {
      setSavedDestIds((prev) => {
        const exists = prev.includes(id);
        const next = exists ? prev.filter((x) => x !== id) : [id, ...prev];
        storage.setSavedIds(next);
        showToast(exists ? 'Removed from saved places' : 'Saved to your places');
        return next;
      });
      refreshStorageBytes();
    },
    [refreshStorageBytes, showToast]
  );

  const clearSavedDestinations = useCallback(() => {
    setSavedDestIds([]);
    storage.setSavedIds([]);
    refreshStorageBytes();
    showToast('Saved places cleared');
  }, [refreshStorageBytes, showToast]);

  const removeRecentSearch = useCallback(
    (id: string) => {
      setRecentSearches((prev) => {
        const next = prev.filter((e) => e.entryId !== id);
        storage.setRecentSearches(next);
        return next;
      });
      refreshStorageBytes();
    },
    [refreshStorageBytes]
  );

  const clearRecentSearches = useCallback(() => {
    setRecentSearches([]);
    storage.setRecentSearches([]);
    refreshStorageBytes();
    showToast('Recent searches cleared');
  }, [refreshStorageBytes, showToast]);

  const addHazardReport = useCallback(
    (input: Omit<HazardReport, 'reportId' | 'createdAtMillis' | 'localStatus' | 'syncStatusLabel'>) => {
      const report: HazardReport = {
        ...input,
        reportId: `hz_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
        createdAtMillis: Date.now(),
        localStatus: 'SAVED_LOCALLY',
        syncStatusLabel: 'Saved locally on device',
      };
      setHazards((prev) => {
        const next = [report, ...prev];
        storage.setHazards(next);
        return next;
      });
      refreshStorageBytes();
      showToast('Road hazard report saved locally');
    },
    [refreshStorageBytes, showToast]
  );

  const submitQuickHazard = useCallback(
    (category: HazardCategory, point: GeoPoint) => {
      addHazardReport({
        hazardType: category,
        description: 'Quick report submitted during navigation.',
        latitude: point.latitude,
        longitude: point.longitude,
        locationName: `${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)}`,
        photoDataUrl: null,
      });
    },
    [addHazardReport]
  );

  const updateHazardDescription = useCallback((reportId: string, description: string) => {
    setHazards((prev) => {
      const next = prev.map((h) => (h.reportId === reportId ? { ...h, description } : h));
      storage.setHazards(next);
      return next;
    });
    showToast('Report updated');
  }, [showToast]);

  const deleteHazardReport = useCallback((reportId: string) => {
    setHazards((prev) => {
      const next = prev.filter((h) => h.reportId !== reportId);
      storage.setHazards(next);
      return next;
    });
    refreshStorageBytes();
    showToast('Report deleted');
  }, [refreshStorageBytes, showToast]);

  const clearHazardReports = useCallback(() => {
    setHazards([]);
    storage.setHazards([]);
    refreshStorageBytes();
    showToast('All hazard reports cleared');
  }, [refreshStorageBytes, showToast]);

  const selectedRoute = useMemo(() => {
    if (routingResult?.status !== 'success') return null;
    return routingResult.routes[selectedRouteIndex] ?? routingResult.routes[0] ?? null;
  }, [routingResult, selectedRouteIndex]);

  const value: AppContextValue = {
    activeTab,
    setActiveTab,
    homeStack,
    currentHome: homeStack[homeStack.length - 1],
    pushHome,
    popHome,
    resetHomeTo,
    exploreStack,
    currentExplore: exploreStack[exploreStack.length - 1],
    pushExplore,
    popExplore,
    openDestinationDetails,
    openProfile,
    showToast,
    toastMessage,
    mapCenter,
    mapZoom,
    setMapViewport: useCallback((c, z) => {
      setMapCenter(c);
      setMapZoom(z);
    }, []),
    userGpsLocation,
    gpsStatus,
    refreshGpsLocation,
    trafficStatus,
    showLiveTraffic,
    startSelection,
    destinationSelection,
    setStartSelection,
    setDestinationSelection,
    swapLocations,
    wizard,
    setWizard,
    resetWizardToStep1,
    routingResult,
    selectedRouteIndex,
    setSelectedRouteIndex,
    selectedRoute,
    isLoadingRoutes,
    cacheStatusMessage,
    executeFindRoutes,
    planRouteToDestination,
    planRouteToNearbyPlace,
    planRouteToEmergencyFacility,
    reuseRecentSearch,
    selectGeocodedPlace,
    isNavigating,
    currentStepIndex,
    setCurrentStepIndex,
    startNavigation,
    endNavigation,
    profile,
    updateProfile,
    settings,
    updateSettings,
    travelPrefs,
    updateTravelPrefs,
    savedDestIds,
    toggleSavedDestination,
    clearSavedDestinations,
    recentSearches,
    removeRecentSearch,
    clearRecentSearches,
    hazards,
    addHazardReport,
    submitQuickHazard,
    updateHazardDescription,
    deleteHazardReport,
    clearHazardReports,
    storageBytes,
    refreshStorageBytes,
  };

  return <AppContext.Provider value={value}>{children}</AppContext.Provider>;
}

export function useApp(): AppContextValue {
  const ctx = useContext(AppContext);
  if (!ctx) throw new Error('useApp must be used within AppProvider');
  return ctx;
}
