import React, { useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  History,
  Settings,
  HelpCircle,
  ChevronRight,
  Trash2,
  Camera,
  Check,
  Database,
  Car,
  Compass,
  Sliders,
  Navigation,
} from 'lucide-react';
import { Iso3DAsset } from '../data/iconRegistry';
import type {
  AppearanceMode,
  AppSettingsState,
  Destination,
  RecentSearchEntry,
  TravelPreferencesState,
  UserProfile,
} from '../types';
import {
  ASSISTANCE_REQUIREMENTS,
  ROUTE_PREFERENCE_OPTIONS,
  TRAVELLING_WITH_OPTIONS,
  TRAVEL_PURPOSES,
  VEHICLE_TYPES,
} from '../data/preferences';
import { getDestinationById } from '../data/catalog';
import { storage } from '../data/storage';
import { formatBytes, formatRelativeAge } from '../utils/formatters';
import { GenderAvatar } from '../components/BrandAndIcons';

const PageHeader: React.FC<{ title: string; onBack: () => void }> = ({ title, onBack }) => (
  <header className="cr-premium-header text-white px-4 py-3 shrink-0">
    <div className="max-w-4xl mx-auto flex items-center gap-3">
      <button
        type="button"
        onClick={onBack}
        aria-label="Back"
        className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
      >
        <ArrowLeft className="w-5 h-5" />
      </button>
      <h1 className="font-display font-semibold text-lg truncate">{title}</h1>
    </div>
  </header>
);

/* ── Profile Screen (Screen 17) ── */
export const ProfileScreen: React.FC<{
  profile: UserProfile;
  savedCount: number;
  recentCount: number;
  onBack: () => void;
  onSaveProfile: (patch: Partial<UserProfile>) => void;
  onNavigate: (
    target:
      | 'SAVED_PLACES'
      | 'RECENT_SEARCHES'
      | 'TRAVEL_CONTEXT'
      | 'VEHICLE_PREFERENCES'
      | 'TRAVEL_PREFERENCES'
      | 'SETTINGS'
      | 'HELP_ABOUT'
  ) => void;
  onFeedback: (msg: string) => void;
}> = ({ profile, savedCount, recentCount, onBack, onSaveProfile, onNavigate, onFeedback }) => {
  const [name, setName] = useState(profile.displayName);
  const [avatarIdx, setAvatarIdx] = useState(profile.avatarColorIndex);

  const handlePhoto = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        onSaveProfile({ photoDataUrl: reader.result });
        onFeedback('Profile photo updated.');
      }
    };
    reader.readAsDataURL(file);
  };

  const menuItems = [
    { label: 'Saved Places', sub: `${savedCount} bookmarked`, icon: <Bookmark className="w-5 h-5" />, target: 'SAVED_PLACES' as const },
    { label: 'Recent Searches', sub: `${recentCount} entries`, icon: <History className="w-5 h-5" />, target: 'RECENT_SEARCHES' as const },
    { label: 'Travel Context', sub: 'Trip purpose, companions & assistance', icon: <Compass className="w-5 h-5" />, target: 'TRAVEL_CONTEXT' as const },
    { label: 'Vehicle Preferences', sub: 'Default transport mode', icon: <Car className="w-5 h-5" />, target: 'VEHICLE_PREFERENCES' as const },
    { label: 'Route Preferences', sub: 'Tolls, highways & road quality', icon: <Sliders className="w-5 h-5" />, target: 'TRAVEL_PREFERENCES' as const },
    { label: 'Settings', sub: 'Theme, map tiles & offline data', icon: <Settings className="w-5 h-5" />, target: 'SETTINGS' as const },
    { label: 'Help & About', sub: 'Data sources & Team ATS info', icon: <HelpCircle className="w-5 h-5" />, target: 'HELP_ABOUT' as const },
  ];

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <PageHeader title="Profile" onBack={onBack} />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-12 space-y-5">
          {/* Identity Card */}
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-5 border border-[#C9D8ED] dark:border-[#25364E] flex flex-col items-center text-center gap-4">
            <div className="relative">
              <GenderAvatar
                displayName={name}
                genderOverride={avatarIdx}
                photoDataUrl={profile.photoDataUrl}
                size={84}
              />
              <label className="absolute -bottom-1 -right-1 w-8 h-8 rounded-full bg-[#005BDB] text-white flex items-center justify-center shadow-md cursor-pointer">
                <Camera className="w-4 h-4" />
                <input type="file" accept="image/*" onChange={handlePhoto} className="hidden" />
              </label>
            </div>

            <div className="w-full max-w-sm space-y-2.5">
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Your display name"
                className="w-full h-11 px-3.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-sm text-center text-[#101C32] dark:text-white focus:outline-none focus:ring-2 focus:ring-[#005BDB]"
              />
              <div className="flex justify-center gap-2">
                {[
                  { idx: 0, label: 'Auto' },
                  { idx: 1, label: 'Male' },
                  { idx: 2, label: 'Female' },
                ].map((opt) => (
                  <button
                    key={opt.idx}
                    type="button"
                    onClick={() => setAvatarIdx(opt.idx)}
                    className={`px-3 py-1.5 rounded-lg text-xs font-semibold cursor-pointer ${
                      avatarIdx === opt.idx
                        ? 'bg-[#005BDB] text-white'
                        : 'bg-[#F5F8FC] dark:bg-[#1B293D] text-[#465873] dark:text-[#BDC1C6]'
                    }`}
                  >
                    {opt.label}
                  </button>
                ))}
              </div>
              <button
                type="button"
                onClick={() => {
                  onSaveProfile({ displayName: name.trim(), avatarColorIndex: avatarIdx });
                  onFeedback('Profile saved.');
                }}
                className="w-full h-10 rounded-xl bg-[#005BDB] text-white text-xs font-semibold hover:bg-[#092C64] cursor-pointer"
              >
                Save Profile
              </button>
            </div>
          </div>

          {/* Menu List */}
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E] overflow-hidden">
            {menuItems.map((item) => (
              <button
                key={item.target}
                type="button"
                onClick={() => onNavigate(item.target)}
                className="w-full px-4 py-3.5 flex items-center gap-3.5 text-left hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D] transition-colors cursor-pointer"
              >
                <span className="text-[#005BDB] dark:text-[#8AB4F8]">{item.icon}</span>
                <div className="min-w-0 flex-1">
                  <p className="font-semibold text-sm text-[#101C32] dark:text-white">{item.label}</p>
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">{item.sub}</p>
                </div>
                <ChevronRight className="w-4 h-4 text-[#7285A0]" />
              </button>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};

/* ── Saved Places (Screen 18) ── */
export const SavedPlacesScreen: React.FC<{
  savedIds: string[];
  onBack: () => void;
  onViewDetails: (id: string) => void;
  onPlanRoute: (dest: Destination) => void;
  onRemoveSaved: (id: string) => void;
  onBrowseExplore: () => void;
}> = ({ savedIds, onBack, onViewDetails, onPlanRoute, onRemoveSaved, onBrowseExplore }) => {
  const destinations = savedIds
    .map((id) => getDestinationById(id))
    .filter((d): d is Destination => Boolean(d));

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <PageHeader title="Saved Places" onBack={onBack} />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-12 space-y-3">
          {destinations.length === 0 ? (
            <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-8 border border-[#C9D8ED] dark:border-[#25364E] text-center space-y-3">
              <Iso3DAsset id="saved_favourite" size={120} className="mx-auto" />
              <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                No saved places yet
              </p>
              <button
                type="button"
                onClick={onBrowseExplore}
                className="px-5 py-2.5 rounded-xl bg-[#005BDB] text-white text-xs font-semibold cursor-pointer"
              >
                Explore India
              </button>
            </div>
          ) : (
            destinations.map((d) => (
              <div
                key={d.destinationId}
                className="bg-white dark:bg-[#131E2E] rounded-2xl p-3 border border-[#C9D8ED] dark:border-[#25364E] flex items-center gap-3.5"
              >
                <img
                  src={d.images[0]}
                  alt={d.destinationName}
                  className="w-24 aspect-[4/3] rounded-xl object-cover shrink-0"
                />
                <div className="min-w-0 flex-1">
                  <h3 className="font-semibold text-sm text-[#101C32] dark:text-white truncate">
                    {d.destinationName}
                  </h3>
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                    {d.city}, {d.state}
                  </p>
                  <div className="flex flex-wrap gap-2 mt-2">
                    <button
                      type="button"
                      onClick={() => onViewDetails(d.destinationId)}
                      className="px-3 py-1.5 rounded-lg bg-[#F5F8FC] dark:bg-[#1B293D] text-xs font-semibold text-[#101C32] dark:text-white cursor-pointer"
                    >
                      Details
                    </button>
                    <button
                      type="button"
                      onClick={() => onPlanRoute(d)}
                      className="px-3 py-1.5 rounded-lg bg-[#005BDB] text-xs font-semibold text-white cursor-pointer flex items-center gap-1"
                    >
                      <Navigation className="w-3 h-3" />
                      <span>Route</span>
                    </button>
                    <button
                      type="button"
                      onClick={() => onRemoveSaved(d.destinationId)}
                      className="p-1.5 rounded-lg text-[#B42318] hover:bg-[#FEE4E2] cursor-pointer"
                      aria-label="Remove"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                </div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};

/* ── Recent Searches (Screen 19) ── */
export const RecentSearchesScreen: React.FC<{
  entries: RecentSearchEntry[];
  onBack: () => void;
  onReuse: (entry: RecentSearchEntry) => void;
  onDelete: (id: string) => void;
  onClearAll: () => void;
}> = ({ entries, onBack, onReuse, onDelete, onClearAll }) => (
  <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
    <PageHeader title="Recent Searches" onBack={onBack} />
    <div className="flex-1 overflow-y-auto cr-scroll">
      <div className="max-w-4xl mx-auto p-4 pb-12 space-y-3">
        {entries.length > 0 && (
          <div className="flex justify-end">
            <button
              type="button"
              onClick={onClearAll}
              className="text-xs font-semibold text-[#B42318] hover:underline cursor-pointer"
            >
              Clear all history
            </button>
          </div>
        )}
        {entries.length === 0 ? (
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-8 border border-[#C9D8ED] dark:border-[#25364E] text-center space-y-2.5 text-sm text-[#465873] dark:text-[#BDC1C6]">
            <Iso3DAsset id="recent_searches" size={120} className="mx-auto" />
            <p className="font-semibold text-[#101C32] dark:text-white">
              No recent searches yet.
            </p>
          </div>
        ) : (
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
            {entries.map((entry) => (
              <div key={entry.entryId} className="px-4 py-3 flex items-center gap-3">
                <button
                  type="button"
                  onClick={() => onReuse(entry)}
                  className="flex-1 min-w-0 text-left cursor-pointer"
                >
                  <p className="text-sm font-semibold text-[#101C32] dark:text-white truncate">
                    {entry.primaryLabel}
                  </p>
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                    {entry.secondaryLabel} · {formatRelativeAge(entry.timestampMillis)}
                  </p>
                </button>
                <button
                  type="button"
                  onClick={() => onDelete(entry.entryId)}
                  aria-label="Delete"
                  className="p-2 text-[#B42318] hover:bg-[#FEE4E2] rounded-lg cursor-pointer"
                >
                  <Trash2 className="w-4 h-4" />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  </div>
);

/* ── Travel Context, Vehicle & Route Prefs (Screens 04, 20, 21) ── */
export const TravelPrefsScreen: React.FC<{
  mode: 'context' | 'vehicle' | 'route';
  prefs: TravelPreferencesState;
  onBack: () => void;
  onUpdate: (patch: Partial<TravelPreferencesState>) => void;
}> = ({ mode, prefs, onBack, onUpdate }) => {
  const title =
    mode === 'context'
      ? 'Travel Context'
      : mode === 'vehicle'
      ? 'Vehicle Preferences'
      : 'Route Preferences';

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <PageHeader title={title} onBack={onBack} />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-12 space-y-5">
          {mode === 'context' && (
            <>
              <section className="space-y-2.5">
                <h2 className="font-semibold text-sm text-[#101C32] dark:text-white">Trip Purpose</h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {TRAVEL_PURPOSES.map((p) => {
                    const active = prefs.selectedPurpose === p.id;
                    return (
                      <button
                        key={p.id}
                        type="button"
                        onClick={() =>
                          onUpdate({ selectedPurpose: active ? null : p.id })
                        }
                        className={`p-3 rounded-xl border text-xs font-semibold cursor-pointer ${
                          active
                            ? 'bg-[#005BDB] border-[#005BDB] text-white'
                            : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white'
                        }`}
                      >
                        {p.label}
                      </button>
                    );
                  })}
                </div>
              </section>

              <section className="space-y-2.5">
                <h2 className="font-semibold text-sm text-[#101C32] dark:text-white">Travelling With</h2>
                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {TRAVELLING_WITH_OPTIONS.map((t) => {
                    const active = prefs.travellingWith.includes(t.id);
                    return (
                      <button
                        key={t.id}
                        type="button"
                        onClick={() =>
                          onUpdate({
                            travellingWith: active
                              ? prefs.travellingWith.filter((x) => x !== t.id)
                              : [...prefs.travellingWith, t.id],
                          })
                        }
                        className={`p-3 rounded-xl border text-xs font-semibold cursor-pointer ${
                          active
                            ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] text-[#092C64] dark:text-white'
                            : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white'
                        }`}
                      >
                        {t.label}
                      </button>
                    );
                  })}
                </div>
              </section>

              <section className="space-y-2.5">
                <h2 className="font-semibold text-sm text-[#101C32] dark:text-white">Assistance Requirements</h2>
                <div className="space-y-2">
                  {ASSISTANCE_REQUIREMENTS.map((a) => {
                    const active = prefs.assistanceRequirements.includes(a.id);
                    return (
                      <button
                        key={a.id}
                        type="button"
                        onClick={() =>
                          onUpdate({
                            assistanceRequirements: active
                              ? prefs.assistanceRequirements.filter((x) => x !== a.id)
                              : [...prefs.assistanceRequirements, a.id],
                          })
                        }
                        className={`w-full p-3.5 rounded-2xl border text-left flex items-center justify-between gap-3 cursor-pointer ${
                          active
                            ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB]'
                            : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E]'
                        }`}
                      >
                        <div>
                          <p className="text-sm font-semibold text-[#101C32] dark:text-white">{a.label}</p>
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">{a.clarification}</p>
                        </div>
                        {active && <Check className="w-4 h-4 text-[#005BDB] shrink-0" />}
                      </button>
                    );
                  })}
                </div>
              </section>
            </>
          )}

          {mode === 'vehicle' && (
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              {VEHICLE_TYPES.map((v) => {
                const active = prefs.selectedVehicle === v.id;
                return (
                  <button
                    key={v.id}
                    type="button"
                    onClick={() => onUpdate({ selectedVehicle: v.id })}
                    className={`p-4 rounded-2xl border text-left cursor-pointer ${
                      active
                        ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB]'
                        : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E]'
                    }`}
                  >
                    <div className="flex items-center justify-between">
                      <span className="font-semibold text-sm text-[#101C32] dark:text-white">{v.label}</span>
                      {active && <Check className="w-4 h-4 text-[#005BDB]" />}
                    </div>
                    <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-1">{v.description}</p>
                  </button>
                );
              })}
            </div>
          )}

          {mode === 'route' && (
            <div className="space-y-2.5">
              {ROUTE_PREFERENCE_OPTIONS.map((r) => {
                const active = prefs.routePreferences.includes(r.id);
                return (
                  <button
                    key={r.id}
                    type="button"
                    onClick={() =>
                      onUpdate({
                        routePreferences: active
                          ? prefs.routePreferences.filter((x) => x !== r.id)
                          : [...prefs.routePreferences, r.id],
                      })
                    }
                    className={`w-full p-4 rounded-2xl border text-left flex items-center justify-between gap-3 cursor-pointer ${
                      active
                        ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB]'
                        : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E]'
                    }`}
                  >
                    <div>
                      <p className="text-sm font-semibold text-[#101C32] dark:text-white">{r.label}</p>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-0.5">{r.clarification}</p>
                    </div>
                    {active && <Check className="w-4 h-4 text-[#005BDB] shrink-0" />}
                  </button>
                );
              })}
            </div>
          )}

          <button
            type="button"
            onClick={onBack}
            className="w-full h-12 rounded-xl bg-[#005BDB] text-white text-sm font-semibold hover:bg-[#092C64] cursor-pointer"
          >
            Done
          </button>
        </div>
      </div>
    </div>
  );
};

/* ── Settings (Screen 22) ── */
export const SettingsScreen: React.FC<{
  settings: AppSettingsState;
  onBack: () => void;
  onUpdateSettings: (patch: Partial<AppSettingsState>) => void;
  onOpenOfflineData: () => void;
  onOpenHelpAbout: () => void;
}> = ({ settings, onBack, onUpdateSettings, onOpenOfflineData, onOpenHelpAbout }) => (
  <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
    <PageHeader title="Settings" onBack={onBack} />
    <div className="flex-1 overflow-y-auto cr-scroll">
      <div className="max-w-4xl mx-auto p-4 pb-12 space-y-5">
        <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-3">
          <h2 className="font-display font-semibold text-sm text-[#101C32] dark:text-white">
            Appearance
          </h2>
          <div className="grid grid-cols-3 gap-2">
            {(['light', 'dark', 'system'] as AppearanceMode[]).map((mode) => (
              <button
                key={mode}
                type="button"
                onClick={() => onUpdateSettings({ appearanceMode: mode })}
                className={`h-10 rounded-xl text-xs font-semibold capitalize cursor-pointer ${
                  settings.appearanceMode === mode
                    ? 'bg-[#005BDB] text-white'
                    : 'bg-[#F5F8FC] dark:bg-[#1B293D] text-[#101C32] dark:text-white border border-[#C9D8ED] dark:border-[#25364E]'
                }`}
              >
                {mode}
              </button>
            ))}
          </div>
        </section>

        <section className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
          <label className="px-4 py-3.5 flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <p className="text-sm font-semibold text-[#101C32] dark:text-white">
                Show OpenStreetMap Tiles
              </p>
              <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                Load live raster map tiles when online
              </p>
            </div>
            <input
              type="checkbox"
              checked={settings.showOsmTiles}
              onChange={(e) => onUpdateSettings({ showOsmTiles: e.target.checked })}
              className="w-5 h-5 accent-[#005BDB]"
            />
          </label>
          <label className="px-4 py-3.5 flex items-center justify-between gap-3 cursor-pointer">
            <div>
              <p className="text-sm font-semibold text-[#101C32] dark:text-white">
                Show Map Zoom Controls
              </p>
              <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                Display floating + / - buttons on the home map
              </p>
            </div>
            <input
              type="checkbox"
              checked={settings.showMapZoomControls}
              onChange={(e) => onUpdateSettings({ showMapZoomControls: e.target.checked })}
              className="w-5 h-5 accent-[#005BDB]"
            />
          </label>
        </section>

        <section className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
          <button
            type="button"
            onClick={onOpenOfflineData}
            className="w-full px-4 py-3.5 flex items-center gap-3 text-left cursor-pointer hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D]"
          >
            <Database className="w-5 h-5 text-[#005BDB] dark:text-[#8AB4F8]" />
            <span className="flex-1 text-sm font-semibold text-[#101C32] dark:text-white">
              Offline &amp; Data Management
            </span>
            <ChevronRight className="w-4 h-4 text-[#7285A0]" />
          </button>
          <button
            type="button"
            onClick={onOpenHelpAbout}
            className="w-full px-4 py-3.5 flex items-center gap-3 text-left cursor-pointer hover:bg-[#F5F8FC] dark:hover:bg-[#1B293D]"
          >
            <HelpCircle className="w-5 h-5 text-[#005BDB] dark:text-[#8AB4F8]" />
            <span className="flex-1 text-sm font-semibold text-[#101C32] dark:text-white">
              Help &amp; About
            </span>
            <ChevronRight className="w-4 h-4 text-[#7285A0]" />
          </button>
        </section>
      </div>
    </div>
  </div>
);

/* ── Offline & Data Management (Screen 23) ── */
export const OfflineDataScreen: React.FC<{
  onBack: () => void;
  onClearSaved: () => void;
  onClearRecent: () => void;
  onClearHazards: () => void;
  onClearCache: () => void;
  onFeedback: (msg: string) => void;
}> = ({ onBack, onClearSaved, onClearRecent, onClearHazards, onClearCache, onFeedback }) => {
  const [confirmKey, setConfirmKey] = useState<'saved' | 'recent' | 'hazards' | 'cache' | null>(null);
  const stats = storage.getStorageStats();

  const rows = [
    { key: 'saved' as const, label: 'Saved Places', bytes: stats.savedBytes, action: onClearSaved },
    { key: 'recent' as const, label: 'Recent Searches', bytes: stats.recentBytes, action: onClearRecent },
    { key: 'hazards' as const, label: 'Hazard Reports', bytes: stats.hazardBytes, action: onClearHazards },
    { key: 'cache' as const, label: 'Cached Route Data', bytes: stats.routeCacheBytes, action: onClearCache },
  ];

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <PageHeader title="Offline & Data Management" onBack={onBack} />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-12 space-y-4">
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex items-center justify-between">
            <span className="text-sm font-semibold text-[#101C32] dark:text-white">
              Total Browser Storage Used
            </span>
            <span className="font-mono text-sm font-bold text-[#005BDB] dark:text-[#8AB4F8] tabular-nums">
              {formatBytes(stats.totalBytes)}
            </span>
          </div>

          <div className="bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E] divide-y divide-[#E8F0FA] dark:divide-[#25364E]">
            {rows.map((r) => (
              <div key={r.key} className="px-4 py-3.5 flex items-center justify-between gap-3">
                <div>
                  <p className="text-sm font-semibold text-[#101C32] dark:text-white">{r.label}</p>
                  <p className="text-xs text-[#465873] dark:text-[#BDC1C6] tabular-nums">
                    {formatBytes(r.bytes)}
                  </p>
                </div>
                {confirmKey === r.key ? (
                  <div className="flex items-center gap-2">
                    <button
                      type="button"
                      onClick={() => setConfirmKey(null)}
                      className="px-3 py-1.5 rounded-lg bg-[#F5F8FC] dark:bg-[#1B293D] text-xs font-semibold cursor-pointer"
                    >
                      Cancel
                    </button>
                    <button
                      type="button"
                      onClick={() => {
                        r.action();
                        setConfirmKey(null);
                        onFeedback(`${r.label} cleared.`);
                      }}
                      className="px-3 py-1.5 rounded-lg bg-[#B42318] text-white text-xs font-semibold cursor-pointer"
                    >
                      Confirm
                    </button>
                  </div>
                ) : (
                  <button
                    type="button"
                    onClick={() => setConfirmKey(r.key)}
                    className="px-3 py-1.5 rounded-lg text-xs font-semibold text-[#B42318] hover:bg-[#FEE4E2] dark:hover:bg-[#3D1A18] cursor-pointer"
                  >
                    Clear
                  </button>
                )}
              </div>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
};

/* ── Help & About (Screen 24) ── */
export const HelpAboutScreen: React.FC<{ onBack: () => void }> = ({ onBack }) => (
  <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
    <PageHeader title="Help & About" onBack={onBack} />
    <div className="flex-1 overflow-y-auto cr-scroll">
      <div className="max-w-4xl mx-auto p-4 pb-12 space-y-5">
        <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-6 border border-[#C9D8ED] dark:border-[#25364E] flex flex-col items-center text-center gap-2">
          <img
            src="/assets/ic_contextroute_logo.png"
            alt="ContextRoute AI"
            className="w-20 h-20 object-contain"
          />
          <h2 className="font-display font-bold text-xl text-[#092C64] dark:text-white">
            ContextRoute <span className="text-[#005BDB] dark:text-[#8AB4F8]">AI</span>
          </h2>
          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] max-w-md">
            Context-aware intelligent route recommendation and India travel discovery application.
            Built with OpenStreetMap, Photon geocoding, Overpass POI lookup, and OSRM routing.
          </p>
          <p className="text-[11px] font-semibold text-[#7285A0] pt-1">Made by Team ATS</p>
        </div>

        <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2 text-xs text-[#465873] dark:text-[#BDC1C6]">
          <h3 className="font-semibold text-sm text-[#101C32] dark:text-white">
            Data Sources &amp; Privacy
          </h3>
          <p>
            Map tiles &copy; OpenStreetMap contributors. Place search uses Photon OpenStreetMap and
            reverse geocoding uses Nominatim. Nearby facility queries use Overpass API when online.
          </p>
          <p>
            Saved places, search history, travel preferences, profile details, and submitted hazard
            reports are stored locally in your browser. Explore catalog entries, nearby fallback
            items, and emergency directory listings are local demo datasets whose operating hours
            are not verified.
          </p>
        </section>
      </div>
    </div>
  </div>
);
