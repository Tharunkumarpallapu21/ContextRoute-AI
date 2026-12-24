import { useState } from 'react';
import {
  Compass,
  Info,
  Navigation,
  RefreshCw,
  Volume2,
  VolumeX,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import { ContextRouteMap } from '../components/ContextRouteMap';
import { HazardBadgeIcon, TrafficLegend } from '../components/Common';
import {
  PrimaryButton,
  ScreenHeader,
  SecondaryButton,
  StickyBottomBar,
  SurfaceCard,
} from '../components/DesignSystem';
import {
  PremiumIllustration,
  PremiumIsometricIcon,
  PremiumStatePanel,
} from '../components/PremiumIcons';
import { formatDistanceKm, formatEtaMinutes } from '../lib/formatters';
import { PROVENANCE_LABELS, HAZARD_CATEGORIES, getHazardMeta } from '../types/models';

export function RouteAlternativesScreen() {
  const {
    mapCenter,
    mapZoom,
    setMapViewport,
    userGpsLocation,
    startSelection,
    destinationSelection,
    hazards,
    showLiveTraffic,
    trafficStatus,
    settings,
    routingResult,
    selectedRouteIndex,
    setSelectedRouteIndex,
    isLoadingRoutes,
    cacheStatusMessage,
    executeFindRoutes,
    popHome,
    pushHome,
  } = useApp();

  const routes = routingResult?.status === 'success' ? routingResult.routes : [];

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Route Alternatives"
        subtitle={`${startSelection.label || 'GPS Location'} → ${destinationSelection.label}`}
        onBack={popHome}
      />

      <div className="flex-1 flex flex-col lg:flex-row min-h-0">
        <div className="relative h-[40%] lg:h-full lg:flex-1 bg-[#edf2f9] dark:bg-[#162233]">
          <ContextRouteMap
            center={mapCenter}
            zoom={mapZoom}
            userGpsLocation={userGpsLocation}
            startLocation={startSelection.coordinates}
            destinationLocation={destinationSelection.coordinates}
            routes={routes}
            selectedRouteIndex={selectedRouteIndex}
            hazards={hazards}
            showOsmTiles={settings.showOsmTiles}
            onSelectRoute={setSelectedRouteIndex}
            onViewportChanged={setMapViewport}
          />
          {showLiveTraffic && (
            <div className="absolute bottom-3 left-3 z-10">
              <TrafficLegend status={trafficStatus} />
            </div>
          )}
        </div>

        <aside className="flex-1 lg:flex-none lg:w-[448px] border-t lg:border-t-0 lg:border-l border-[#e3e8f0] dark:border-[#1f2e42] bg-[#f8fafd] dark:bg-[#0b121c] overflow-y-auto cr-scroll p-4 flex flex-col gap-3.5">
          {isLoadingRoutes && (
            <div className="py-12 flex flex-col items-center gap-3.5 text-sm text-[#566070] dark:text-[#aeb8c7] text-center">
              <PremiumIllustration
                asset="routePreferences"
                alt="Finding optimal routes"
                containerClassName="w-28 h-28 cr-shadow-sm"
              />
              <div className="flex items-center gap-2 font-medium">
                <PremiumIsometricIcon icon="state_loading" size={24} className="animate-spin" />
                <span>Calculating context-aware routes...</span>
              </div>
            </div>
          )}

          {!isLoadingRoutes && routingResult?.status === 'unavailable' && (
            <PremiumStatePanel
              icon="state_error"
              raster="routePreferences"
              title={routingResult.title}
              description={routingResult.reason}
              secondaryLabel="Edit Locations"
              onSecondary={popHome}
              actionLabel="Retry"
              onAction={() => executeFindRoutes()}
            />
          )}

          {!isLoadingRoutes && routingResult?.status === 'success' && (
            <>
              <div className="flex items-center justify-between px-1">
                <p className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                  {routes.length} route{routes.length === 1 ? '' : 's'} · {routingResult.providerName}
                </p>
                <button
                  type="button"
                  onClick={() => executeFindRoutes()}
                  aria-label="Refresh routes"
                  className="text-xs font-semibold text-[#1a73e8] dark:text-[#8ab4f8] flex items-center gap-1 hover:underline cursor-pointer"
                >
                  <RefreshCw className="w-3.5 h-3.5" /> Refresh
                </button>
              </div>

              {cacheStatusMessage && (
                <div className="rounded-xl bg-[#edf2f9] dark:bg-[#162233] border border-[#e3e8f0] dark:border-[#1f2e42] px-3 py-2.5 flex items-center gap-2 text-xs text-[#566070] dark:text-[#aeb8c7]">
                  <Info className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8] shrink-0" />
                  <p className="flex-1">{cacheStatusMessage}</p>
                </div>
              )}

              {routes.map((route, idx) => {
                const selected = idx === selectedRouteIndex;
                return (
                  <div
                    key={route.routeId}
                    onClick={() => setSelectedRouteIndex(idx)}
                    className={`rounded-2xl p-4 border cr-press cursor-pointer flex flex-col gap-3 ${
                      selected
                        ? 'bg-white dark:bg-[#111b29] border-[#1a73e8] dark:border-[#8ab4f8] cr-shadow-sm'
                        : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] hover:border-[#cfd8e3] dark:hover:border-[#2c3d54]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-2">
                      <div className="flex items-center gap-2.5 min-w-0">
                        <PremiumIsometricIcon
                          icon={idx === 0 ? 'prio_safest' : 'road_highways'}
                          size={34}
                          active={selected}
                        />
                        <div className="min-w-0">
                          <span className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] block truncate">
                            {route.routeLabel}
                          </span>
                          <span className="text-[11px] font-medium text-[#737e8f] dark:text-[#8a96a8]">
                            {PROVENANCE_LABELS[route.provenance]}
                          </span>
                        </div>
                      </div>
                      {selected && (
                        <span className="text-[11px] font-semibold text-[#1a73e8] dark:text-[#8ab4f8] shrink-0">
                          Selected
                        </span>
                      )}
                    </div>

                    <div className="flex items-baseline gap-3 tabular-nums">
                      <span className="text-[26px] font-bold text-[#1a73e8] dark:text-[#8ab4f8] font-display leading-none">
                        {formatEtaMinutes(route.durationMinutes)}
                      </span>
                      <span className="text-[15px] font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                        {formatDistanceKm(route.distanceKm)}
                      </span>
                    </div>

                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                      {route.characteristics.join(' · ')}
                    </p>

                    <ul className="flex flex-col gap-1 text-xs text-[#1c2431] dark:text-[#edf1f7]">
                      {route.suitabilityReasons.slice(0, 3).map((r, i) => (
                        <li key={i} className="flex items-start gap-1.5">
                          <span className="text-[#1a73e8] dark:text-[#8ab4f8]">·</span>
                          <span>{r}</span>
                        </li>
                      ))}
                    </ul>

                    {route.preferenceCaveats.length > 0 && (
                      <div className="rounded-xl bg-[#f4f7fc] dark:bg-[#162233] px-3 py-2 flex items-start gap-2 text-[11px] text-[#566070] dark:text-[#aeb8c7]">
                        <Info className="w-3.5 h-3.5 shrink-0 mt-0.5 text-[#1a73e8] dark:text-[#8ab4f8]" />
                        <span>{route.preferenceCaveats.join(' ')}</span>
                      </div>
                    )}

                    <div className="flex gap-2.5 pt-1">
                      <SecondaryButton
                        onClick={() => {
                          setSelectedRouteIndex(idx);
                          pushHome({ screen: 'route_details' });
                        }}
                        className="flex-1 h-10 text-xs"
                      >
                        Details
                      </SecondaryButton>
                      <PrimaryButton
                        onClick={() => {
                          setSelectedRouteIndex(idx);
                          pushHome({ screen: 'route_preview' });
                        }}
                        className="flex-1 h-10 text-xs"
                      >
                        Preview Route
                      </PrimaryButton>
                    </div>
                  </div>
                );
              })}
            </>
          )}
        </aside>
      </div>
    </div>
  );
}

export function RouteDetailsScreen() {
  const { selectedRoute, startSelection, destinationSelection, popHome, pushHome } = useApp();

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title={selectedRoute ? `${selectedRoute.routeLabel}` : 'Route Details'}
        subtitle={
          selectedRoute
            ? `${formatEtaMinutes(selectedRoute.durationMinutes)} · ${formatDistanceKm(selectedRoute.distanceKm)}`
            : undefined
        }
        onBack={popHome}
      />

      {!selectedRoute ? (
        <div className="flex-1 flex items-center justify-center p-6">
          <PremiumStatePanel
            icon="state_empty_search"
            raster="routePreferences"
            title="No Active Route Selected"
            description="Select one of the recommended routes to review turn-by-turn directions and hazards."
            actionLabel="Go Back"
            onAction={popHome}
          />
        </div>
      ) : (
        <>
          <div className="flex-1 overflow-y-auto cr-scroll">
            <div className="max-w-4xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
              <SurfaceCard padding="p-5" className="flex flex-col gap-3">
                <div className="flex flex-wrap items-baseline justify-between gap-2">
                  <div className="flex items-baseline gap-3 tabular-nums">
                    <span className="text-3xl font-bold text-[#1a73e8] dark:text-[#8ab4f8] font-display">
                      {formatEtaMinutes(selectedRoute.durationMinutes)}
                    </span>
                    <span className="text-base font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                      {formatDistanceKm(selectedRoute.distanceKm)}
                    </span>
                  </div>
                  <span className="text-xs font-medium text-[#737e8f] dark:text-[#8a96a8]">
                    {PROVENANCE_LABELS[selectedRoute.provenance]}
                  </span>
                </div>

                <div className="pt-2 border-t border-[#e3e8f0] dark:border-[#1f2e42] text-sm text-[#1c2431] dark:text-[#edf1f7] flex flex-col gap-1">
                  <p>
                    <span className="text-[#566070] dark:text-[#aeb8c7]">From:</span>{' '}
                    {startSelection.label || 'GPS Location'}
                  </p>
                  <p>
                    <span className="text-[#566070] dark:text-[#aeb8c7]">To:</span>{' '}
                    {destinationSelection.label}
                  </p>
                </div>

                {(selectedRoute.tollNote || selectedRoute.roadConditionNote) && (
                  <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5 pt-1">
                    {selectedRoute.tollNote && (
                      <div className="text-xs text-[#566070] dark:text-[#aeb8c7] bg-[#f4f7fc] dark:bg-[#162233] rounded-xl p-3">
                        <strong className="text-[#0f1e36] dark:text-[#f3f6fb] block mb-0.5">
                          Toll Information
                        </strong>
                        {selectedRoute.tollNote}
                      </div>
                    )}
                    {selectedRoute.roadConditionNote && (
                      <div className="text-xs text-[#566070] dark:text-[#aeb8c7] bg-[#f4f7fc] dark:bg-[#162233] rounded-xl p-3">
                        <strong className="text-[#0f1e36] dark:text-[#f3f6fb] block mb-0.5">
                          Road Conditions
                        </strong>
                        {selectedRoute.roadConditionNote}
                      </div>
                    )}
                  </div>
                )}
              </SurfaceCard>

              {selectedRoute.nearbyHazards.length > 0 && (
                <SurfaceCard padding="p-5" className="flex flex-col gap-3">
                  <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                    Community Hazards Along Route ({selectedRoute.nearbyHazards.length})
                  </h3>
                  <div className="flex flex-col gap-2.5">
                    {selectedRoute.nearbyHazards.map((h) => (
                      <div key={h.reportId} className="flex items-center gap-3">
                        <HazardBadgeIcon category={h.hazardType} size="sm" />
                        <div className="min-w-0 flex-1">
                          <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                            {getHazardMeta(h.hazardType).label}
                          </p>
                          <p className="text-xs text-[#566070] dark:text-[#aeb8c7] truncate">
                            {h.description || h.locationName}
                          </p>
                        </div>
                      </div>
                    ))}
                  </div>
                </SurfaceCard>
              )}

              <SurfaceCard padding="p-5" className="flex flex-col gap-3">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Turn-by-Turn Directions ({selectedRoute.steps.length})
                </h3>
                <div className="divide-y divide-[#edf2f9] dark:divide-[#1f2e42]">
                  {selectedRoute.steps.map((step, i) => (
                    <div key={i} className="py-3 flex items-start gap-3">
                      <span className="w-7 h-7 rounded-full bg-[#e8f0fe] dark:bg-[#1a73e8]/22 text-[#0b3b8c] dark:text-[#dce8ff] text-xs font-bold flex items-center justify-center shrink-0 tabular-nums">
                        {i + 1}
                      </span>
                      <div className="flex-1 min-w-0">
                        <p className="text-sm font-medium text-[#1c2431] dark:text-[#edf1f7]">
                          {step.instruction}
                        </p>
                        <p className="text-xs text-[#566070] dark:text-[#aeb8c7] tabular-nums mt-0.5">
                          {formatDistanceKm(step.distanceMeters / 1000)}
                        </p>
                      </div>
                    </div>
                  ))}
                </div>
              </SurfaceCard>
            </div>
          </div>

          <StickyBottomBar maxWidthClass="max-w-4xl">
            <PrimaryButton onClick={() => pushHome({ screen: 'route_preview' })} className="w-full">
              Continue to Route Preview
            </PrimaryButton>
          </StickyBottomBar>
        </>
      )}
    </div>
  );
}

export function RoutePreviewScreen() {
  const {
    mapCenter,
    mapZoom,
    setMapViewport,
    userGpsLocation,
    startSelection,
    destinationSelection,
    hazards,
    settings,
    routingResult,
    selectedRouteIndex,
    selectedRoute,
    startNavigation,
    popHome,
    resetHomeTo,
  } = useApp();

  const routes = routingResult?.status === 'success' ? routingResult.routes : [];

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Route Preview"
        subtitle={selectedRoute?.routeLabel}
        onBack={popHome}
      />

      <div className="flex-1 flex flex-col lg:flex-row min-h-0">
        <div className="flex-[0.6] lg:flex-1 min-h-[260px]">
          <ContextRouteMap
            center={mapCenter}
            zoom={mapZoom}
            userGpsLocation={userGpsLocation}
            startLocation={startSelection.coordinates}
            destinationLocation={destinationSelection.coordinates}
            routes={routes}
            selectedRouteIndex={selectedRouteIndex}
            hazards={hazards}
            showOsmTiles={settings.showOsmTiles}
            onViewportChanged={setMapViewport}
          />
        </div>

        <aside className="flex-[0.4] lg:flex-none lg:w-[400px] border-t lg:border-t-0 lg:border-l border-[#e3e8f0] dark:border-[#1f2e42] bg-white dark:bg-[#111b29] p-5 overflow-y-auto cr-scroll flex flex-col gap-4">
          {selectedRoute && (
            <div>
              <p className="text-xs font-medium text-[#566070] dark:text-[#aeb8c7]">
                {selectedRoute.routeLabel}
              </p>
              <div className="flex items-baseline gap-3 tabular-nums mt-1">
                <span className="text-3xl font-bold text-[#1a73e8] dark:text-[#8ab4f8] font-display">
                  {formatEtaMinutes(selectedRoute.durationMinutes)}
                </span>
                <span className="text-base font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                  {formatDistanceKm(selectedRoute.distanceKm)}
                </span>
              </div>
            </div>
          )}

          <div className="rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] p-3.5 text-sm text-[#1c2431] dark:text-[#edf1f7] flex flex-col gap-1.5">
            <p className="truncate">
              <span className="text-[#566070] dark:text-[#aeb8c7]">From:</span>{' '}
              {startSelection.label || 'GPS Location'}
            </p>
            <p className="truncate">
              <span className="text-[#566070] dark:text-[#aeb8c7]">To:</span>{' '}
              {destinationSelection.label}
            </p>
          </div>

          <div className="flex gap-2.5 mt-auto">
            <SecondaryButton
              onClick={() => resetHomeTo({ screen: 'location_search' })}
              className="flex-1 h-11 text-xs"
            >
              Edit Locations
            </SecondaryButton>
            <SecondaryButton onClick={popHome} className="flex-1 h-11 text-xs">
              Change Route
            </SecondaryButton>
          </div>

          <PrimaryButton onClick={startNavigation} className="w-full">
            <Navigation className="w-4 h-4" />
            Start Navigation
          </PrimaryButton>
        </aside>
      </div>
    </div>
  );
}

export function LiveNavigationScreen() {
  const {
    mapCenter,
    mapZoom,
    setMapViewport,
    userGpsLocation,
    startSelection,
    destinationSelection,
    hazards,
    settings,
    routingResult,
    selectedRouteIndex,
    selectedRoute,
    currentStepIndex,
    setCurrentStepIndex,
    endNavigation,
    pushHome,
    submitQuickHazard,
    showToast,
  } = useApp();

  const [muted, setMuted] = useState(false);
  const [showReportSheet, setShowReportSheet] = useState(false);

  const routes = routingResult?.status === 'success' ? routingResult.routes : [];
  const step = selectedRoute?.steps[currentStepIndex];
  const nextStep = selectedRoute?.steps[currentStepIndex + 1];

  const speakStep = (text: string) => {
    if (muted || typeof window === 'undefined' || !('speechSynthesis' in window)) return;
    window.speechSynthesis.cancel();
    window.speechSynthesis.speak(new SpeechSynthesisUtterance(text));
  };

  return (
    <div className="relative w-full h-full overflow-hidden">
      <ContextRouteMap
        center={step?.maneuverLocation ?? userGpsLocation ?? mapCenter}
        zoom={Math.max(mapZoom, 13)}
        userGpsLocation={userGpsLocation ?? startSelection.coordinates}
        startLocation={startSelection.coordinates}
        destinationLocation={destinationSelection.coordinates}
        routes={routes}
        selectedRouteIndex={selectedRouteIndex}
        hazards={hazards}
        showOsmTiles={settings.showOsmTiles}
        onViewportChanged={setMapViewport}
      />

      {/* High-Contrast Google Maps Turn Banner */}
      <div className="pointer-events-none absolute top-3 left-3 right-3 z-10 flex justify-center">
        <div className="pointer-events-auto w-full max-w-2xl rounded-3xl bg-[#0f4ea3] text-white cr-shadow-float p-4 sm:p-5 flex flex-col gap-2.5">
          <div className="flex items-start justify-between gap-3">
            <div className="flex items-start gap-3">
              <div className="w-10 h-10 rounded-2xl bg-white/15 flex items-center justify-center shrink-0">
                <Compass className="w-6 h-6" />
              </div>
              <div>
                <p className="text-base sm:text-lg font-bold font-display leading-snug">
                  {step?.instruction || `Follow route toward ${destinationSelection.label}`}
                </p>
                {nextStep && (
                  <p className="text-xs text-white/80 mt-0.5">Then · {nextStep.instruction}</p>
                )}
              </div>
            </div>
            <button
              type="button"
              onClick={() => setMuted((m) => !m)}
              aria-label={muted ? 'Unmute voice' : 'Mute voice'}
              className="w-11 h-11 rounded-full bg-white/15 hover:bg-white/25 flex items-center justify-center shrink-0 cr-press cursor-pointer"
            >
              {muted ? <VolumeX className="w-5 h-5" /> : <Volume2 className="w-5 h-5" />}
            </button>
          </div>
          {selectedRoute && selectedRoute.steps.length > 1 && (
            <div className="flex items-center gap-2 pt-1 text-xs">
              <button
                type="button"
                disabled={currentStepIndex === 0}
                onClick={() => {
                  const next = Math.max(0, currentStepIndex - 1);
                  setCurrentStepIndex(next);
                  const s = selectedRoute.steps[next];
                  if (s) speakStep(s.instruction);
                }}
                className="min-h-[34px] px-3 rounded-xl bg-white/15 hover:bg-white/25 disabled:opacity-40 font-semibold cursor-pointer"
              >
                Previous
              </button>
              <span className="tabular-nums text-white/90 px-1">
                Step {currentStepIndex + 1} of {selectedRoute.steps.length}
              </span>
              <button
                type="button"
                disabled={currentStepIndex >= selectedRoute.steps.length - 1}
                onClick={() => {
                  const next = Math.min(selectedRoute.steps.length - 1, currentStepIndex + 1);
                  setCurrentStepIndex(next);
                  const s = selectedRoute.steps[next];
                  if (s) speakStep(s.instruction);
                }}
                className="min-h-[34px] px-3 rounded-xl bg-white/15 hover:bg-white/25 disabled:opacity-40 font-semibold cursor-pointer"
              >
                Next Step
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Bottom Controls Capsule */}
      <div className="absolute bottom-3 left-3 right-3 z-10 flex justify-center">
        <div className="w-full max-w-2xl rounded-3xl cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float p-4 flex flex-col gap-3">
          <div className="flex items-center justify-between gap-3">
            <div className="min-w-0">
              <p className="text-2xl font-bold text-[#1a73e8] dark:text-[#8ab4f8] tabular-nums font-display leading-none">
                {selectedRoute ? formatEtaMinutes(selectedRoute.durationMinutes) : '--'}
              </p>
              <p className="text-xs text-[#566070] dark:text-[#aeb8c7] tabular-nums truncate mt-1">
                {selectedRoute ? formatDistanceKm(selectedRoute.distanceKm) : ''} ·{' '}
                {destinationSelection.label}
              </p>
            </div>
            <button
              type="button"
              onClick={endNavigation}
              className="px-5 h-11 rounded-xl bg-[#d32f2f] hover:bg-[#b71c1c] text-white text-sm font-semibold cr-press cursor-pointer shrink-0"
            >
              Exit
            </button>
          </div>

          <div className="grid grid-cols-3 gap-2">
            <button
              type="button"
              onClick={() => pushHome({ screen: 'route_details' })}
              className="h-11 rounded-xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] text-xs font-semibold flex items-center justify-center gap-1.5 cr-press cursor-pointer hover:bg-[#f4f7fc] dark:hover:bg-[#162233]"
            >
              <PremiumIsometricIcon icon="road_highways" size={22} /> Overview
            </button>
            <button
              type="button"
              onClick={() => setShowReportSheet(true)}
              className="h-11 rounded-xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] text-xs font-semibold flex items-center justify-center gap-1.5 cr-press cursor-pointer hover:bg-[#f4f7fc] dark:hover:bg-[#162233]"
            >
              <PremiumIsometricIcon icon="nav_report" size={22} active /> Report
            </button>
            <button
              type="button"
              onClick={() => pushHome({ screen: 'emergency_assistance' })}
              className="h-11 rounded-xl bg-[#fef2f2] dark:bg-[#d32f2f]/15 border border-[#fecaca] dark:border-[#7f1d1d] text-[#b91c1c] dark:text-[#f87171] text-xs font-semibold flex items-center justify-center gap-1.5 cr-press cursor-pointer"
            >
              <PremiumIsometricIcon icon="prof_emergency" size={22} /> Emergency
            </button>
          </div>
        </div>
      </div>

      {showReportSheet && (
        <div
          className="fixed inset-0 z-30 bg-black/50 backdrop-blur-sm flex items-end sm:items-center justify-center p-0 sm:p-4"
          onClick={() => setShowReportSheet(false)}
        >
          <div
            className="w-full max-w-md rounded-t-3xl sm:rounded-3xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] p-5 flex flex-col gap-3.5 cr-shadow-float"
            onClick={(e) => e.stopPropagation()}
          >
            <div className="w-10 h-1 rounded-full bg-[#cfd8e3] dark:bg-[#2c3d54] mx-auto sm:hidden" />
            <h3 className="text-base font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              Quick Hazard Report
            </h3>
            <div className="grid grid-cols-2 gap-2.5">
              {HAZARD_CATEGORIES.slice(0, 6).map((cat) => (
                <button
                  key={cat.id}
                  type="button"
                  onClick={() => {
                    const pt = userGpsLocation ?? startSelection.coordinates ?? mapCenter;
                    submitQuickHazard(cat.id, pt);
                    showToast(`Reported: ${cat.label}`);
                    setShowReportSheet(false);
                  }}
                  className="p-3 rounded-2xl border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center gap-2.5 text-left hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cr-press cursor-pointer"
                >
                  <HazardBadgeIcon category={cat.id} size="sm" />
                  <span className="text-xs font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                    {cat.shortLabel}
                  </span>
                </button>
              ))}
            </div>
            <SecondaryButton onClick={() => setShowReportSheet(false)} className="w-full h-11">
              Cancel
            </SecondaryButton>
          </div>
        </div>
      )}
    </div>
  );
}
