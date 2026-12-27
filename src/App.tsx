import React, { useCallback, useEffect, useState } from 'react';
import type {
  AppSettingsState,
  BottomNavTab,
  Destination,
  EmergencyFacility,
  GeocodedPlace,
  GeoPoint,
  HazardCategoryId,
  HazardReport,
  LocationSearchTarget,
  LocationSelection,
  RecentSearchEntry,
  RouteWizardState,
  RoutingResult,
  ScreenRoute,
  TrafficStatus,
  TravelPreferencesState,
  UserProfile,
} from './types';
import { DEFAULT_WIZARD_STATE, wizardToTravelPreferences } from './data/preferences';
import { storage } from './data/storage';
import { findRoutes } from './services/providers';
import { getHazardCategory } from './data/catalog';
import { HomeMapScreen } from './screens/HomeMapScreen';
import { LocationSearchScreen } from './screens/LocationSearchScreen';
import {
  LiveNavigationScreen,
  RouteAlternativesScreen,
  RouteDetailsScreen,
  RoutePreviewScreen,
} from './screens/RouteScreens';
import {
  CategoryResultsScreen,
  DestinationDetailsScreen,
  ExploreHomeScreen,
  NearbyPlacesScreen,
} from './screens/ExploreScreens';
import { ReportHazardScreen } from './screens/ReportHazardScreen';
import {
  EmergencyAssistanceScreen,
  NearbyEmergencyFacilitiesScreen,
} from './screens/EmergencyScreens';
import {
  HelpAboutScreen,
  OfflineDataScreen,
  ProfileScreen,
  RecentSearchesScreen,
  SavedPlacesScreen,
  SettingsScreen,
  TravelPrefsScreen,
} from './screens/ProfileScreens';
import { TeamAtsFooter } from './components/BrandAndIcons';
import { IsoNavExplore, IsoNavHome, IsoNavReport } from './components/IsometricIllustrations';

const DEFAULT_INDIA_CENTER: GeoPoint = { latitude: 22.5937, longitude: 78.9629 };

const EMPTY_SELECTION: LocationSelection = {
  label: '',
  subtitle: null,
  coordinates: null,
  sourceKind: 'UNSET',
};

export function App() {
  const [showSplash, setShowSplash] = useState(true);
  const [activeTab, setActiveTab] = useState<BottomNavTab>('HOME');
  const [homeStack, setHomeStack] = useState<ScreenRoute[]>([{ name: 'HOME_MAP' }]);
  const [exploreStack, setExploreStack] = useState<ScreenRoute[]>([{ name: 'EXPLORE_HOME' }]);

  // Persisted state
  const [savedIds, setSavedIds] = useState<string[]>(() => storage.getSavedIds());
  const [recentSearches, setRecentSearches] = useState<RecentSearchEntry[]>(() =>
    storage.getRecentSearches()
  );
  const [hazards, setHazards] = useState<HazardReport[]>(() => storage.getHazardReports());
  const [travelPrefs, setTravelPrefs] = useState<TravelPreferencesState>(() =>
    storage.getTravelPrefs()
  );
  const [userProfile, setUserProfile] = useState<UserProfile>(() => storage.getUserProfile());
  const [settings, setSettings] = useState<AppSettingsState>(() => storage.getSettings());

  // Live map & planner state
  const [mapCenter, setMapCenter] = useState<GeoPoint>(DEFAULT_INDIA_CENTER);
  const [mapZoom, setMapZoom] = useState<number>(5.2);
  const [userGpsLocation, setUserGpsLocation] = useState<GeoPoint | null>(null);
  const [gpsStatus, setGpsStatus] = useState<'idle' | 'fetching' | 'ready' | 'denied' | 'unavailable'>('idle');
  const [isOnline, setIsOnline] = useState<boolean>(
    typeof navigator !== 'undefined' ? navigator.onLine : true
  );
  const [trafficStatus, setTrafficStatus] = useState<TrafficStatus>('LIVE');
  const [startSelection, setStartSelection] = useState<LocationSelection>(EMPTY_SELECTION);
  const [destinationSelection, setDestinationSelection] =
    useState<LocationSelection>(EMPTY_SELECTION);
  const [wizardState, setWizardState] = useState<RouteWizardState>(DEFAULT_WIZARD_STATE);
  const [isLoadingRoutes, setIsLoadingRoutes] = useState(false);
  const [routingResult, setRoutingResult] = useState<RoutingResult | null>(null);
  const [selectedRouteIndex, setSelectedRouteIndex] = useState(0);
  const [toast, setToast] = useState<string | null>(null);

  const showFeedback = useCallback((msg: string) => {
    setToast(msg);
  }, []);

  useEffect(() => {
    if (!toast) return;
    const t = window.setTimeout(() => setToast(null), 2800);
    return () => window.clearTimeout(t);
  }, [toast]);

  // Splash auto-dismiss (brief & skippable)
  useEffect(() => {
    const t = window.setTimeout(() => setShowSplash(false), 1100);
    return () => window.clearTimeout(t);
  }, []);

  // Theme class sync on <html>
  useEffect(() => {
    const root = document.documentElement;
    const apply = () => {
      const wantsDark =
        settings.appearanceMode === 'dark' ||
        (settings.appearanceMode === 'system' &&
          window.matchMedia('(prefers-color-scheme: dark)').matches);
      root.classList.toggle('dark', wantsDark);
    };
    apply();
    if (settings.appearanceMode === 'system') {
      const mq = window.matchMedia('(prefers-color-scheme: dark)');
      mq.addEventListener('change', apply);
      return () => mq.removeEventListener('change', apply);
    }
  }, [settings.appearanceMode]);

  // Network status listener
  useEffect(() => {
    const onOnline = () => {
      setIsOnline(true);
      setTrafficStatus('LIVE');
    };
    const onOffline = () => {
      setIsOnline(false);
      setTrafficStatus('UNAVAILABLE');
    };
    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
    };
  }, []);

  // Persist updates
  useEffect(() => storage.setSavedIds(savedIds), [savedIds]);
  useEffect(() => storage.setRecentSearches(recentSearches), [recentSearches]);
  useEffect(() => storage.setHazardReports(hazards), [hazards]);
  useEffect(() => storage.setTravelPrefs(travelPrefs), [travelPrefs]);
  useEffect(() => storage.setUserProfile(userProfile), [userProfile]);
  useEffect(() => storage.setSettings(settings), [settings]);

  const requestGps = useCallback((setAsStart = false) => {
    if (!navigator.geolocation) {
      setGpsStatus('unavailable');
      showFeedback('Geolocation is not supported in this browser.');
      return;
    }
    setGpsStatus('fetching');
    navigator.geolocation.getCurrentPosition(
      (pos) => {
        const pt: GeoPoint = {
          latitude: pos.coords.latitude,
          longitude: pos.coords.longitude,
        };
        setUserGpsLocation(pt);
        setMapCenter(pt);
        setMapZoom(13);
        setGpsStatus('ready');
        if (setAsStart) {
          setStartSelection({
            label: 'Your GPS Location',
            subtitle: `${pt.latitude.toFixed(4)}, ${pt.longitude.toFixed(4)}`,
            coordinates: pt,
            sourceKind: 'CURRENT_GPS',
          });
        }
      },
      () => {
        setGpsStatus('denied');
        showFeedback('Location access denied. You can still search or pick a point on the map.');
      },
      { enableHighAccuracy: false, timeout: 7000 }
    );
  }, [showFeedback]);

  // Navigation stack helpers
  const currentHome = homeStack[homeStack.length - 1];
  const currentExplore = exploreStack[exploreStack.length - 1];

  const pushHome = (route: ScreenRoute) => {
    setActiveTab('HOME');
    setHomeStack((prev) => [...prev, route]);
  };
  const popHome = () => {
    setHomeStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  };
  const pushExplore = (route: ScreenRoute) => {
    setActiveTab('EXPLORE');
    setExploreStack((prev) => [...prev, route]);
  };
  const popExplore = () => {
    setExploreStack((prev) => (prev.length > 1 ? prev.slice(0, -1) : prev));
  };

  // Route calculation
  const runFindRoutes = async (
    overrideStart?: LocationSelection,
    overrideDest?: LocationSelection
  ) => {
    const start = overrideStart ?? startSelection;
    const dest = overrideDest ?? destinationSelection;
    if (!start.coordinates || !dest.coordinates) {
      showFeedback('Please select both starting location and destination.');
      return;
    }
    const mergedPrefs = wizardToTravelPreferences(wizardState);
    setTravelPrefs((prev) => ({
      ...prev,
      selectedPurpose: mergedPrefs.selectedPurpose ?? prev.selectedPurpose,
      selectedVehicle: mergedPrefs.selectedVehicle ?? prev.selectedVehicle,
      routePreferences:
        mergedPrefs.routePreferences.length > 0
          ? mergedPrefs.routePreferences
          : prev.routePreferences,
    }));
    setIsLoadingRoutes(true);
    setSelectedRouteIndex(0);
    setHomeStack((prev) => [
      ...prev.filter((r) => r.name !== 'ROUTE_ALTERNATIVES'),
      { name: 'ROUTE_ALTERNATIVES' },
    ]);
    setActiveTab('HOME');
    const res = await findRoutes(start.coordinates, dest.coordinates, mergedPrefs, hazards);
    setRoutingResult(res);
    setIsLoadingRoutes(false);
  };

  const toggleSaved = (id: string) => {
    setSavedIds((prev) => {
      const exists = prev.includes(id);
      showFeedback(exists ? 'Removed from saved places.' : 'Saved to your places.');
      return exists ? prev.filter((x) => x !== id) : [id, ...prev];
    });
  };

  const recordRecentSearch = (place: GeocodedPlace, target: LocationSearchTarget) => {
    const entry: RecentSearchEntry = {
      entryId: `rs_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      kind: target === 'STARTING_LOCATION' ? 'START_LOCATION' : 'DESTINATION',
      primaryLabel: place.title,
      secondaryLabel: place.subtitle,
      latitude: place.coordinates.latitude,
      longitude: place.coordinates.longitude,
      destinationId: place.linkedDestinationId ?? null,
      timestampMillis: Date.now(),
    };
    setRecentSearches((prev) =>
      [entry, ...prev.filter((p) => p.primaryLabel !== entry.primaryLabel)].slice(0, 25)
    );
  };

  const planRouteToDestination = (dest: Destination) => {
    const nextDest: LocationSelection = {
      label: dest.destinationName,
      subtitle: `${dest.city}, ${dest.state}`,
      coordinates: { latitude: dest.latitude, longitude: dest.longitude },
      sourceKind: 'LOCAL_DEMO',
      linkedDestinationId: dest.destinationId,
    };
    setDestinationSelection(nextDest);
    setWizardState((w) => ({ ...w, step: 1 }));
    pushHome({ name: 'LOCATION_SEARCH' });
  };

  const planRouteToPoint = (label: string, point: GeoPoint, subtitle: string) => {
    setDestinationSelection({
      label,
      subtitle,
      coordinates: point,
      sourceKind: 'SEARCH_RESULT',
    });
    setWizardState((w) => ({ ...w, step: 1 }));
    pushHome({ name: 'LOCATION_SEARCH' });
  };

  const planDirectionsToEmergency = (facility: EmergencyFacility) => {
    const start: LocationSelection = startSelection.coordinates
      ? startSelection
      : userGpsLocation
      ? {
          label: 'Your GPS Location',
          coordinates: userGpsLocation,
          sourceKind: 'CURRENT_GPS',
        }
      : {
          label: `${facility.city} Center`,
          coordinates: {
            latitude: facility.latitude + 0.015,
            longitude: facility.longitude + 0.015,
          },
          sourceKind: 'LOCAL_DEMO',
        };
    const dest: LocationSelection = {
      label: facility.name,
      subtitle: `${facility.address}, ${facility.city}`,
      coordinates: { latitude: facility.latitude, longitude: facility.longitude },
      sourceKind: 'LOCAL_DEMO',
    };
    setStartSelection(start);
    setDestinationSelection(dest);
    runFindRoutes(start, dest);
  };

  const addHazardReport = (
    payload: Omit<HazardReport, 'reportId' | 'createdAtMillis' | 'localStatus' | 'syncStatusLabel'>
  ) => {
    const report: HazardReport = {
      ...payload,
      reportId: `hz_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      createdAtMillis: Date.now(),
      localStatus: 'SAVED_LOCALLY',
      syncStatusLabel: 'Saved locally on device',
    };
    setHazards((prev) => [report, ...prev]);
  };

  const showBottomBar =
    (activeTab === 'HOME' && currentHome.name === 'HOME_MAP') ||
    (activeTab === 'EXPLORE' && currentExplore.name === 'EXPLORE_HOME') ||
    activeTab === 'REPORT';

  // Splash Screen
  if (showSplash) {
    return (
      <div
        onClick={() => setShowSplash(false)}
        className="fixed inset-0 bg-white flex flex-col items-center justify-center p-6 cursor-pointer select-none z-[1000]"
      >
        <div className="flex flex-col items-center text-center animate-[fadeIn_450ms_ease-out]">
          <img
            src="/assets/ic_contextroute_logo.png"
            alt="ContextRoute AI Logo"
            className="w-32 h-32 object-contain mb-5"
          />
          <h1 className="font-display font-bold text-[28px] tracking-tight">
            <span className="text-[#092C64]">ContextRoute </span>
            <span className="text-[#005BDB]">AI</span>
          </h1>
          <p className="text-[13px] text-[#465873] mt-1.5">
            Context-Aware Intelligent Navigation
          </p>
        </div>

        <div className="absolute bottom-16 w-28 h-1 rounded-full bg-[#EAF3FF] overflow-hidden">
          <div className="h-full bg-[#005BDB] w-2/3 rounded-full animate-pulse" />
        </div>
        <p className="absolute bottom-6 text-[11px] font-medium text-[#465873]">
          Made by Team ATS
        </p>
      </div>
    );
  }

  return (
    <div className="relative w-full h-screen flex flex-col bg-[#F5F8FC] dark:bg-[#0D1520] overflow-hidden">
      {/* Main Active Screen */}
      <main className="relative flex-1 min-h-0 overflow-hidden">
        {activeTab === 'HOME' && (
          <>
            {currentHome.name === 'HOME_MAP' && (
              <HomeMapScreen
                mapCenter={mapCenter}
                mapZoom={mapZoom}
                userGpsLocation={userGpsLocation}
                gpsStatus={gpsStatus}
                isOnline={isOnline}
                startSelection={startSelection}
                destinationSelection={destinationSelection}
                hazards={hazards}
                settings={settings}
                userProfile={userProfile}
                trafficStatus={trafficStatus}
                onViewportChanged={(c, z) => {
                  setMapCenter(c);
                  setMapZoom(z);
                }}
                onZoomIn={() => setMapZoom((z) => Math.min(18, z + 1))}
                onZoomOut={() => setMapZoom((z) => Math.max(4, z - 1))}
                onRecenter={() => {
                  if (userGpsLocation) {
                    setMapCenter(userGpsLocation);
                    setMapZoom(14);
                  } else {
                    requestGps(true);
                  }
                }}
                onOpenSearch={() => {
                  setWizardState((w) => ({ ...w, step: 1 }));
                  pushHome({ name: 'LOCATION_SEARCH' });
                }}
                onOpenProfile={() => pushHome({ name: 'PROFILE' })}
                onOpenEmergency={() => pushHome({ name: 'EMERGENCY_ASSISTANCE' })}
                onRequestGps={() => requestGps(true)}
              />
            )}

            {currentHome.name === 'LOCATION_SEARCH' && (
              <LocationSearchScreen
                startSelection={startSelection}
                destinationSelection={destinationSelection}
                userGpsLocation={userGpsLocation}
                recentSearches={recentSearches}
                wizardState={wizardState}
                showOsmTiles={settings.showOsmTiles}
                destinationOnly={currentHome.destinationOnly}
                onBack={popHome}
                onUpdateStart={setStartSelection}
                onUpdateDestination={setDestinationSelection}
                onSwapLocations={() => {
                  const s = startSelection;
                  setStartSelection(destinationSelection);
                  setDestinationSelection(s);
                }}
                onUseCurrentGps={() => requestGps(true)}
                onUpdateWizard={(patch) => setWizardState((prev) => ({ ...prev, ...patch }))}
                onFindRoutes={() => runFindRoutes()}
                onRecordRecentSearch={recordRecentSearch}
              />
            )}

            {currentHome.name === 'ROUTE_ALTERNATIVES' && (
              <RouteAlternativesScreen
                startSelection={startSelection}
                destinationSelection={destinationSelection}
                routingResult={routingResult}
                selectedRouteIndex={selectedRouteIndex}
                isLoading={isLoadingRoutes}
                isOnline={isOnline}
                hazards={hazards}
                showOsmTiles={settings.showOsmTiles}
                onBack={popHome}
                onSelectRoute={setSelectedRouteIndex}
                onOpenDetails={(idx) => {
                  setSelectedRouteIndex(idx);
                  pushHome({ name: 'ROUTE_DETAILS' });
                }}
                onOpenPreview={(idx) => {
                  setSelectedRouteIndex(idx);
                  pushHome({ name: 'ROUTE_PREVIEW' });
                }}
                onRetry={() => runFindRoutes()}
                onEditLocations={() => setHomeStack([{ name: 'HOME_MAP' }, { name: 'LOCATION_SEARCH' }])}
              />
            )}

            {currentHome.name === 'ROUTE_DETAILS' && (
              <RouteDetailsScreen
                routingResult={routingResult}
                selectedRouteIndex={selectedRouteIndex}
                onBack={popHome}
                onContinueToPreview={() => pushHome({ name: 'ROUTE_PREVIEW' })}
              />
            )}

            {currentHome.name === 'ROUTE_PREVIEW' && (
              <RoutePreviewScreen
                startSelection={startSelection}
                destinationSelection={destinationSelection}
                routingResult={routingResult}
                selectedRouteIndex={selectedRouteIndex}
                travelPrefs={travelPrefs}
                hazards={hazards}
                showOsmTiles={settings.showOsmTiles}
                onBack={popHome}
                onEditLocations={() => setHomeStack([{ name: 'HOME_MAP' }, { name: 'LOCATION_SEARCH' }])}
                onChangeRoute={() =>
                  setHomeStack([{ name: 'HOME_MAP' }, { name: 'LOCATION_SEARCH' }, { name: 'ROUTE_ALTERNATIVES' }])
                }
                onStartNavigation={() => pushHome({ name: 'LIVE_NAVIGATION' })}
              />
            )}

            {currentHome.name === 'LIVE_NAVIGATION' && (
              <LiveNavigationScreen
                startSelection={startSelection}
                destinationSelection={destinationSelection}
                routingResult={routingResult}
                selectedRouteIndex={selectedRouteIndex}
                hazards={hazards}
                showOsmTiles={settings.showOsmTiles}
                onOpenDetails={() => pushHome({ name: 'ROUTE_DETAILS' })}
                onOpenEmergency={() => pushHome({ name: 'EMERGENCY_ASSISTANCE' })}
                onOpenSettings={() => pushHome({ name: 'SETTINGS' })}
                onSubmitQuickReport={(cat: HazardCategoryId, pt: GeoPoint) => {
                  addHazardReport({
                    hazardType: cat,
                    description: getHazardCategory(cat).shortDescription,
                    latitude: pt.latitude,
                    longitude: pt.longitude,
                    locationName: 'Along active route',
                  });
                  showFeedback(`${getHazardCategory(cat).label} reported on route.`);
                }}
                onEndNavigation={() => setHomeStack([{ name: 'HOME_MAP' }])}
              />
            )}

            {currentHome.name === 'EMERGENCY_ASSISTANCE' && (
              <EmergencyAssistanceScreen
                userProfile={userProfile}
                userGpsLocation={userGpsLocation}
                onBack={popHome}
                onSaveContact={(name, phone) =>
                  setUserProfile((p) => ({
                    ...p,
                    emergencyContactName: name,
                    emergencyContactPhone: phone,
                  }))
                }
                onOpenNearbyEmergency={() => pushHome({ name: 'NEARBY_EMERGENCY_FACILITIES' })}
                onPlanDirections={planDirectionsToEmergency}
                onFeedback={showFeedback}
              />
            )}

            {currentHome.name === 'NEARBY_EMERGENCY_FACILITIES' && (
              <NearbyEmergencyFacilitiesScreen
                userGpsLocation={userGpsLocation}
                onBack={popHome}
                onPlanDirections={planDirectionsToEmergency}
              />
            )}

            {currentHome.name === 'PROFILE' && (
              <ProfileScreen
                profile={userProfile}
                savedCount={savedIds.length}
                recentCount={recentSearches.length}
                onBack={popHome}
                onSaveProfile={(patch) => setUserProfile((p) => ({ ...p, ...patch }))}
                onNavigate={(target) => pushHome({ name: target })}
                onFeedback={showFeedback}
              />
            )}

            {currentHome.name === 'SAVED_PLACES' && (
              <SavedPlacesScreen
                savedIds={savedIds}
                onBack={popHome}
                onViewDetails={(id) => pushExplore({ name: 'DESTINATION_DETAILS', destinationId: id })}
                onPlanRoute={planRouteToDestination}
                onRemoveSaved={toggleSaved}
                onBrowseExplore={() => {
                  setExploreStack([{ name: 'EXPLORE_HOME' }]);
                  setActiveTab('EXPLORE');
                }}
              />
            )}

            {currentHome.name === 'RECENT_SEARCHES' && (
              <RecentSearchesScreen
                entries={recentSearches}
                onBack={popHome}
                onReuse={(entry) => {
                  if (entry.latitude != null && entry.longitude != null) {
                    setDestinationSelection({
                      label: entry.primaryLabel,
                      subtitle: entry.secondaryLabel,
                      coordinates: { latitude: entry.latitude, longitude: entry.longitude },
                      sourceKind: 'SEARCH_RESULT',
                      linkedDestinationId: entry.destinationId ?? null,
                    });
                  }
                  pushHome({ name: 'LOCATION_SEARCH' });
                }}
                onDelete={(id) =>
                  setRecentSearches((prev) => prev.filter((e) => e.entryId !== id))
                }
                onClearAll={() => {
                  setRecentSearches([]);
                  showFeedback('Recent searches cleared.');
                }}
              />
            )}

            {currentHome.name === 'TRAVEL_CONTEXT' && (
              <TravelPrefsScreen
                mode="context"
                prefs={travelPrefs}
                onBack={popHome}
                onUpdate={(patch) => setTravelPrefs((p) => ({ ...p, ...patch }))}
              />
            )}

            {currentHome.name === 'VEHICLE_PREFERENCES' && (
              <TravelPrefsScreen
                mode="vehicle"
                prefs={travelPrefs}
                onBack={popHome}
                onUpdate={(patch) => setTravelPrefs((p) => ({ ...p, ...patch }))}
              />
            )}

            {currentHome.name === 'TRAVEL_PREFERENCES' && (
              <TravelPrefsScreen
                mode="route"
                prefs={travelPrefs}
                onBack={popHome}
                onUpdate={(patch) => setTravelPrefs((p) => ({ ...p, ...patch }))}
              />
            )}

            {currentHome.name === 'SETTINGS' && (
              <SettingsScreen
                settings={settings}
                onBack={popHome}
                onUpdateSettings={(patch) => setSettings((s) => ({ ...s, ...patch }))}
                onOpenOfflineData={() => pushHome({ name: 'OFFLINE_DATA' })}
                onOpenHelpAbout={() => pushHome({ name: 'HELP_ABOUT' })}
              />
            )}

            {currentHome.name === 'OFFLINE_DATA' && (
              <OfflineDataScreen
                onBack={popHome}
                onClearSaved={() => setSavedIds([])}
                onClearRecent={() => setRecentSearches([])}
                onClearHazards={() => setHazards([])}
                onClearCache={() => storage.clearRouteCache()}
                onFeedback={showFeedback}
              />
            )}

            {currentHome.name === 'HELP_ABOUT' && <HelpAboutScreen onBack={popHome} />}
          </>
        )}

        {activeTab === 'EXPLORE' && (
          <>
            {currentExplore.name === 'EXPLORE_HOME' && (
              <ExploreHomeScreen
                savedIds={savedIds}
                displayName={userProfile.displayName}
                avatarColorIndex={userProfile.avatarColorIndex}
                photoDataUrl={userProfile.photoDataUrl}
                onToggleSave={toggleSaved}
                onOpenCategory={(categoryId) =>
                  pushExplore({ name: 'CATEGORY_RESULTS', categoryId })
                }
                onOpenDestination={(destinationId) =>
                  pushExplore({ name: 'DESTINATION_DETAILS', destinationId })
                }
                onOpenNearby={() => pushExplore({ name: 'NEARBY_PLACES' })}
                onOpenProfile={() => pushHome({ name: 'PROFILE' })}
              />
            )}

            {currentExplore.name === 'CATEGORY_RESULTS' && (
              <CategoryResultsScreen
                categoryId={currentExplore.categoryId}
                savedIds={savedIds}
                userGpsLocation={userGpsLocation}
                onBack={popExplore}
                onToggleSave={toggleSaved}
                onOpenDestination={(destinationId) =>
                  pushExplore({ name: 'DESTINATION_DETAILS', destinationId })
                }
              />
            )}

            {currentExplore.name === 'DESTINATION_DETAILS' && (
              <DestinationDetailsScreen
                destinationId={currentExplore.destinationId}
                isSaved={savedIds.includes(currentExplore.destinationId)}
                onBack={popExplore}
                onToggleSave={toggleSaved}
                onPlanRoute={planRouteToDestination}
                onFeedback={showFeedback}
              />
            )}

            {currentExplore.name === 'NEARBY_PLACES' && (
              <NearbyPlacesScreen
                userGpsLocation={userGpsLocation}
                onBack={popExplore}
                onPlanRouteToPoint={planRouteToPoint}
              />
            )}
          </>
        )}

        {activeTab === 'REPORT' && (
          <ReportHazardScreen
            reports={hazards}
            userGpsLocation={userGpsLocation}
            showOsmTiles={settings.showOsmTiles}
            onBack={() => setActiveTab('HOME')}
            onOpenEmergency={() => pushHome({ name: 'EMERGENCY_ASSISTANCE' })}
            onRequestGps={() => requestGps(false)}
            onSubmitReport={addHazardReport}
            onDeleteReport={(id) => {
              setHazards((prev) => prev.filter((h) => h.reportId !== id));
              showFeedback('Hazard report deleted.');
            }}
            onFeedback={showFeedback}
          />
        )}
      </main>

      {/* Toast Feedback */}
      {toast && (
        <div className="fixed bottom-24 inset-x-0 flex justify-center px-4 pointer-events-none z-[900]">
          <div className="px-4 py-2.5 rounded-xl bg-[#0D47A1] text-white text-xs font-medium shadow-xl max-w-sm text-center">
            {toast}
          </div>
        </div>
      )}

      {/* Floating White Pill Bottom Navigation (3D isometric icons) */}
      {showBottomBar ? (
        <div className="pointer-events-none fixed bottom-0 inset-x-0 z-[500] flex flex-col items-center pb-safe px-4 pb-2">
          <nav
            aria-label="Primary navigation"
            className="pointer-events-auto w-full max-w-[360px] flex items-center justify-between gap-1 p-1.5 rounded-full bg-white/95 dark:bg-[#131E2E]/95 backdrop-blur-md border border-[#DCE6F3] dark:border-[#25364E] shadow-[0_10px_30px_rgba(13,71,161,0.16)]"
          >
            {(
              [
                { id: 'HOME' as const, label: 'Home', Iso: IsoNavHome },
                { id: 'EXPLORE' as const, label: 'Explore', Iso: IsoNavExplore },
                { id: 'REPORT' as const, label: 'Report', Iso: IsoNavReport },
              ] as const
            ).map(({ id, label, Iso }) => {
              const selected = activeTab === id;
              return (
                <button
                  key={id}
                  type="button"
                  onClick={() => {
                    if (id === 'HOME' && activeTab === 'HOME') {
                      setHomeStack([{ name: 'HOME_MAP' }]);
                    } else if (id === 'EXPLORE' && activeTab === 'EXPLORE') {
                      setExploreStack([{ name: 'EXPLORE_HOME' }]);
                    }
                    setActiveTab(id);
                  }}
                  className={`cursor-pointer transition-all duration-200 whitespace-nowrap ${
                    selected
                      ? 'flex-[1.35] h-[48px] px-4 rounded-full bg-[#1A73E8] text-white shadow-md flex items-center justify-center gap-2 text-[13px] font-semibold'
                      : 'flex-1 h-[48px] px-2 rounded-full text-[#5F6368] dark:text-[#BDC1C6] hover:bg-[#EBF3FF]/70 dark:hover:bg-[#1B293D] flex flex-col items-center justify-center gap-0.5 text-[11px] font-medium'
                  }`}
                >
                  <Iso active={selected} size={selected ? 24 : 22} />
                  <span>{label}</span>
                </button>
              );
            })}
          </nav>

          <TeamAtsFooter className="pointer-events-auto mt-1 px-2.5 py-0.5 rounded-full bg-white/85 dark:bg-[#131E2E]/85 backdrop-blur-sm text-[10px] text-[#5F6368]" />
        </div>
      ) : (
        <footer className="shrink-0 bg-white dark:bg-[#131E2E] border-t border-[#E6EDF7] dark:border-[#25364E] pb-safe">
          <TeamAtsFooter className="py-1.5 text-[11px] text-[#5F6368] dark:text-[#94A3B8]" />
        </footer>
      )}
    </div>
  );
}

export default App;
