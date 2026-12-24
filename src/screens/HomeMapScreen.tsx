import { useState } from 'react';
import { ChevronRight, LocateFixed, Minus, Plus, Search } from 'lucide-react';
import { useApp } from '../context/AppContext';
import { ContextRouteMap } from '../components/ContextRouteMap';
import { GenderAvatar, getEffectiveGender, TrafficLegend } from '../components/Common';
import { PremiumIllustration, PremiumIsometricIcon } from '../components/PremiumIcons';

export function HomeMapScreen() {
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
    profile,
    gpsStatus,
    refreshGpsLocation,
    resetWizardToStep1,
    pushHome,
    openProfile,
    setActiveTab,
    savedDestIds,
  } = useApp();

  const [zoomInTrigger, setZoomInTrigger] = useState(0);
  const [zoomOutTrigger, setZoomOutTrigger] = useState(0);
  const [recenterTrigger, setRecenterTrigger] = useState(0);

  const openPlanner = () => {
    resetWizardToStep1();
    pushHome({ screen: 'location_search' });
  };

  return (
    <div className="relative w-full h-full overflow-hidden">
      <ContextRouteMap
        center={mapCenter}
        zoom={mapZoom}
        userGpsLocation={userGpsLocation}
        startLocation={startSelection.coordinates}
        destinationLocation={destinationSelection.coordinates}
        hazards={hazards}
        showOsmTiles={settings.showOsmTiles}
        zoomInTrigger={zoomInTrigger}
        zoomOutTrigger={zoomOutTrigger}
        recenterTrigger={recenterTrigger}
        onViewportChanged={setMapViewport}
      />

      {/* Mobile Floating Search Capsule + Profile + GPS Notice */}
      <div className="lg:hidden pointer-events-none absolute top-0 left-0 right-0 z-10 flex justify-center px-3.5 pt-3">
        <div className="pointer-events-auto w-full max-w-[600px] flex flex-col gap-2">
          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={openPlanner}
              className="flex-1 h-[54px] rounded-full cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float px-4 flex items-center gap-3 text-left cr-press cursor-pointer"
            >
              <Search className="w-5 h-5 text-[#1a73e8] dark:text-[#8ab4f8] shrink-0" />
              <span
                className={`text-[15px] truncate flex-1 ${
                  destinationSelection.label
                    ? 'text-[#0f1e36] dark:text-[#f3f6fb] font-semibold'
                    : 'text-[#566070] dark:text-[#aeb8c7]'
                }`}
              >
                {destinationSelection.label || 'Where do you want to go?'}
              </span>
              <span className="text-xs font-semibold text-[#1a73e8] dark:text-[#8ab4f8] shrink-0">
                Plan
              </span>
            </button>

            <button
              type="button"
              onClick={openProfile}
              aria-label="Open Profile"
              className="w-[54px] h-[54px] rounded-full cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float flex items-center justify-center shrink-0 cr-press cursor-pointer"
            >
              <GenderAvatar
                gender={getEffectiveGender(profile.displayName, profile.avatarColorIndex)}
                className="w-10 h-10 rounded-full"
              />
            </button>
          </div>

          {gpsStatus.kind !== 'idle' && gpsStatus.kind !== 'ok' && (
            <div className="rounded-2xl cr-glass border border-[#cfd8e3] dark:border-[#2c3d54] cr-shadow-sm px-3 py-2.5 flex items-center gap-2.5 text-xs text-[#1c2431] dark:text-[#edf1f7]">
              <PremiumIsometricIcon icon="state_gps_off" size={26} />
              <span className="flex-1 leading-snug">
                {gpsStatus.kind === 'permission_denied'
                  ? 'Location permission denied. Enable it in browser settings to center on GPS.'
                  : gpsStatus.message}
              </span>
              <button
                type="button"
                onClick={() => refreshGpsLocation(true, true)}
                className="font-semibold text-[#1a73e8] dark:text-[#8ab4f8] px-2 min-h-[32px] hover:underline cursor-pointer shrink-0"
              >
                Retry
              </button>
            </div>
          )}
        </div>
      </div>

      {/* Desktop Floating Navigation Launcher (Apple Maps / Google Maps pattern) */}
      <aside className="hidden lg:flex pointer-events-none absolute top-4 left-4 z-10 w-[348px] flex-col gap-3">
        <div className="pointer-events-auto rounded-3xl cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float overflow-hidden">
          <div className="relative">
            <PremiumIllustration
              asset="routePlannerBanner"
              alt="ContextRoute AI Indian Highway Navigation"
              aspectClass="aspect-[16/8]"
              containerClassName="rounded-none border-0 border-b border-[#e3e8f0] dark:border-[#1f2e42]"
            />
          </div>

          <div className="p-4 flex flex-col gap-3.5">
            <div>
              <h1 className="text-[20px] font-bold font-display tracking-[-0.02em] text-[#0f1e36] dark:text-[#f3f6fb]">
                ContextRoute <span className="text-[#1a73e8] dark:text-[#8ab4f8]">AI</span>
              </h1>
              <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">
                Context-aware route planning across India
              </p>
            </div>

            <button
              type="button"
              onClick={openPlanner}
              className="w-full h-12 rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] border border-[#cfd8e3] dark:border-[#2c3d54] hover:border-[#1a73e8] dark:hover:border-[#8ab4f8] px-3.5 flex items-center gap-3 text-left cr-press cursor-pointer"
            >
              <Search className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8] shrink-0" />
              <span
                className={`text-sm truncate flex-1 ${
                  destinationSelection.label
                    ? 'text-[#0f1e36] dark:text-[#f3f6fb] font-semibold'
                    : 'text-[#566070] dark:text-[#aeb8c7]'
                }`}
              >
                {destinationSelection.label || 'Where do you want to go?'}
              </span>
              <ChevronRight className="w-4 h-4 text-[#737e8f] shrink-0" />
            </button>

            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={openPlanner}
                className="p-2.5 rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] hover:bg-[#e8f0fe] dark:hover:bg-[#1a73e8]/18 border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center gap-2.5 text-left cr-press cursor-pointer"
              >
                <PremiumIsometricIcon icon="ctx_daily_commute" size={30} active />
                <span className="text-xs font-semibold text-[#0f1e36] dark:text-[#f3f6fb] leading-tight">
                  Plan Journey
                </span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('EXPLORE')}
                className="p-2.5 rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] hover:bg-[#e8f0fe] dark:hover:bg-[#1a73e8]/18 border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center gap-2.5 text-left cr-press cursor-pointer"
              >
                <PremiumIsometricIcon icon="nav_explore" size={30} active />
                <span className="text-xs font-semibold text-[#0f1e36] dark:text-[#f3f6fb] leading-tight">
                  Explore India
                </span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('REPORT')}
                className="p-2.5 rounded-2xl bg-[#f4f7fc] dark:bg-[#162233] hover:bg-[#fef3c7]/60 dark:hover:bg-[#f59e0b]/18 border border-[#e3e8f0] dark:border-[#1f2e42] flex items-center gap-2.5 text-left cr-press cursor-pointer"
              >
                <PremiumIsometricIcon icon="nav_report" size={30} active />
                <span className="text-xs font-semibold text-[#0f1e36] dark:text-[#f3f6fb] leading-tight">
                  Report Hazard
                </span>
              </button>
              <button
                type="button"
                onClick={() => pushHome({ screen: 'emergency_assistance' })}
                className="p-2.5 rounded-2xl bg-[#fef2f2] dark:bg-[#d32f2f]/15 hover:bg-[#fee2e2] dark:hover:bg-[#d32f2f]/25 border border-[#fecaca] dark:border-[#7f1d1d] flex items-center gap-2.5 text-left cr-press cursor-pointer"
              >
                <PremiumIsometricIcon icon="prof_emergency" size={30} />
                <span className="text-xs font-semibold text-[#b91c1c] dark:text-[#f87171] leading-tight">
                  Emergency 112
                </span>
              </button>
            </div>

            <div className="pt-2 border-t border-[#e3e8f0] dark:border-[#1f2e42] flex items-center justify-between text-xs text-[#566070] dark:text-[#aeb8c7]">
              <button
                type="button"
                onClick={() => pushHome({ screen: 'saved_places' })}
                className="hover:text-[#1a73e8] dark:hover:text-[#8ab4f8] font-medium cursor-pointer"
              >
                {savedDestIds.length} saved places
              </button>
              <span aria-hidden="true">·</span>
              <button
                type="button"
                onClick={() => setActiveTab('REPORT')}
                className="hover:text-[#1a73e8] dark:hover:text-[#8ab4f8] font-medium cursor-pointer"
              >
                {hazards.length} hazard reports
              </button>
            </div>
          </div>
        </div>

        {gpsStatus.kind !== 'idle' && gpsStatus.kind !== 'ok' && (
          <div className="pointer-events-auto rounded-2xl cr-glass border border-[#cfd8e3] dark:border-[#2c3d54] cr-shadow-sm px-3.5 py-2.5 flex items-center gap-2.5 text-xs text-[#1c2431] dark:text-[#edf1f7]">
            <PremiumIsometricIcon icon="state_gps_off" size={26} />
            <span className="flex-1 leading-snug">
              {gpsStatus.kind === 'permission_denied'
                ? 'Location permission denied. Allow access to show GPS.'
                : gpsStatus.message}
            </span>
            <button
              type="button"
              onClick={() => refreshGpsLocation(true, true)}
              className="font-semibold text-[#1a73e8] dark:text-[#8ab4f8] hover:underline cursor-pointer shrink-0"
            >
              Retry
            </button>
          </div>
        )}
      </aside>

      {/* Bottom Left Live Traffic Legend */}
      {showLiveTraffic && (
        <div className="absolute bottom-5 left-4 lg:left-[380px] z-10">
          <TrafficLegend status={trafficStatus} />
        </div>
      )}

      {/* Bottom Right Floating Map Controls */}
      <div className="absolute bottom-5 right-4 z-10 flex flex-col items-end gap-2.5">
        {settings.showMapZoomControls && (
          <div className="rounded-2xl cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float overflow-hidden flex flex-col">
            <button
              type="button"
              onClick={() => setZoomInTrigger((v) => v + 1)}
              aria-label="Zoom in"
              className="w-11 h-11 flex items-center justify-center text-[#1c2431] dark:text-[#edf1f7] hover:bg-[#f4f7fc] dark:hover:bg-[#1c2b40] transition-colors border-b border-[#e3e8f0] dark:border-[#1f2e42] cursor-pointer"
            >
              <Plus className="w-5 h-5" />
            </button>
            <button
              type="button"
              onClick={() => setZoomOutTrigger((v) => v + 1)}
              aria-label="Zoom out"
              className="w-11 h-11 flex items-center justify-center text-[#1c2431] dark:text-[#edf1f7] hover:bg-[#f4f7fc] dark:hover:bg-[#1c2b40] transition-colors cursor-pointer"
            >
              <Minus className="w-5 h-5" />
            </button>
          </div>
        )}

        <button
          type="button"
          onClick={() => pushHome({ screen: 'emergency_assistance' })}
          aria-label="Emergency Assistance"
          title="Emergency Assistance (112)"
          className="lg:hidden w-12 h-12 rounded-full cr-glass border border-[#fecaca] dark:border-[#7f1d1d] cr-shadow-float flex items-center justify-center cr-press cursor-pointer"
        >
          <PremiumIsometricIcon icon="prof_emergency" size={28} />
        </button>

        <button
          type="button"
          onClick={() => {
            refreshGpsLocation(true, true);
            setRecenterTrigger((v) => v + 1);
          }}
          aria-label="Recenter map"
          title="Recenter on your location"
          className="w-12 h-12 rounded-full cr-glass border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float flex items-center justify-center text-[#1a73e8] dark:text-[#8ab4f8] hover:bg-[#e8f0fe]/60 dark:hover:bg-[#1a73e8]/20 cr-press cursor-pointer"
        >
          <LocateFixed className="w-5 h-5" />
        </button>
      </div>
    </div>
  );
}
