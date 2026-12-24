import React, { useState } from 'react';
import {
  Plus,
  Minus,
  LocateFixed,
  Search,
  MapPinOff,
  WifiOff,
  ShieldAlert,
  Activity,
} from 'lucide-react';
import type {
  AppSettingsState,
  GeoPoint,
  HazardReport,
  LocationSelection,
  TrafficStatus,
  UserProfile,
} from '../types';
import { ContextRouteBrand, GenderAvatar, TrafficLegend } from '../components/BrandAndIcons';
import { LeafletMapView } from '../components/LeafletMapView';

interface HomeMapScreenProps {
  mapCenter: GeoPoint;
  mapZoom: number;
  userGpsLocation: GeoPoint | null;
  gpsStatus: 'idle' | 'fetching' | 'ready' | 'denied' | 'unavailable';
  isOnline: boolean;
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  hazards: HazardReport[];
  settings: AppSettingsState;
  userProfile: UserProfile;
  trafficStatus: TrafficStatus;
  onViewportChanged: (center: GeoPoint, zoom: number) => void;
  onZoomIn: () => void;
  onZoomOut: () => void;
  onRecenter: () => void;
  onOpenSearch: () => void;
  onOpenProfile: () => void;
  onOpenEmergency: () => void;
  onRequestGps: () => void;
}

export const HomeMapScreen: React.FC<HomeMapScreenProps> = ({
  mapCenter,
  mapZoom,
  userGpsLocation,
  gpsStatus,
  isOnline,
  startSelection,
  destinationSelection,
  hazards,
  settings,
  userProfile,
  trafficStatus,
  onViewportChanged,
  onZoomIn,
  onZoomOut,
  onRecenter,
  onOpenSearch,
  onOpenProfile,
  onOpenEmergency,
  onRequestGps,
}) => {
  const [trafficOpen, setTrafficOpen] = useState(false);

  return (
    <div className="relative w-full h-full overflow-hidden">
      <LeafletMapView
        center={mapCenter}
        zoom={mapZoom}
        userGpsLocation={userGpsLocation}
        startLocation={startSelection.coordinates}
        destinationLocation={destinationSelection.coordinates}
        hazards={hazards}
        showOsmTiles={settings.showOsmTiles}
        showTrafficOverlay={true}
        onViewportChanged={onViewportChanged}
      />

      {/* Approved transparent lower-edge blue scrim */}
      <div className="pointer-events-none absolute top-0 inset-x-0 h-56 cr-home-scrim z-[300]" />

      {/* Top Overlay Header + Search Bar */}
      <div className="pointer-events-none absolute top-0 inset-x-0 z-[400] px-4 pt-3 pb-4">
        <div className="max-w-4xl mx-auto space-y-2.5">
          <div className="pointer-events-auto flex items-center justify-between gap-3">
            <div className="min-w-0">
              <ContextRouteBrand onBlue className="text-[22px] leading-tight block" />
              <p className="text-[11px] font-medium text-[#EAF3FF] tracking-wide truncate">
                Context-Aware Intelligent Navigation
              </p>
            </div>
            <button
              type="button"
              onClick={onOpenProfile}
              aria-label="Open Profile"
              className="w-11 h-11 rounded-full bg-[#092C64]/55 border border-white/80 flex items-center justify-center shadow-md hover:bg-[#092C64]/75 transition-colors cursor-pointer shrink-0"
            >
              <GenderAvatar
                displayName={userProfile.displayName}
                genderOverride={userProfile.avatarColorIndex}
                photoDataUrl={userProfile.photoDataUrl}
                size={34}
              />
            </button>
          </div>

          <button
            type="button"
            onClick={onOpenSearch}
            className="pointer-events-auto w-full min-h-[52px] px-4 py-3 rounded-[28px] bg-white/96 dark:bg-[#131E2E]/95 border border-[#C9D8ED] dark:border-[#25364E] shadow-md flex items-center gap-3 text-left hover:bg-white dark:hover:bg-[#172233] transition-colors cursor-pointer"
          >
            <Search className="w-5 h-5 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
            <span className="flex-1 text-[15px] text-[#101C32] dark:text-[#F1F3F4] truncate">
              {destinationSelection.label || 'Where do you want to go?'}
            </span>
          </button>

          {/* Status banners */}
          <div className="max-w-xl space-y-1.5">
            {gpsStatus === 'denied' && (
              <div className="pointer-events-auto flex items-center gap-2.5 px-3 py-2 rounded-xl bg-white/95 dark:bg-[#131E2E]/95 border border-[#7285A0]/60 shadow-sm text-xs text-[#101C32] dark:text-[#F1F3F4]">
                <MapPinOff className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
                <span className="flex-1">
                  Location access is off. Allow GPS to center on your position.
                </span>
                <button
                  type="button"
                  onClick={onRequestGps}
                  className="font-semibold text-[#005BDB] dark:text-[#8AB4F8] px-2 py-1 hover:underline shrink-0 cursor-pointer"
                >
                  Allow
                </button>
              </div>
            )}

            {!isOnline && (
              <div className="pointer-events-auto flex items-center gap-2.5 px-3 py-2 rounded-xl bg-white/95 dark:bg-[#131E2E]/95 border border-[#7285A0]/60 shadow-sm text-xs text-[#101C32] dark:text-[#F1F3F4]">
                <WifiOff className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
                <span>
                  Offline mode: live tiles and online routing need an internet connection.
                </span>
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Bottom-left: Traffic Status & Emergency Quick Access */}
      <div className="absolute left-4 bottom-28 md:bottom-24 z-[400] flex flex-col items-start gap-2">
        <div className="relative">
          {trafficOpen && (
            <div className="mb-2">
              <TrafficLegend status={trafficStatus} />
            </div>
          )}
          <button
            type="button"
            onClick={() => setTrafficOpen((v) => !v)}
            className="min-h-[44px] px-3.5 py-2 rounded-full bg-white/92 dark:bg-[#131E2E]/92 border border-[#C9D8ED] dark:border-[#25364E] shadow-md flex items-center gap-2 text-xs font-medium text-[#101C32] dark:text-[#F1F3F4] hover:bg-white dark:hover:bg-[#1B293D] transition-colors cursor-pointer whitespace-nowrap"
          >
            <Activity className="w-4 h-4 text-[#1E8E3E]" />
            <span>
              Traffic · {trafficStatus === 'LIVE' ? 'Live' : trafficStatus === 'LOADING' ? 'Updating' : trafficStatus === 'STALE' ? 'Stale' : 'Offline'}
            </span>
          </button>
        </div>

        <button
          type="button"
          onClick={onOpenEmergency}
          className="min-h-[44px] px-3.5 py-2 rounded-full bg-[#FEE4E2]/96 dark:bg-[#3D1A18]/95 border border-[#B42318]/50 text-[#7A271A] dark:text-[#FEE4E2] shadow-md flex items-center gap-2 text-xs font-semibold hover:brightness-95 transition cursor-pointer whitespace-nowrap"
        >
          <ShieldAlert className="w-4 h-4 text-[#B42318] dark:text-[#F97066]" />
          <span>Emergency</span>
        </button>
      </div>

      {/* Bottom-right: Map Zoom & Recenter Controls */}
      <div className="absolute right-4 bottom-28 md:bottom-24 z-[400] flex flex-col items-end gap-2.5">
        {settings.showMapZoomControls && (
          <div className="w-12 rounded-full bg-white/92 dark:bg-[#131E2E]/92 border border-[#7285A0]/60 shadow-md flex flex-col overflow-hidden">
            <button
              type="button"
              onClick={onZoomIn}
              aria-label="Zoom in"
              className="w-12 h-12 flex items-center justify-center text-[#005BDB] dark:text-[#8AB4F8] hover:bg-[#EAF3FF] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
            >
              <Plus className="w-5 h-5" />
            </button>
            <div className="h-px mx-2.5 bg-[#C9D8ED] dark:bg-[#25364E]" />
            <button
              type="button"
              onClick={onZoomOut}
              aria-label="Zoom out"
              className="w-12 h-12 flex items-center justify-center text-[#005BDB] dark:text-[#8AB4F8] hover:bg-[#EAF3FF] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
            >
              <Minus className="w-5 h-5" />
            </button>
          </div>
        )}

        <button
          type="button"
          onClick={onRecenter}
          aria-label="Recenter map"
          className="w-12 h-12 rounded-full bg-white/92 dark:bg-[#131E2E]/92 border border-[#7285A0]/60 shadow-md flex items-center justify-center text-[#005BDB] dark:text-[#8AB4F8] hover:bg-[#EAF3FF] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
        >
          <LocateFixed className="w-5 h-5" />
        </button>
      </div>
    </div>
  );
};
