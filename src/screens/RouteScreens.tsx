import React, { useState } from 'react';
import {
  ArrowLeft,
  RefreshCw,
  AlertTriangle,
  Info,
  Navigation,
  Clock,
  Route,
  ChevronRight,
  ShieldAlert,
  Flag,
  CheckCircle2,
  X,
  Compass,
  Settings,
  MapPin,
  CornerUpLeft,
  CornerUpRight,
  ArrowUp,
  RotateCcw,
  Volume2,
  VolumeX,
} from 'lucide-react';
import type {
  GeoPoint,
  HazardCategoryId,
  HazardReport,
  LocationSelection,
  RoutingResult,
  TravelPreferencesState,
} from '../types';
import { PROVENANCE_LABEL } from '../types';
import { HAZARD_CATEGORIES, getHazardCategory } from '../data/catalog';
import { formatDistanceKm, formatEtaMinutes, formatMeters } from '../utils/formatters';
import { LeafletMapView } from '../components/LeafletMapView';
import { HazardIsoIcon } from '../components/BrandAndIcons';
import {
  IsoTrafficMini,
} from '../components/IsometricIllustrations';
import { Iso3DAsset } from '../data/iconRegistry';
import { Check } from 'lucide-react';

/* ── Route Alternatives Screen (Redesigned strictly to spec) ── */
export const RouteAlternativesScreen: React.FC<{
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  isLoading: boolean;
  isOnline?: boolean;
  hazards: HazardReport[];
  showOsmTiles: boolean;
  onBack: () => void;
  onSelectRoute: (idx: number) => void;
  onOpenDetails: (idx: number) => void;
  onOpenPreview: (idx: number) => void;
  onRetry: () => void;
  onEditLocations: () => void;
}> = ({
  startSelection,
  destinationSelection,
  routingResult,
  selectedRouteIndex,
  isLoading,
  isOnline = true,
  hazards,
  showOsmTiles,
  onBack,
  onSelectRoute,
  onOpenDetails,
  onOpenPreview,
  onRetry,
  onEditLocations,
}) => {
  const routes = routingResult?.status === 'SUCCESS' ? routingResult.routes : [];
  const center: GeoPoint =
    destinationSelection.coordinates ??
    startSelection.coordinates ?? { latitude: 28.6139, longitude: 77.209 };
  const isOfflineState = !isLoading && (!isOnline || routes.length === 0);

  return (
    <div className="relative flex flex-col h-full bg-[#F4F6FA] dark:bg-[#0D1520] overflow-hidden">
      {/* Scrollable container with seamless map running cleanly behind fading header */}
      <div className="flex-1 overflow-y-auto cr-scroll">
        {/* Hero Header + Interactive Map Preview Stack (Zero hard dividing line) */}
        <div className="relative w-full">
          {/* Interactive Map Preview */}
          <div className="relative h-[430px] sm:h-[460px] w-full">
            <LeafletMapView
              center={center}
              zoom={routes.length > 0 ? 10 : 12}
              userGpsLocation={destinationSelection.coordinates ?? startSelection.coordinates}
              startLocation={startSelection.coordinates}
              destinationLocation={destinationSelection.coordinates}
              routes={routes}
              selectedRouteIndex={selectedRouteIndex}
              hazards={hazards}
              showOsmTiles={showOsmTiles}
            />
            {/* Single seamless top royal-blue gradient fading smoothly into map */}
            <div className="pointer-events-none absolute inset-x-0 top-0 h-[215px] bg-gradient-to-b from-[#0B439E] via-[#1256B8]/92 to-transparent z-[400]" />
            {/* Smooth bottom fade into #F4F6FA canvas */}
            <div className="pointer-events-none absolute inset-x-0 bottom-0 h-20 bg-gradient-to-b from-transparent to-[#F4F6FA] dark:to-[#0D1520] z-[400]" />
          </div>

          {/* Seamless Header Content overlaid on the blue gradient fade */}
          <header className="absolute inset-x-0 top-0 z-[450] px-4 pt-4 text-white">
            <div className="max-w-xl mx-auto space-y-3">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 min-w-0">
                  <button
                    type="button"
                    onClick={onBack}
                    aria-label="Back"
                    className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0 -ml-2"
                  >
                    <ArrowLeft className="w-5 h-5" strokeWidth={2.2} />
                  </button>
                  <h1 className="font-display font-semibold text-[21px] tracking-tight truncate">
                    Route Alternatives
                  </h1>
                </div>
                <Iso3DAsset id="route_alternatives" size={48} className="shrink-0" />
              </div>

              {/* Translucent From / To Summary Card inside the blue header */}
              <div className="rounded-[16px] bg-white/16 dark:bg-[#0D1520]/40 backdrop-blur-md border border-white/25 px-3.5 py-3 shadow-[0_8px_24px_rgba(9,44,100,0.18)]">
                <div className="flex gap-3">
                  {/* Vertical track: start dot -> dotted line -> end pin */}
                  <div className="flex flex-col items-center pt-1.5 pb-1 shrink-0" aria-hidden="true">
                    <span className="w-2.5 h-2.5 rounded-full bg-white ring-2 ring-white/40" />
                    <span className="w-0 flex-1 border-l border-dashed border-white/65 my-1 min-h-[18px]" />
                    <MapPin className="w-3.5 h-3.5 text-white shrink-0" />
                  </div>

                  <div className="min-w-0 flex-1 space-y-2 text-[13px] leading-snug">
                    <div className="min-w-0">
                      <p className="text-[11px] font-medium text-[#D0E3FF]">From:</p>
                      <p className="text-white font-medium line-clamp-2">
                        {startSelection.label || 'Not selected'}
                      </p>
                    </div>
                    <div className="min-w-0">
                      <p className="text-[11px] font-medium text-[#D0E3FF]">To:</p>
                      <p className="text-white font-semibold line-clamp-1">
                        {destinationSelection.label || 'Not selected'}
                      </p>
                    </div>
                  </div>
                </div>
              </div>
            </div>
          </header>
        </div>

        {/* Overlapping Floating Live Traffic Conditions + State Cards */}
        <div className="max-w-xl mx-auto px-4 -mt-16 relative z-[460] pb-6 space-y-3.5">
          {/* Floating Live Traffic Conditions Card */}
          <section className="bg-white dark:bg-[#131E2E] rounded-[16px] px-4 py-3.5 shadow-[0_6px_22px_rgba(13,71,161,0.10)] border border-[#E6EDF7] dark:border-[#25364E] space-y-2">
            <div className="flex items-center justify-between gap-2.5">
              <div className="flex items-center gap-2.5 min-w-0">
                <IsoTrafficMini size={28} />
                <h2 className="font-display font-semibold text-[15.5px] text-[#101C32] dark:text-white truncate">
                  Live Traffic Conditions
                </h2>
              </div>

              {!isOnline || routingResult?.status === 'UNAVAILABLE' ? (
                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-[#EEF2F6] dark:bg-[#1E2E45] text-[12px] font-medium text-[#5F6368] dark:text-[#CBD5E1] shrink-0">
                  <span className="w-2 h-2 rounded-full bg-[#64748B]" />
                  Offline
                </span>
              ) : (
                <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full bg-[#ECFDF3] dark:bg-[#052E16] text-[12px] font-semibold text-[#2E7D32] dark:text-[#86EFAC] shrink-0">
                  <span className="w-2 h-2 rounded-full bg-[#2E7D32]" />
                  Live
                </span>
              )}
            </div>

            <div className="flex flex-wrap items-center gap-x-4 gap-y-1 text-[12.5px] font-medium text-[#5F6368] dark:text-[#CBD5E1] pl-0.5">
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-[#2E7D32]" />
                Free
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-[#F57C00]" />
                Moderate
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-[#D32F2F]" />
                Heavy
              </span>
              <span className="inline-flex items-center gap-1.5">
                <span className="w-2.5 h-2.5 rounded-full bg-[#880E4F]" />
                Severe
              </span>
            </div>
          </section>

          {/* Content States */}
          {isLoading ? (
            /* Exact Loading State Card */
            <section className="bg-white dark:bg-[#131E2E] rounded-[16px] px-6 pt-8 pb-9 shadow-[0_4px_16px_rgba(0,0,0,0.05)] border border-[#E6EDF7] dark:border-[#25364E] flex flex-col items-center text-center">
              <Iso3DAsset id="plan_journey" size={168} />

              <div className="w-full max-w-[238px] h-[5px] rounded-full bg-[#E8EEF5] dark:bg-[#1B293D] overflow-hidden mt-3">
                <div className="h-full w-3/5 rounded-full bg-[#1A73E8] cr-progress-indeterminate" />
              </div>

              <h3 className="font-display font-semibold text-[22px] leading-tight tracking-tight text-[#101C32] dark:text-white mt-5">
                Finding your routes
              </h3>
              <p className="text-[14px] text-[#5F6368] dark:text-[#BDC1C6] max-w-[295px] leading-relaxed mt-2">
                Checking available routes and saved route data.
              </p>
            </section>
          ) : isOfflineState ? (
            /* Offline Fallback State matching reference image */
            <section className="bg-white dark:bg-[#131E2E] rounded-[16px] px-5 pt-7 pb-6 shadow-[0_4px_16px_rgba(0,0,0,0.05)] border border-[#E6EDF7] dark:border-[#25364E] flex flex-col items-center text-center space-y-2.5">
              <Iso3DAsset id="offline_no_route" size={148} />
              <div className="space-y-1">
                <h3 className="font-display font-bold text-[21px] text-[#101C32] dark:text-white">
                  Offline
                </h3>
                <p className="text-[13.5px] text-[#5F6368] dark:text-[#BDC1C6] max-w-[285px] leading-snug">
                  No route available offline. Connect to plan this route.
                </p>
              </div>
              <div className="w-full flex items-center gap-3 pt-3">
                <button
                  type="button"
                  onClick={onEditLocations}
                  className="flex-1 h-[46px] px-4 rounded-xl bg-white dark:bg-[#172233] border border-[#1A73E8]/55 dark:border-[#2C4466] text-[#1A73E8] dark:text-[#8AB4F8] font-display font-semibold text-[14px] hover:bg-[#EBF3FF] cursor-pointer transition-colors"
                >
                  Edit Locations
                </button>
                <button
                  type="button"
                  onClick={onRetry}
                  className="flex-1 h-[46px] px-4 rounded-xl bg-[#0D56BE] hover:bg-[#0B439E] text-white font-display font-semibold text-[14px] inline-flex items-center justify-center gap-2 shadow-sm cursor-pointer transition-colors"
                >
                  <RefreshCw className="w-4 h-4" />
                  <span>Retry</span>
                </button>
              </div>
            </section>
          ) : (
            /* Success State: Route Alternative Cards */
            <div className="space-y-3">
              <div className="flex items-center justify-between text-xs text-[#5F6F87] dark:text-[#BDC1C6] px-1">
                <span>
                  {routes.length} route{routes.length > 1 ? 's' : ''} ·{' '}
                  {routingResult?.status === 'SUCCESS' ? routingResult.providerName : ''}
                </span>
                <button
                  type="button"
                  onClick={onEditLocations}
                  className="text-[#005BDB] dark:text-[#8AB4F8] font-semibold hover:underline cursor-pointer"
                >
                  Edit Locations
                </button>
              </div>

              {routes.map((route, idx) => {
                const selected = idx === selectedRouteIndex;
                return (
                  <div
                    key={route.routeId}
                    onClick={() => onSelectRoute(idx)}
                    className={`bg-white dark:bg-[#131E2E] rounded-2xl p-4 transition-all cursor-pointer space-y-3 ${
                      selected
                        ? 'border-2 border-[#005BDB] shadow-[0_6px_18px_rgba(0,91,219,0.12)]'
                        : 'border border-[#E2EBF6] dark:border-[#25364E] shadow-xs hover:border-[#B4CBE8]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <p className="text-[11px] font-medium text-[#5F6F87] dark:text-[#94A3B8]">
                          {PROVENANCE_LABEL[route.provenance]}
                          {idx === 0 ? ' · Recommended' : ''}
                        </p>
                        <h3 className="font-display font-semibold text-[15.5px] text-[#101C32] dark:text-white line-clamp-2 mt-0.5">
                          {route.routeLabel}
                        </h3>
                      </div>

                      <div className="flex items-center gap-2.5 shrink-0">
                        <div className="text-right tabular-nums">
                          <p className="font-display font-bold text-lg text-[#005BDB] dark:text-[#8AB4F8] leading-tight">
                            {formatEtaMinutes(route.durationMinutes)}
                          </p>
                          <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6]">
                            {formatDistanceKm(route.distanceKm)}
                          </p>
                        </div>
                        <span
                          className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 ${
                            selected
                              ? 'bg-[#005BDB] text-white'
                              : 'bg-[#EEF2F7] dark:bg-[#1E2E45] border border-[#DCE6F3] dark:border-[#2C405D]'
                          }`}
                        >
                          {selected && <Check className="w-3.5 h-3.5" strokeWidth={3} />}
                        </span>
                      </div>
                    </div>

                    {route.nearbyHazards.length > 0 && (
                      <div className="flex items-center gap-2 text-xs text-[#B42318] dark:text-[#F97066]">
                        <AlertTriangle className="w-4 h-4 shrink-0" />
                        <span>
                          {route.nearbyHazards.length} community hazard report(s) within 2 km
                        </span>
                      </div>
                    )}

                    <p className="text-xs text-[#5F6F87] dark:text-[#BDC1C6]">
                      {route.roadConditionNote}
                    </p>

                    <div className="flex items-center gap-2.5 pt-1">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenDetails(idx);
                        }}
                        className="flex-1 h-11 rounded-xl bg-white dark:bg-[#172233] border border-[#CFE0F6] dark:border-[#2C4466] text-xs font-semibold text-[#005BDB] dark:text-[#8AB4F8] hover:bg-[#F5F9FF] cursor-pointer"
                      >
                        Details
                      </button>
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenPreview(idx);
                        }}
                        className="flex-1 h-11 rounded-xl bg-[#005BDB] text-xs font-semibold text-white hover:bg-[#0D47A1] shadow-xs cursor-pointer"
                      >
                        Preview &amp; Go
                      </button>
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

/* ── Route Details Screen (Screen 06) ── */
export const RouteDetailsScreen: React.FC<{
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  onBack: () => void;
  onContinueToPreview: () => void;
}> = ({ routingResult, selectedRouteIndex, onBack, onContinueToPreview }) => {
  const route =
    routingResult?.status === 'SUCCESS' ? routingResult.routes[selectedRouteIndex] : null;

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-4 py-3 shrink-0">
        <div className="max-w-4xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-display font-semibold text-lg truncate">Route Details</h1>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-24 space-y-5">
          {!route ? (
            <p className="text-sm text-[#465873] dark:text-[#BDC1C6] text-center py-12">
              No route selected.
            </p>
          ) : (
            <>
              <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2">
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                  {PROVENANCE_LABEL[route.provenance]}
                </p>
                <h2 className="font-display font-bold text-lg text-[#101C32] dark:text-white">
                  {route.routeLabel}
                </h2>
                <div className="flex items-center gap-4 text-sm tabular-nums text-[#101C32] dark:text-white">
                  <span className="font-semibold text-[#005BDB] dark:text-[#8AB4F8]">
                    {formatEtaMinutes(route.durationMinutes)}
                  </span>
                  <span aria-hidden="true">·</span>
                  <span>{formatDistanceKm(route.distanceKm)}</span>
                </div>
                {route.tollNote && (
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] pt-1">
                    {route.tollNote}
                  </p>
                )}
              </div>

              {route.suitabilityReasons.length > 0 && (
                <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2">
                  <h3 className="font-semibold text-sm text-[#101C32] dark:text-white flex items-center gap-2">
                    <CheckCircle2 className="w-4 h-4 text-[#1E8E3E]" />
                    <span>Why this route</span>
                  </h3>
                  <ul className="space-y-1.5 text-xs text-[#465873] dark:text-[#BDC1C6] list-disc list-inside">
                    {route.suitabilityReasons.map((r, i) => (
                      <li key={i}>{r}</li>
                    ))}
                  </ul>
                </section>
              )}

              {route.preferenceCaveats.length > 0 && (
                <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2">
                  <h3 className="font-semibold text-sm text-[#101C32] dark:text-white flex items-center gap-2">
                    <Info className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />
                    <span>Preference notes</span>
                  </h3>
                  <ul className="space-y-1.5 text-xs text-[#465873] dark:text-[#BDC1C6] list-disc list-inside">
                    {route.preferenceCaveats.map((c, i) => (
                      <li key={i}>{c}</li>
                    ))}
                  </ul>
                </section>
              )}

              {route.nearbyHazards.length > 0 && (
                <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#B42318]/40 space-y-3">
                  <h3 className="font-semibold text-sm text-[#B42318] dark:text-[#F97066]">
                    Hazards near this corridor ({route.nearbyHazards.length})
                  </h3>
                  <div className="space-y-2">
                    {route.nearbyHazards.map((h) => (
                      <div key={h.reportId} className="flex items-center gap-3">
                        <HazardIsoIcon category={h.hazardType} size={36} />
                        <div className="min-w-0">
                          <p className="text-sm font-medium text-[#101C32] dark:text-white">
                            {getHazardCategory(h.hazardType).label}
                          </p>
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                            {h.locationName}
                          </p>
                        </div>
                      </div>
                    ))}
                  </div>
                </section>
              )}

              <section className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] overflow-hidden">
                <div className="px-4 py-3 border-b border-[#E8F0FA] dark:border-[#25364E]">
                  <h3 className="font-semibold text-sm text-[#101C32] dark:text-white">
                    Turn-by-turn steps ({route.steps.length})
                  </h3>
                </div>
                <div className="divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
                  {route.steps.map((step, i) => (
                    <div key={i} className="px-4 py-3 flex items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <p className="text-sm text-[#101C32] dark:text-white">{step.instruction}</p>
                        {step.roadName && (
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-0.5 truncate">
                            {step.roadName}
                          </p>
                        )}
                      </div>
                      <span className="text-xs font-medium text-[#465873] dark:text-[#BDC1C6] tabular-nums shrink-0">
                        {formatMeters(step.distanceMeters)}
                      </span>
                    </div>
                  ))}
                </div>
              </section>
            </>
          )}
        </div>
      </div>

      {route && (
        <div className="p-4 bg-white dark:bg-[#131E2E] border-t border-[#C9D8ED] dark:border-[#25364E] shrink-0">
          <div className="max-w-4xl mx-auto">
            <button
              type="button"
              onClick={onContinueToPreview}
              className="w-full h-12 rounded-xl bg-[#005BDB] text-white font-semibold text-sm hover:bg-[#092C64] transition-colors cursor-pointer"
            >
              Continue to Route Preview
            </button>
          </div>
        </div>
      )}
    </div>
  );
};

/* ── Route Preview Screen (Screen 07) ── */
export const RoutePreviewScreen: React.FC<{
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  travelPrefs: TravelPreferencesState;
  hazards: HazardReport[];
  showOsmTiles: boolean;
  onBack: () => void;
  onEditLocations: () => void;
  onChangeRoute: () => void;
  onStartNavigation: () => void;
}> = ({
  startSelection,
  destinationSelection,
  routingResult,
  selectedRouteIndex,
  travelPrefs,
  hazards,
  showOsmTiles,
  onBack,
  onEditLocations,
  onChangeRoute,
  onStartNavigation,
}) => {
  const routes = routingResult?.status === 'SUCCESS' ? routingResult.routes : [];
  const route = routes[selectedRouteIndex];

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-4 py-3 shrink-0">
        <div className="max-w-6xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-display font-semibold text-lg truncate">Route Preview</h1>
        </div>
      </header>

      <div className="flex-1 flex flex-col lg:flex-row min-h-0">
        <div className="flex-1 relative min-h-[300px]">
          <LeafletMapView
            center={startSelection.coordinates ?? { latitude: 22.5937, longitude: 78.9629 }}
            zoom={10}
            startLocation={startSelection.coordinates}
            destinationLocation={destinationSelection.coordinates}
            routes={route ? [route] : []}
            selectedRouteIndex={0}
            hazards={hazards}
            showOsmTiles={showOsmTiles}
          />
        </div>

        <div className="p-4 lg:w-[400px] bg-white dark:bg-[#131E2E] border-t lg:border-t-0 lg:border-l border-[#C9D8ED] dark:border-[#25364E] space-y-4 overflow-y-auto cr-scroll">
          {route && (
            <>
              <div className="space-y-1">
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                  {PROVENANCE_LABEL[route.provenance]}
                </p>
                <h2 className="font-display font-bold text-lg text-[#101C32] dark:text-white">
                  {route.routeLabel}
                </h2>
                <div className="flex items-center gap-3 text-sm tabular-nums">
                  <span className="inline-flex items-center gap-1 font-semibold text-[#005BDB] dark:text-[#8AB4F8]">
                    <Clock className="w-4 h-4" />
                    {formatEtaMinutes(route.durationMinutes)}
                  </span>
                  <span className="text-[#465873] dark:text-[#BDC1C6]">·</span>
                  <span className="text-[#101C32] dark:text-white">
                    {formatDistanceKm(route.distanceKm)}
                  </span>
                </div>
              </div>

              <div className="p-3.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] space-y-1.5 text-xs text-[#465873] dark:text-[#BDC1C6]">
                <p className="text-[#101C32] dark:text-white font-medium">
                  From: {startSelection.label}
                </p>
                <p className="text-[#101C32] dark:text-white font-medium">
                  To: {destinationSelection.label}
                </p>
                <p>
                  Vehicle: {(travelPrefs.selectedVehicle ?? 'car').replace(/_/g, ' ')} · Context:{' '}
                  {(travelPrefs.selectedPurpose ?? 'daily_commute').replace(/_/g, ' ')}
                </p>
              </div>

              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={onEditLocations}
                  className="flex-1 h-10 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white cursor-pointer"
                >
                  Edit Locations
                </button>
                <button
                  type="button"
                  onClick={onChangeRoute}
                  className="flex-1 h-10 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white cursor-pointer"
                >
                  Change Route
                </button>
              </div>

              <button
                type="button"
                onClick={onStartNavigation}
                className="w-full h-12 rounded-xl bg-[#005BDB] text-white font-semibold text-sm flex items-center justify-center gap-2 hover:bg-[#092C64] transition-colors cursor-pointer"
              >
                <Navigation className="w-4 h-4" />
                <span>Start Navigation</span>
              </button>
            </>
          )}
        </div>
      </div>
    </div>
  );
};

/* ── Live Navigation Screen (Streamlined 3-View Architecture) ── */
const getManeuverIcon = (instruction: string) => {
  const lower = instruction.toLowerCase();
  if (lower.includes('left')) return CornerUpLeft;
  if (lower.includes('right')) return CornerUpRight;
  if (lower.includes('u-turn') || lower.includes('roundabout')) return RotateCcw;
  return ArrowUp;
};

const formatArrivalTime = (remainingMin: number): string => {
  const arrival = new Date(Date.now() + remainingMin * 60_000);
  return arrival.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit' });
};

type NavViewMode = 'ACTIVE' | 'PIP' | 'SHADE';

export const LiveNavigationScreen: React.FC<{
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  hazards: HazardReport[];
  showOsmTiles: boolean;
  onOpenDetails: () => void;
  onOpenEmergency: () => void;
  onOpenSettings: () => void;
  onSubmitQuickReport: (category: HazardCategoryId, point: GeoPoint) => void;
  onEndNavigation: () => void;
}> = ({
  startSelection,
  destinationSelection,
  routingResult,
  selectedRouteIndex,
  hazards,
  showOsmTiles,
  onSubmitQuickReport,
  onEndNavigation,
}) => {
  const route =
    routingResult?.status === 'SUCCESS' ? routingResult.routes[selectedRouteIndex] : null;
  const steps = route?.steps ?? [];
  const [stepIdx] = useState(0);
  const [viewMode, setViewMode] = useState<NavViewMode>('ACTIVE');
  const [isMuted, setIsMuted] = useState(false);
  const [quickReportOpen, setQuickReportOpen] = useState(false);
  const [recenterTrigger, setRecenterTrigger] = useState(0);
  const [speedKmh, setSpeedKmh] = useState(0);

  // Track real geolocation speed when available; default safely to 0 km/h
  React.useEffect(() => {
    if (!('geolocation' in navigator)) return;
    const watchId = navigator.geolocation.watchPosition(
      (pos) => {
        const mps = pos.coords.speed;
        if (typeof mps === 'number' && Number.isFinite(mps) && mps >= 0) {
          setSpeedKmh(Math.round(mps * 3.6));
        }
      },
      () => {
        // Keep current fallback speed silently when permission is unavailable
      },
      { enableHighAccuracy: true, maximumAge: 5000 }
    );
    return () => navigator.geolocation.clearWatch(watchId);
  }, []);

  const currentStep = steps[stepIdx];
  const centerPoint =
    currentStep?.maneuverLocation ??
    startSelection.coordinates ?? { latitude: 22.5937, longitude: 78.9629 };

  const progressRatio = steps.length > 1 ? stepIdx / (steps.length - 1) : 0.14;
  const remainingKm = route ? Math.max(0, route.distanceKm * (1 - Math.min(1, progressRatio))) : 0;
  const remainingMin = route
    ? Math.max(0, Math.round(route.durationMinutes * (1 - Math.min(1, progressRatio))))
    : 0;
  const arrivalLabel = formatArrivalTime(remainingMin);
  const maneuverDistance = currentStep ? formatMeters(currentStep.distanceMeters) : '—';
  const currentRoad = currentStep?.roadName
    ? `Stay on ${currentStep.roadName}`
    : startSelection.label
    ? `Stay on ${startSelection.label}`
    : 'Follow highlighted route';
  const nextInstruction =
    currentStep?.instruction ?? destinationSelection.label ?? 'Continue to destination';
  const ManeuverIcon = getManeuverIcon(nextInstruction);

  // Derived hazard warning progress segment when active route has nearby hazards
  const hasHazardAhead = Boolean(route && route.nearbyHazards.length > 0);
  const progressPct = Math.round(Math.max(8, Math.min(86, progressRatio * 100)));

  return (
    <div className="relative flex flex-col h-full bg-[var(--cr-bg)] overflow-hidden">
      {/* Full Map Layer (shared behind Active view & blurred in PiP/Shade views) */}
      <div className="relative flex-1 min-h-0">
        <LeafletMapView
          center={centerPoint}
          zoom={14}
          userGpsLocation={centerPoint}
          startLocation={startSelection.coordinates}
          destinationLocation={destinationSelection.coordinates}
          routes={route ? [route] : []}
          selectedRouteIndex={0}
          hazards={hazards}
          showOsmTiles={showOsmTiles}
          navigationMode
          recenterTrigger={recenterTrigger}
        />

        {/* VIEW 1: Active Navigation (Clean View) */}
        {viewMode === 'ACTIVE' && (
          <>
            {/* Top Turn Banner (tap banner to minimize to Mini PiP preview) */}
            <div className="absolute inset-x-0 top-0 z-[500] px-3 pt-3 sm:px-4 sm:pt-4 pointer-events-none">
              <button
                type="button"
                onClick={() => setViewMode('PIP')}
                aria-label="Active turn instruction. Tap to minimize to Picture-in-Picture."
                className="pointer-events-auto w-full max-w-xl mx-auto flex items-center gap-3.5 rounded-[16px] bg-[var(--cr-navy)] text-white px-4 py-3.5 shadow-[0_10px_28px_rgba(9,44,100,0.32)] text-left cursor-pointer active:scale-[0.99] transition-transform"
              >
                <div className="flex flex-col items-center justify-center shrink-0 min-w-[54px]">
                  <ManeuverIcon className="w-8 h-8 text-white" strokeWidth={2.4} />
                  <span className="mt-1 font-display font-bold text-[13px] leading-none tabular-nums text-white/95">
                    {maneuverDistance}
                  </span>
                </div>
                <div className="min-w-0 flex-1">
                  <p className="text-[12.5px] font-medium text-white/80 truncate">
                    {currentRoad}
                  </p>
                  <p className="font-display font-bold text-[18px] leading-snug text-white line-clamp-2 mt-0.5">
                    {nextInstruction}
                  </p>
                </div>
              </button>
            </div>

            {/* Right-Edge Floating Controls: Compass / Recenter & Mute / Unmute */}
            <div className="absolute right-3.5 sm:right-5 top-[128px] z-[460] flex flex-col gap-3">
              <button
                type="button"
                onClick={() => setRecenterTrigger((n) => n + 1)}
                aria-label="Recenter map"
                className="w-12 h-12 rounded-full bg-[var(--cr-surface)] text-[var(--cr-error-bright)] shadow-[0_6px_18px_rgba(0,0,0,0.18)] flex items-center justify-center cursor-pointer active:scale-95 transition-transform"
              >
                <Compass className="w-6 h-6" strokeWidth={2} />
              </button>
              <button
                type="button"
                onClick={() => setIsMuted((m) => !m)}
                aria-label={isMuted ? 'Unmute voice guidance' : 'Mute voice guidance'}
                className="w-12 h-12 rounded-full bg-[var(--cr-surface)] text-[var(--cr-text)] shadow-[0_6px_18px_rgba(0,0,0,0.18)] flex items-center justify-center cursor-pointer active:scale-95 transition-transform"
              >
                {isMuted ? (
                  <VolumeX className="w-5 h-5" strokeWidth={2.1} />
                ) : (
                  <Volume2 className="w-5 h-5" strokeWidth={2.1} />
                )}
              </button>
            </div>

            {/* Bottom-Left Live Speedometer Badge */}
            <div
              aria-label={`Current speed ${speedKmh} km/h`}
              className="absolute left-3.5 sm:left-5 bottom-4 z-[460] w-[60px] h-[60px] rounded-full bg-[var(--cr-surface)] text-[var(--cr-text)] shadow-[0_6px_18px_rgba(0,0,0,0.20)] flex flex-col items-center justify-center tabular-nums"
            >
              <span className="font-display font-bold text-[19px] leading-none">
                {speedKmh}
              </span>
              <span className="text-[10.5px] font-medium text-[var(--cr-text-muted)] leading-tight mt-0.5">
                km/h
              </span>
            </div>
          </>
        )}

        {/* VIEW 2: Home Screen Mini PiP Widget & Status Bar Pill */}
        {viewMode === 'PIP' && (
          <div className="absolute inset-0 z-[520] bg-[var(--cr-bg)]/55 backdrop-blur-xl flex flex-col justify-between p-4">
            {/* Status Bar Live Pill (tap to open Notification Drawer Controls) */}
            <div className="flex justify-center pt-1">
              <button
                type="button"
                onClick={() => setViewMode('SHADE')}
                aria-label="Open navigation notification controls"
                className="inline-flex items-center gap-2.5 px-4 py-1.5 rounded-full bg-[var(--cr-navy)] text-white shadow-[0_8px_24px_rgba(0,0,0,0.28)] font-display font-semibold text-[13px] tabular-nums cursor-pointer active:scale-95 transition-transform"
              >
                <ManeuverIcon className="w-4 h-4 shrink-0" strokeWidth={2.5} />
                <span>{maneuverDistance}</span>
              </button>
            </div>

            {/* Mini Picture-in-Picture Floating Window (bottom-right) */}
            <div className="flex justify-end items-end pb-4">
              <button
                type="button"
                onClick={() => setViewMode('ACTIVE')}
                aria-label="Return to full active navigation"
                className="w-[184px] rounded-[18px] overflow-hidden shadow-[0_18px_42px_rgba(0,0,0,0.34)] bg-[var(--cr-surface)] text-left cursor-pointer active:scale-[0.98] transition-transform"
              >
                <div className="relative h-[138px] w-full pointer-events-none">
                  <LeafletMapView
                    center={centerPoint}
                    zoom={14}
                    userGpsLocation={centerPoint}
                    routes={route ? [route] : []}
                    selectedRouteIndex={0}
                    showOsmTiles={showOsmTiles}
                    navigationMode
                  />
                </div>
                <div className="bg-[var(--cr-navy)] text-white px-2.5 py-2 flex items-start gap-2">
                  <ManeuverIcon className="w-4 h-4 shrink-0 mt-0.5" strokeWidth={2.4} />
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] font-medium text-white/90 truncate">
                      {currentStep?.roadName || destinationSelection.label}
                    </p>
                    <p className="text-[11px] font-semibold tabular-nums text-white/95 mt-0.5">
                      {maneuverDistance} · {arrivalLabel}
                    </p>
                  </div>
                </div>
              </button>
            </div>
          </div>
        )}

        {/* VIEW 3: Notification Drawer Controls */}
        {viewMode === 'SHADE' && (
          <div
            className="absolute inset-0 z-[540] bg-black/50 backdrop-blur-md flex flex-col justify-start p-4 pt-6"
            onClick={() => setViewMode('ACTIVE')}
          >
            <div
              className="w-full max-w-md mx-auto rounded-[22px] bg-[var(--cr-surface)] text-[var(--cr-text)] p-4 shadow-[0_20px_48px_rgba(0,0,0,0.36)] space-y-3.5"
              onClick={(e) => e.stopPropagation()}
            >
              {/* Notification Header */}
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 min-w-0">
                  <span className="w-6 h-6 rounded-md bg-[var(--cr-primary)] text-white flex items-center justify-center shrink-0">
                    <Navigation className="w-3.5 h-3.5" strokeWidth={2.4} />
                  </span>
                  <span className="text-[12.5px] font-medium text-[var(--cr-text-muted)] truncate">
                    ContextRoute · Navigation
                  </span>
                </div>
                <button
                  type="button"
                  onClick={() => setViewMode('ACTIVE')}
                  className="text-[12px] font-semibold text-[var(--cr-primary)] cursor-pointer"
                >
                  Open
                </button>
              </div>

              {/* Body: Maneuver Arrow + Distance & Instruction */}
              <div className="flex items-center gap-3.5">
                <div className="w-11 h-11 rounded-xl bg-[var(--cr-primary-container)] text-[var(--cr-primary)] flex items-center justify-center shrink-0">
                  <ManeuverIcon className="w-7 h-7" strokeWidth={2.4} />
                </div>
                <div className="min-w-0 flex-1">
                  <p className="font-display font-semibold text-[16px] leading-snug text-[var(--cr-text)] line-clamp-2">
                    {maneuverDistance} · {nextInstruction}
                  </p>
                  <p className="text-[12.5px] text-[var(--cr-text-muted)] truncate mt-0.5 tabular-nums">
                    Arrive {arrivalLabel} · {currentStep?.roadName || destinationSelection.label}
                  </p>
                </div>
              </div>

              {/* Horizontal Progress Bar (primary + semantic warning segment) */}
              <div className="relative h-2 w-full rounded-full bg-[var(--cr-surface-variant)] overflow-hidden">
                <div
                  className="absolute inset-y-0 left-0 rounded-full bg-[var(--cr-primary)] transition-all"
                  style={{ width: `${progressPct}%` }}
                />
                {hasHazardAhead && (
                  <div
                    className="absolute inset-y-0 bg-[var(--cr-traffic-moderate)]"
                    style={{ left: `${Math.min(72, progressPct + 4)}%`, width: '16%' }}
                  />
                )}
              </div>

              {/* Action Buttons */}
              <div className="grid grid-cols-2 gap-2.5 pt-0.5">
                <button
                  type="button"
                  onClick={onEndNavigation}
                  className="h-11 rounded-full bg-[var(--cr-surface-variant)] text-[var(--cr-text)] font-display font-semibold text-[13px] inline-flex items-center justify-center gap-1.5 cursor-pointer hover:brightness-95 transition"
                >
                  <X className="w-4 h-4" strokeWidth={2.3} />
                  <span>Exit navigation</span>
                </button>
                <button
                  type="button"
                  onClick={() => setIsMuted((m) => !m)}
                  className="h-11 rounded-full bg-[var(--cr-surface-variant)] text-[var(--cr-text)] font-display font-semibold text-[13px] inline-flex items-center justify-center gap-1.5 cursor-pointer hover:brightness-95 transition"
                >
                  {isMuted ? (
                    <VolumeX className="w-4 h-4" strokeWidth={2.2} />
                  ) : (
                    <Volume2 className="w-4 h-4" strokeWidth={2.2} />
                  )}
                  <span>{isMuted ? 'Unmute voice' : 'Mute voice'}</span>
                </button>
              </div>
            </div>
          </div>
        )}

        {/* Quick Hazard Report Sheet */}
        {quickReportOpen && (
          <div className="absolute inset-0 bg-black/45 z-[600] flex items-end justify-center p-4">
            <div className="bg-[var(--cr-surface)] rounded-3xl p-5 w-full max-w-lg shadow-2xl space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="font-display font-semibold text-base text-[var(--cr-text)]">
                  Report Road Hazard
                </h2>
                <button
                  type="button"
                  onClick={() => setQuickReportOpen(false)}
                  aria-label="Close hazard report sheet"
                  className="p-1.5 rounded-full hover:bg-[var(--cr-surface-variant)] cursor-pointer"
                >
                  <X className="w-5 h-5 text-[var(--cr-text-muted)]" />
                </button>
              </div>
              <div className="grid grid-cols-3 gap-2.5 max-h-[45vh] overflow-y-auto cr-scroll">
                {HAZARD_CATEGORIES.slice(0, 9).map((cat) => (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() => {
                      onSubmitQuickReport(cat.id, centerPoint);
                      setQuickReportOpen(false);
                    }}
                    className="p-2.5 rounded-2xl bg-[var(--cr-surface-variant)] flex flex-col items-center gap-1.5 cursor-pointer hover:brightness-95 transition"
                  >
                    <HazardIsoIcon category={cat.id} size={40} />
                    <span className="text-[11px] font-medium text-[var(--cr-text)] text-center leading-tight">
                      {cat.shortLabel}
                    </span>
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Collapsed Clean Bottom Sheet (shown in Active View only) */}
      {viewMode === 'ACTIVE' && (
        <div className="bg-[var(--cr-surface)] rounded-t-[20px] px-5 pt-4 pb-4 shadow-[0_-8px_28px_rgba(9,44,100,0.12)] z-[500] shrink-0">
          <div className="max-w-xl mx-auto space-y-3.5">
            <div className="text-center tabular-nums">
              <p className="font-display font-bold text-[24px] leading-tight text-[var(--cr-traffic-free)]">
                {formatEtaMinutes(remainingMin)}
              </p>
              <p className="text-[13.5px] font-medium text-[var(--cr-text-muted)] mt-0.5">
                {formatDistanceKm(remainingKm)} · {arrivalLabel} arrival
              </p>
            </div>

            <div className="flex items-center justify-between gap-3">
              <button
                type="button"
                onClick={onEndNavigation}
                className="h-11 px-5 rounded-full bg-[var(--cr-surface-variant)] text-[var(--cr-text)] font-display font-semibold text-[14px] inline-flex items-center gap-2 cursor-pointer hover:brightness-95 transition"
              >
                <X className="w-4 h-4" strokeWidth={2.4} />
                <span>Exit</span>
              </button>

              <button
                type="button"
                onClick={() => setQuickReportOpen(true)}
                aria-label="Report road hazard"
                className="w-11 h-11 rounded-full bg-[var(--cr-error-container)] text-[var(--cr-error)] flex items-center justify-center shadow-xs cursor-pointer active:scale-95 transition-transform"
              >
                <AlertTriangle className="w-5 h-5" strokeWidth={2.2} />
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
