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

/* ── Route Alternatives Screen (Screen 05) ── */
export const RouteAlternativesScreen: React.FC<{
  startSelection: LocationSelection;
  destinationSelection: LocationSelection;
  routingResult: RoutingResult | null;
  selectedRouteIndex: number;
  isLoading: boolean;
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
  const center: GeoPoint = startSelection.coordinates ?? { latitude: 22.5937, longitude: 78.9629 };

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-4 py-3 shrink-0">
        <div className="max-w-7xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display font-semibold text-base truncate">Route Alternatives</h1>
            <p className="text-xs text-[#EAF3FF] truncate">
              {startSelection.label || 'Start'} → {destinationSelection.label || 'Destination'}
            </p>
          </div>
          <button
            type="button"
            onClick={onRetry}
            aria-label="Refresh routes"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
          >
            <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
          </button>
        </div>
      </header>

      <div className="flex-1 flex flex-col lg:flex-row min-h-0">
        <div className="h-[38vh] lg:h-auto lg:flex-1 relative min-h-[240px]">
          <LeafletMapView
            center={center}
            zoom={10}
            startLocation={startSelection.coordinates}
            destinationLocation={destinationSelection.coordinates}
            routes={routes}
            selectedRouteIndex={selectedRouteIndex}
            hazards={hazards}
            showOsmTiles={showOsmTiles}
          />
        </div>

        <div className="flex-1 lg:w-[440px] lg:flex-none overflow-y-auto cr-scroll p-4 pb-8 space-y-3 bg-[#F5F8FC] dark:bg-[#0D1520] border-t lg:border-t-0 lg:border-l border-[#C9D8ED] dark:border-[#25364E]">
          {isLoading ? (
            <div className="py-12 text-center space-y-2">
              <RefreshCw className="w-7 h-7 text-[#005BDB] animate-spin mx-auto" />
              <p className="text-sm font-medium text-[#101C32] dark:text-white">
                Calculating context-aware routes...
              </p>
            </div>
          ) : routes.length === 0 ? (
            <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-6 border border-[#C9D8ED] dark:border-[#25364E] text-center space-y-3">
              <Route className="w-8 h-8 text-[#465873] mx-auto" />
              <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                {routingResult?.status === 'UNAVAILABLE'
                  ? routingResult.title
                  : 'No routes calculated yet'}
              </p>
              <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                {routingResult?.status === 'UNAVAILABLE'
                  ? routingResult.reason
                  : 'Choose a valid start and destination to see alternatives.'}
              </p>
              <div className="flex justify-center gap-2">
                <button
                  type="button"
                  onClick={onEditLocations}
                  className="px-4 py-2 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-xs font-semibold text-[#092C64] dark:text-white cursor-pointer"
                >
                  Edit Locations
                </button>
                <button
                  type="button"
                  onClick={onRetry}
                  className="px-4 py-2 rounded-xl bg-[#005BDB] text-xs font-semibold text-white cursor-pointer"
                >
                  Retry
                </button>
              </div>
            </div>
          ) : (
            <>
              <div className="flex items-center justify-between text-xs text-[#465873] dark:text-[#BDC1C6] px-1">
                <span>
                  {routes.length} route{routes.length > 1 ? 's' : ''} ·{' '}
                  {routingResult?.status === 'SUCCESS' ? routingResult.providerName : ''}
                </span>
                <button
                  type="button"
                  onClick={onEditLocations}
                  className="text-[#005BDB] dark:text-[#8AB4F8] font-medium hover:underline cursor-pointer"
                >
                  Edit
                </button>
              </div>

              {routes.map((route, idx) => {
                const selected = idx === selectedRouteIndex;
                return (
                  <div
                    key={route.routeId}
                    onClick={() => onSelectRoute(idx)}
                    className={`bg-white dark:bg-[#131E2E] rounded-2xl p-4 border transition-colors cursor-pointer space-y-3 ${
                      selected
                        ? 'border-[#005BDB] dark:border-[#8AB4F8] shadow-md'
                        : 'border-[#C9D8ED] dark:border-[#25364E] hover:border-[#7285A0]'
                    }`}
                  >
                    <div className="flex items-start justify-between gap-3">
                      <div className="min-w-0 flex-1">
                        <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                          {PROVENANCE_LABEL[route.provenance]}
                          {idx === 0 ? ' · Recommended' : ''}
                        </p>
                        <h3 className="font-display font-semibold text-[15px] text-[#101C32] dark:text-white line-clamp-2 mt-0.5">
                          {route.routeLabel}
                        </h3>
                      </div>
                      <div className="text-right shrink-0 tabular-nums">
                        <p className="font-display font-bold text-lg text-[#005BDB] dark:text-[#8AB4F8]">
                          {formatEtaMinutes(route.durationMinutes)}
                        </p>
                        <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                          {formatDistanceKm(route.distanceKm)}
                        </p>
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

                    <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                      {route.roadConditionNote}
                    </p>

                    <div className="flex items-center gap-2 pt-1">
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenDetails(idx);
                        }}
                        className="flex-1 h-10 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white hover:bg-[#EAF3FF] dark:hover:bg-[#25364E] cursor-pointer"
                      >
                        Details
                      </button>
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          onOpenPreview(idx);
                        }}
                        className="flex-1 h-10 rounded-xl bg-[#005BDB] text-xs font-semibold text-white hover:bg-[#092C64] cursor-pointer"
                      >
                        Preview &amp; Go
                      </button>
                    </div>
                  </div>
                );
              })}
            </>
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

/* ── Live Navigation Screen (Screen 08) ── */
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
  onOpenDetails,
  onOpenEmergency,
  onOpenSettings,
  onSubmitQuickReport,
  onEndNavigation,
}) => {
  const route =
    routingResult?.status === 'SUCCESS' ? routingResult.routes[selectedRouteIndex] : null;
  const steps = route?.steps ?? [];
  const [stepIdx, setStepIdx] = useState(0);
  const [quickReportOpen, setQuickReportOpen] = useState(false);

  const currentStep = steps[stepIdx];
  const centerPoint =
    currentStep?.maneuverLocation ??
    startSelection.coordinates ?? { latitude: 22.5937, longitude: 78.9629 };

  const progressRatio = steps.length > 1 ? stepIdx / (steps.length - 1) : 0;
  const remainingKm = route ? Math.max(0, route.distanceKm * (1 - progressRatio)) : 0;
  const remainingMin = route ? Math.max(0, Math.round(route.durationMinutes * (1 - progressRatio))) : 0;

  return (
    <div className="relative flex flex-col h-full bg-[#0D1520]">
      {/* Turn-by-turn Top Banner */}
      <div className="bg-[#092C64] text-white px-4 py-3 shadow-lg z-[500] shrink-0">
        <div className="max-w-4xl mx-auto flex items-center gap-3">
          <div className="w-11 h-11 rounded-xl bg-[#005BDB] flex items-center justify-center shrink-0">
            <Compass className="w-6 h-6" />
          </div>
          <div className="min-w-0 flex-1">
            <p className="text-xs text-[#9CCAFF] tabular-nums">
              {currentStep ? formatMeters(currentStep.distanceMeters) : 'Active'}
            </p>
            <p className="font-display font-semibold text-base line-clamp-2">
              {currentStep?.instruction ?? `Navigate to ${destinationSelection.label}`}
            </p>
          </div>
          <button
            type="button"
            onClick={onOpenSettings}
            aria-label="Settings"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <Settings className="w-5 h-5" />
          </button>
        </div>
      </div>

      {/* Full Map */}
      <div className="relative flex-1 min-h-0">
        <LeafletMapView
          center={centerPoint}
          zoom={13}
          userGpsLocation={centerPoint}
          startLocation={startSelection.coordinates}
          destinationLocation={destinationSelection.coordinates}
          routes={route ? [route] : []}
          selectedRouteIndex={0}
          hazards={hazards}
          showOsmTiles={showOsmTiles}
        />

        {/* Quick Action Buttons */}
        <div className="absolute right-4 bottom-4 z-[450] flex flex-col gap-2.5">
          <button
            type="button"
            onClick={() => setQuickReportOpen(true)}
            aria-label="Quick report hazard"
            className="w-12 h-12 rounded-full bg-white dark:bg-[#131E2E] text-[#D97706] shadow-lg border border-[#C9D8ED] dark:border-[#25364E] flex items-center justify-center cursor-pointer"
          >
            <Flag className="w-5 h-5" />
          </button>
          <button
            type="button"
            onClick={onOpenEmergency}
            aria-label="Emergency assistance"
            className="w-12 h-12 rounded-full bg-[#FEE4E2] text-[#B42318] shadow-lg border border-[#B42318]/40 flex items-center justify-center cursor-pointer"
          >
            <ShieldAlert className="w-5 h-5" />
          </button>
        </div>

        {/* Quick Report Sheet */}
        {quickReportOpen && (
          <div className="absolute inset-0 bg-black/45 z-[600] flex items-end justify-center p-4">
            <div className="bg-white dark:bg-[#131E2E] rounded-3xl p-5 w-full max-w-lg shadow-2xl space-y-4">
              <div className="flex items-center justify-between">
                <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                  Quick Hazard Report
                </h2>
                <button
                  type="button"
                  onClick={() => setQuickReportOpen(false)}
                  className="p-1.5 rounded-full hover:bg-[#EFF4FC] dark:hover:bg-[#1B293D] cursor-pointer"
                >
                  <X className="w-5 h-5 text-[#465873] dark:text-[#BDC1C6]" />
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
                    className="p-2.5 rounded-2xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] flex flex-col items-center gap-1.5 hover:border-[#005BDB] cursor-pointer"
                  >
                    <HazardIsoIcon category={cat.id} size={40} />
                    <span className="text-[11px] font-medium text-[#101C32] dark:text-white text-center leading-tight">
                      {cat.shortLabel}
                    </span>
                  </button>
                ))}
              </div>
            </div>
          </div>
        )}
      </div>

      {/* Bottom HUD */}
      <div className="bg-white dark:bg-[#131E2E] border-t border-[#C9D8ED] dark:border-[#25364E] px-4 py-3 z-[500] shrink-0">
        <div className="max-w-4xl mx-auto flex items-center justify-between gap-3">
          <div className="tabular-nums min-w-0">
            <p className="font-display font-bold text-xl text-[#1E8E3E]">
              {formatEtaMinutes(remainingMin)}
            </p>
            <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
              {formatDistanceKm(remainingKm)} remaining · Step {Math.min(stepIdx + 1, Math.max(1, steps.length))}/{Math.max(1, steps.length)}
            </p>
          </div>

          <div className="flex items-center gap-2 shrink-0">
            {steps.length > 1 && (
              <button
                type="button"
                onClick={() => setStepIdx((i) => Math.min(steps.length - 1, i + 1))}
                className="h-10 px-3 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-xs font-semibold text-[#092C64] dark:text-white cursor-pointer flex items-center gap-1"
              >
                <span>Next Step</span>
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            )}
            <button
              type="button"
              onClick={onOpenDetails}
              className="h-10 px-3 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white cursor-pointer"
            >
              Steps
            </button>
            <button
              type="button"
              onClick={onEndNavigation}
              className="h-10 px-4 rounded-xl bg-[#B42318] text-xs font-semibold text-white hover:brightness-95 cursor-pointer"
            >
              Exit
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
