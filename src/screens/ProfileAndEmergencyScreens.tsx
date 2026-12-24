import { useMemo, useState } from 'react';
import {
  ChevronRight,
  Copy,
  Navigation,
  Phone,
  Share2,
  Trash2,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import { EMERGENCY_FACILITIES, MANUAL_CITIES } from '../data/nearbyEmergencyData';
import { getDestinationById, getDestinationCityState } from '../data/exploreData';
import {
  AppearanceMode,
  ASSISTANCE_OPTIONS,
  EMERGENCY_FACILITY_TYPES,
  EmergencyFacilityType,
  ROUTE_PREFERENCES,
  TRAVELLING_WITH_OPTIONS,
  TRAVEL_PURPOSES,
  VEHICLE_TYPES,
} from '../types/models';
import {
  ASSISTANCE_ICON_MAP,
  EMERGENCY_TYPE_ICON_MAP,
  PREF_ROUTE_ICON_MAP,
  PREF_VEHICLE_ICON_MAP,
  PRESERVED_BRAND_ASSETS,
  PremiumIconKey,
  TRAVELLING_WITH_ICON_MAP,
  TRAVEL_PURPOSE_ICON_MAP,
} from '../assets/premiumAssets';
import { GenderAvatar, getEffectiveGender, SafeImage } from '../components/Common';
import {
  OptionRow,
  PrimaryButton,
  ScreenHeader,
  SecondaryButton,
  SegmentedTabs,
  SurfaceCard,
} from '../components/DesignSystem';
import {
  PremiumIllustration,
  PremiumIsometricIcon,
  PremiumStatePanel,
} from '../components/PremiumIcons';
import { computePlusCode, distanceInKm, formatBytes, formatRelativeAge } from '../lib/formatters';

function ToggleSwitch({
  checked,
  onChange,
  label,
  description,
}: {
  checked: boolean;
  onChange: (next: boolean) => void;
  label: string;
  description: string;
}) {
  return (
    <div className="flex items-center justify-between gap-4 py-1">
      <div className="min-w-0">
        <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">{label}</p>
        <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative w-12 h-7 rounded-full transition-colors shrink-0 cursor-pointer ${
          checked ? 'bg-[#1a73e8] dark:bg-[#8ab4f8]' : 'bg-[#cfd8e3] dark:bg-[#2c3d54]'
        }`}
      >
        <span
          className={`absolute top-1 left-1 w-5 h-5 rounded-full bg-white dark:bg-[#0b121c] shadow-sm transition-transform ${
            checked ? 'translate-x-5' : 'translate-x-0'
          }`}
        />
      </button>
    </div>
  );
}

export function EmergencyAssistanceScreen() {
  const {
    popHome,
    pushHome,
    userGpsLocation,
    profile,
    updateProfile,
    showToast,
  } = useApp();
  const [editing, setEditing] = useState(false);
  const [name, setName] = useState(profile.emergencyContactName);
  const [phone, setPhone] = useState(profile.emergencyContactPhone);

  const plusCode = userGpsLocation
    ? computePlusCode(userGpsLocation.latitude, userGpsLocation.longitude)
    : null;

  const copyLocation = () => {
    if (!userGpsLocation) {
      showToast('GPS location is currently unavailable');
      return;
    }
    const text = `EMERGENCY LOCATION: ${userGpsLocation.latitude.toFixed(5)}, ${userGpsLocation.longitude.toFixed(5)} (Plus Code: ${plusCode})`;
    navigator.clipboard?.writeText(text).then(() => showToast('Location copied'));
  };

  const shareLocation = () => {
    const text = userGpsLocation
      ? `EMERGENCY LOCATION: ${userGpsLocation.latitude.toFixed(5)}, ${userGpsLocation.longitude.toFixed(5)} · https://maps.google.com/?q=${userGpsLocation.latitude},${userGpsLocation.longitude}`
      : 'EMERGENCY ASSISTANCE REQUEST: GPS location unavailable.';
    if (navigator.share) {
      navigator.share({ title: 'Emergency Location', text }).catch(() => {});
    } else {
      navigator.clipboard?.writeText(text).then(() => showToast('Copied emergency link'));
    }
  };

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Emergency Assistance"
        subtitle="Rapid India helpline access & location sharing"
        onBack={popHome}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
          <div className="rounded-3xl bg-[#c62828] text-white p-5 sm:p-6 flex flex-col gap-4 cr-shadow-sm">
            <div className="flex items-center gap-4">
              <PremiumIllustration
                asset="emergencyAssist"
                alt="Emergency Roadside Assistance"
                containerClassName="w-24 h-24 shrink-0 border-white/30 bg-white cr-shadow-sm"
              />
              <div className="flex-1 min-w-0">
                <h2 className="text-xl font-bold font-display leading-tight">
                  National Emergency Helpline
                </h2>
                <p className="text-sm text-white/90 mt-1 leading-relaxed">
                  For Police, Ambulance, or Fire emergencies anywhere in India, call 112.
                </p>
              </div>
            </div>
            <a
              href="tel:112"
              className="h-12 rounded-xl bg-white text-[#c62828] font-bold text-base flex items-center justify-center gap-2 hover:bg-white/95 cr-press"
            >
              <Phone className="w-5 h-5" /> Call 112 Now
            </a>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
            <SurfaceCard padding="p-5" className="flex flex-col gap-3">
              <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                Your Current Coordinates
              </h3>
              <p className="text-xs text-[#566070] dark:text-[#aeb8c7] tabular-nums leading-relaxed">
                {userGpsLocation
                  ? `${userGpsLocation.latitude.toFixed(5)}, ${userGpsLocation.longitude.toFixed(5)} · Plus Code: ${plusCode}`
                  : 'GPS location not acquired yet. Grant location permission in your browser.'}
              </p>
              <div className="flex gap-2.5 mt-auto">
                <SecondaryButton onClick={copyLocation} className="flex-1 h-10 text-xs">
                  <Copy className="w-4 h-4" /> Copy
                </SecondaryButton>
                <PrimaryButton onClick={shareLocation} className="flex-1 h-10 text-xs">
                  <Share2 className="w-4 h-4" /> Share
                </PrimaryButton>
              </div>
            </SurfaceCard>

            <SurfaceCard padding="p-5" className="flex flex-col gap-3">
              <div className="flex items-center justify-between">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Personal Emergency Contact
                </h3>
                <button
                  type="button"
                  onClick={() => setEditing((v) => !v)}
                  className="text-xs font-semibold text-[#1a73e8] dark:text-[#8ab4f8] cursor-pointer"
                >
                  {editing ? 'Cancel' : 'Edit'}
                </button>
              </div>
              {editing ? (
                <div className="flex flex-col gap-2">
                  <input
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    placeholder="Contact name"
                    className="h-10 px-3 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm"
                  />
                  <input
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    placeholder="Phone number"
                    className="h-10 px-3 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm"
                  />
                  <PrimaryButton
                    onClick={() => {
                      updateProfile({
                        ...profile,
                        emergencyContactName: name,
                        emergencyContactPhone: phone,
                      });
                      setEditing(false);
                      showToast('Emergency contact saved');
                    }}
                    className="h-10 text-xs"
                  >
                    Save Contact
                  </PrimaryButton>
                </div>
              ) : profile.emergencyContactPhone ? (
                <div className="flex items-center justify-between gap-2 mt-auto">
                  <div className="min-w-0">
                    <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb] truncate">
                      {profile.emergencyContactName || 'Trusted Contact'}
                    </p>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7] tabular-nums">
                      {profile.emergencyContactPhone}
                    </p>
                  </div>
                  <a
                    href={`tel:${profile.emergencyContactPhone}`}
                    className="px-4 h-10 rounded-xl bg-[#e8f0fe] dark:bg-[#1a73e8]/22 text-[#0b3b8c] dark:text-[#dce8ff] text-xs font-semibold flex items-center gap-1.5 shrink-0"
                  >
                    <Phone className="w-3.5 h-3.5" /> Call
                  </a>
                </div>
              ) : (
                <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-auto">
                  No personal emergency contact saved yet.
                </p>
              )}
            </SurfaceCard>
          </div>

          <OptionRow
            icon="emg_hospitals"
            title="Nearby Emergency Facilities"
            description="Hospitals, trauma centers, police stations, and emergency desks"
            trailing="chevron"
            onClick={() => pushHome({ screen: 'nearby_emergency' })}
          />
        </div>
      </div>
    </div>
  );
}

export function NearbyEmergencyFacilitiesScreen() {
  const { popHome, userGpsLocation, planRouteToEmergencyFacility } = useApp();
  const [typeFilter, setTypeFilter] = useState<EmergencyFacilityType | 'ALL'>('ALL');
  const [cityId, setCityId] = useState('city_delhi');

  const city = MANUAL_CITIES.find((c) => c.id === cityId) ?? MANUAL_CITIES[0];
  const refPt = userGpsLocation ?? { latitude: city.latitude, longitude: city.longitude };

  const facilities = useMemo(() => {
    return EMERGENCY_FACILITIES.filter((f) => typeFilter === 'ALL' || f.type === typeFilter)
      .map((f) => ({
        f,
        dist: distanceInKm(refPt.latitude, refPt.longitude, f.latitude, f.longitude),
      }))
      .sort((a, b) => a.dist - b.dist);
  }, [typeFilter, refPt.latitude, refPt.longitude]);

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Nearby Emergency Facilities"
        subtitle={userGpsLocation ? 'Sorted by distance from GPS' : `Near ${city.cityName}`}
        onBack={popHome}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
          {!userGpsLocation && (
            <select
              value={cityId}
              onChange={(e) => setCityId(e.target.value)}
              className="h-11 max-w-xs rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-white dark:bg-[#111b29] px-3 text-sm font-medium"
            >
              {MANUAL_CITIES.map((c) => (
                <option key={c.id} value={c.id}>
                  Reference city: {c.cityName}, {c.state}
                </option>
              ))}
            </select>
          )}

          <div className="flex gap-2 overflow-x-auto pb-1 cr-scroll">
            <button
              type="button"
              onClick={() => setTypeFilter('ALL')}
              className={`min-h-[38px] px-4 rounded-xl text-xs font-semibold border whitespace-nowrap cr-press cursor-pointer ${
                typeFilter === 'ALL'
                  ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                  : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] text-[#566070] dark:text-[#aeb8c7]'
              }`}
            >
              All
            </button>
            {EMERGENCY_FACILITY_TYPES.map((t) => (
              <button
                key={t.id}
                type="button"
                onClick={() => setTypeFilter(t.id)}
                className={`min-h-[38px] px-4 rounded-xl text-xs font-semibold border whitespace-nowrap cr-press cursor-pointer ${
                  typeFilter === t.id
                    ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                    : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] text-[#566070] dark:text-[#aeb8c7]'
                }`}
              >
                {t.label}
              </button>
            ))}
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
            {facilities.map(({ f, dist }) => (
              <SurfaceCard key={f.facilityId} className="flex flex-col gap-3">
                <div className="flex items-start gap-3">
                  <div className="rounded-xl p-1 bg-[#f4f7fc] dark:bg-[#162233] shrink-0">
                    <PremiumIsometricIcon icon={EMERGENCY_TYPE_ICON_MAP[f.type]} size={36} />
                  </div>
                  <div className="min-w-0 flex-1">
                    <p className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                      {f.name}
                    </p>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">
                      {f.address}, {f.city} · <span className="tabular-nums">{dist.toFixed(1)} km</span>
                    </p>
                    {f.operatingHoursNote && (
                      <p className="text-xs text-[#737e8f] dark:text-[#8a96a8] mt-1">
                        {f.operatingHoursNote}
                      </p>
                    )}
                  </div>
                </div>
                <div className="flex flex-wrap gap-2 mt-auto">
                  <PrimaryButton
                    onClick={() => planRouteToEmergencyFacility(f)}
                    className="h-10 px-4 text-xs"
                  >
                    <Navigation className="w-3.5 h-3.5" /> Directions
                  </PrimaryButton>
                  {f.phoneNumber && (
                    <a
                      href={`tel:${f.phoneNumber}`}
                      className="h-10 px-4 rounded-xl border border-[#fecaca] dark:border-[#7f1d1d] bg-[#fef2f2] dark:bg-[#d32f2f]/15 text-[#c62828] dark:text-[#f87171] text-xs font-semibold flex items-center gap-1.5"
                    >
                      <Phone className="w-3.5 h-3.5" /> Call {f.phoneNumber}
                    </a>
                  )}
                </div>
              </SurfaceCard>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function ProfileScreen() {
  const {
    popHome,
    pushHome,
    profile,
    updateProfile,
    savedDestIds,
    recentSearches,
    showToast,
  } = useApp();
  const [name, setName] = useState(profile.displayName);
  const [genderIdx, setGenderIdx] = useState(profile.avatarColorIndex);

  const navRows: { icon: PremiumIconKey; label: string; sub: string; onClick: () => void }[] = [
    {
      icon: 'prof_saved',
      label: 'Saved Places',
      sub: `${savedDestIds.length} saved`,
      onClick: () => pushHome({ screen: 'saved_places' }),
    },
    {
      icon: 'prof_recent',
      label: 'Recent Searches',
      sub: `${recentSearches.length} items`,
      onClick: () => pushHome({ screen: 'recent_searches' }),
    },
    {
      icon: 'prof_context',
      label: 'Travel Context',
      sub: 'Purpose & companions',
      onClick: () => pushHome({ screen: 'travel_context' }),
    },
    {
      icon: 'prof_vehicle',
      label: 'Vehicle & Route Preferences',
      sub: 'Customize defaults',
      onClick: () => pushHome({ screen: 'vehicle_prefs' }),
    },
    {
      icon: 'prof_emergency',
      label: 'Emergency Assistance',
      sub: 'Helpline 112 & contacts',
      onClick: () => pushHome({ screen: 'emergency_assistance' }),
    },
    {
      icon: 'prof_settings',
      label: 'Settings',
      sub: 'Appearance & map display',
      onClick: () => pushHome({ screen: 'settings' }),
    },
    {
      icon: 'prof_offline',
      label: 'Offline & Data Management',
      sub: 'Local browser storage',
      onClick: () => pushHome({ screen: 'offline_data' }),
    },
    {
      icon: 'prof_help',
      label: 'Help & About',
      sub: 'ContextRoute AI · Team ATS',
      onClick: () => pushHome({ screen: 'help_about' }),
    },
  ];

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Profile & Preferences"
        subtitle="Manage your traveler profile, defaults, and saved places"
        onBack={popHome}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 sm:p-6 flex flex-col gap-5">
          <SurfaceCard padding="p-5" className="flex flex-col gap-4">
            <div className="flex flex-col sm:flex-row sm:items-center gap-4">
              <GenderAvatar
                gender={getEffectiveGender(name, genderIdx)}
                className="w-[72px] h-[72px] rounded-full shrink-0 cr-shadow-sm"
              />
              <div className="flex-1 min-w-0 flex flex-col gap-2.5">
                <input
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Enter your display name"
                  className="w-full h-11 px-3.5 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm font-medium focus:bg-white dark:focus:bg-[#111b29]"
                />
                <div className="max-w-xs">
                  <SegmentedTabs
                    value={String(genderIdx)}
                    onChange={(v) => setGenderIdx(Number(v))}
                    options={[
                      { id: '0', label: 'Auto' },
                      { id: '1', label: 'Male' },
                      { id: '2', label: 'Female' },
                    ]}
                  />
                </div>
              </div>
            </div>
            <div className="flex justify-end">
              <PrimaryButton
                onClick={() => {
                  updateProfile({
                    ...profile,
                    displayName: name.trim(),
                    avatarColorIndex: genderIdx,
                  });
                  showToast('Profile saved');
                }}
                className="h-10 px-5 text-xs w-full sm:w-auto"
              >
                Save Profile
              </PrimaryButton>
            </div>
          </SurfaceCard>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-2.5">
            {navRows.map((row) => (
              <OptionRow
                key={row.label}
                icon={row.icon}
                title={row.label}
                description={row.sub}
                trailing="chevron"
                iconSize={34}
                onClick={row.onClick}
              />
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function SavedPlacesScreen() {
  const {
    popHome,
    savedDestIds,
    toggleSavedDestination,
    openDestinationDetails,
    planRouteToDestination,
    setActiveTab,
  } = useApp();
  const saved = savedDestIds
    .map((id) => getDestinationById(id))
    .filter((d): d is NonNullable<typeof d> => Boolean(d));

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Saved Places"
        subtitle={`${saved.length} destination${saved.length === 1 ? '' : 's'} saved locally`}
        onBack={popHome}
      />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 sm:p-6">
          {saved.length === 0 ? (
            <div className="max-w-lg mx-auto">
              <PremiumStatePanel
                icon="state_empty_saved"
                title="No Saved Places Yet"
                description="Bookmark temples, hill stations, forts, and weekend getaways across India for quick route planning."
                actionLabel="Browse Explore"
                onAction={() => setActiveTab('EXPLORE')}
              />
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              {saved.map((dest) => (
                <SurfaceCard key={dest.destinationId} padding="p-3" className="flex gap-3 items-center">
                  <SafeImage
                    src={dest.images[0]}
                    alt={dest.destinationName}
                    className="w-20 h-20 rounded-xl object-cover shrink-0"
                  />
                  <div className="flex-1 min-w-0">
                    <p className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] truncate">
                      {dest.destinationName}
                    </p>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                      {getDestinationCityState(dest)}
                    </p>
                    <div className="flex gap-2 mt-2">
                      <PrimaryButton
                        onClick={() => planRouteToDestination(dest)}
                        className="h-8 px-3 text-xs rounded-lg"
                      >
                        Plan Route
                      </PrimaryButton>
                      <SecondaryButton
                        onClick={() => openDestinationDetails(dest.destinationId)}
                        className="h-8 px-3 text-xs rounded-lg"
                      >
                        Details
                      </SecondaryButton>
                    </div>
                  </div>
                  <button
                    type="button"
                    onClick={() => toggleSavedDestination(dest.destinationId)}
                    aria-label="Remove saved place"
                    className="w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#fef2f2] hover:text-[#d32f2f] cursor-pointer shrink-0"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </SurfaceCard>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}

export function RecentSearchesScreen() {
  const { popHome, recentSearches, reuseRecentSearch, removeRecentSearch, clearRecentSearches } =
    useApp();

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Recent Searches"
        subtitle={`${recentSearches.length} item${recentSearches.length === 1 ? '' : 's'}`}
        onBack={popHome}
        rightSlot={
          recentSearches.length > 0 ? (
            <button
              type="button"
              onClick={clearRecentSearches}
              className="text-xs font-semibold text-[#d32f2f] dark:text-[#f87171] px-3 min-h-[36px] hover:underline cursor-pointer"
            >
              Clear All
            </button>
          ) : undefined
        }
      />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-3xl mx-auto p-4 sm:p-6 flex flex-col gap-2.5">
          {recentSearches.length === 0 ? (
            <PremiumStatePanel
              icon="state_empty_search"
              title="No Recent Searches"
              description="Your searched starting points, destinations, and planned route pairs will appear here."
            />
          ) : (
            <SurfaceCard padding="p-0" className="divide-y divide-[#edf2f9] dark:divide-[#1f2e42] overflow-hidden">
              {recentSearches.map((e) => (
                <div key={e.entryId} className="px-4 py-3 flex items-center gap-3">
                  <button
                    type="button"
                    onClick={() => reuseRecentSearch(e)}
                    className="flex-1 text-left min-w-0 cursor-pointer flex items-center gap-3"
                  >
                    <PremiumIsometricIcon icon="prof_recent" size={30} />
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb] truncate">
                        {e.primaryLabel}
                      </p>
                      <p className="text-xs text-[#566070] dark:text-[#aeb8c7] truncate">
                        {e.secondaryLabel} · {formatRelativeAge(e.timestampMillis)}
                      </p>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => removeRecentSearch(e.entryId)}
                    aria-label="Delete search"
                    className="w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#fef2f2] hover:text-[#d32f2f] cursor-pointer shrink-0"
                  >
                    <Trash2 className="w-4 h-4" />
                  </button>
                </div>
              ))}
            </SurfaceCard>
          )}
        </div>
      </div>
    </div>
  );
}

export function SettingsScreen() {
  const { popHome, pushHome, settings, updateSettings } = useApp();

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Settings"
        subtitle="Appearance and interactive map display preferences"
        onBack={popHome}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-3xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
          <SurfaceCard padding="p-5" className="flex flex-col gap-3">
            <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              Appearance
            </h3>
            <SegmentedTabs
              value={settings.appearanceMode}
              onChange={(mode: AppearanceMode) =>
                updateSettings({ ...settings, appearanceMode: mode })
              }
              options={[
                { id: 'system', label: 'System' },
                { id: 'light', label: 'Light' },
                { id: 'dark', label: 'Dark' },
              ]}
            />
          </SurfaceCard>

          <SurfaceCard padding="p-5" className="flex flex-col gap-4 divide-y divide-[#edf2f9] dark:divide-[#1f2e42]">
            <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              Map Display
            </h3>
            <div className="pt-3">
              <ToggleSwitch
                checked={settings.showOsmTiles}
                onChange={(showOsmTiles) => updateSettings({ ...settings, showOsmTiles })}
                label="OpenStreetMap raster tiles"
                description="Display live OSM map tiles when online."
              />
            </div>
            <div className="pt-3">
              <ToggleSwitch
                checked={settings.showMapZoomControls}
                onChange={(showMapZoomControls) =>
                  updateSettings({ ...settings, showMapZoomControls })
                }
                label="On-screen zoom buttons"
                description="Show + and − zoom controls on the Home map."
              />
            </div>
          </SurfaceCard>

          <SurfaceCard padding="p-0" className="divide-y divide-[#edf2f9] dark:divide-[#1f2e42] overflow-hidden">
            {[
              { label: 'Offline & Data Management', onClick: () => pushHome({ screen: 'offline_data' }) },
              { label: 'Help & About', onClick: () => pushHome({ screen: 'help_about' }) },
            ].map((row) => (
              <button
                key={row.label}
                type="button"
                onClick={row.onClick}
                className="w-full px-5 py-4 flex items-center justify-between hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cursor-pointer"
              >
                <span className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                  {row.label}
                </span>
                <ChevronRight className="w-4 h-4 text-[#737e8f]" />
              </button>
            ))}
          </SurfaceCard>
        </div>
      </div>
    </div>
  );
}

export function OfflineDataScreen() {
  const {
    popHome,
    savedDestIds,
    recentSearches,
    hazards,
    storageBytes,
    clearSavedDestinations,
    clearRecentSearches,
    clearHazardReports,
  } = useApp();

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Offline & Data Management"
        subtitle="Inspect and clear locally saved browser records"
        onBack={popHome}
      />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-3xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
          <SurfaceCard padding="p-5" className="flex items-center gap-4 bg-[#f4f7fc] dark:bg-[#162233]">
            <PremiumIsometricIcon icon="prof_offline" size={48} />
            <div>
              <p className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                Browser Storage Used
              </p>
              <p className="text-3xl font-bold text-[#1a73e8] dark:text-[#8ab4f8] tabular-nums font-display mt-0.5">
                {formatBytes(storageBytes)}
              </p>
            </div>
          </SurfaceCard>

          <div className="flex flex-col gap-2.5">
            {[
              { label: 'Saved Places', count: savedDestIds.length, action: clearSavedDestinations },
              { label: 'Recent Searches', count: recentSearches.length, action: clearRecentSearches },
              { label: 'Hazard Reports', count: hazards.length, action: clearHazardReports },
            ].map((item) => (
              <SurfaceCard key={item.label} className="flex items-center justify-between gap-3">
                <div>
                  <p className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                    {item.label}
                  </p>
                  <p className="text-xs text-[#566070] dark:text-[#aeb8c7] tabular-nums">
                    {item.count} record{item.count === 1 ? '' : 's'} stored locally
                  </p>
                </div>
                <button
                  type="button"
                  disabled={item.count === 0}
                  onClick={item.action}
                  className="px-4 h-9 rounded-xl border border-[#fecaca] dark:border-[#7f1d1d] text-[#c62828] dark:text-[#f87171] hover:bg-[#fef2f2] dark:hover:bg-[#d32f2f]/15 disabled:opacity-40 text-xs font-semibold cursor-pointer"
                >
                  Clear
                </button>
              </SurfaceCard>
            ))}
          </div>
        </div>
      </div>
    </div>
  );
}

export function TravelPreferencesScreens({ mode }: { mode: 'context' | 'vehicle' | 'route' }) {
  const { popHome, travelPrefs, updateTravelPrefs } = useApp();

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title={
          mode === 'context'
            ? 'Travel Context'
            : mode === 'vehicle'
            ? 'Vehicle Preferences'
            : 'Route Preferences'
        }
        subtitle="Set default preferences used during route recommendations"
        onBack={popHome}
      />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 sm:p-6 flex flex-col gap-6">
          {mode === 'context' && (
            <>
              <section className="flex flex-col gap-2.5">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Purpose
                </h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                  {TRAVEL_PURPOSES.map((p) => {
                    const active = travelPrefs.selectedPurpose === p.id;
                    return (
                      <OptionRow
                        key={p.id}
                        icon={TRAVEL_PURPOSE_ICON_MAP[p.id]}
                        title={p.label}
                        selected={active}
                        trailing="check"
                        iconSize={32}
                        onClick={() =>
                          updateTravelPrefs((prev) => ({
                            ...prev,
                            selectedPurpose: prev.selectedPurpose === p.id ? null : p.id,
                          }))
                        }
                      />
                    );
                  })}
                </div>
              </section>
              <section className="flex flex-col gap-2.5">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Travelling With
                </h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                  {TRAVELLING_WITH_OPTIONS.map((w) => {
                    const active = travelPrefs.travellingWith.includes(w.id);
                    return (
                      <OptionRow
                        key={w.id}
                        icon={TRAVELLING_WITH_ICON_MAP[w.id]}
                        title={w.label}
                        selected={active}
                        trailing="check"
                        iconSize={32}
                        onClick={() =>
                          updateTravelPrefs((prev) => ({
                            ...prev,
                            travellingWith: active
                              ? prev.travellingWith.filter((x) => x !== w.id)
                              : [...prev.travellingWith, w.id],
                          }))
                        }
                      />
                    );
                  })}
                </div>
              </section>
              <section className="flex flex-col gap-2.5">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Assistance Requirements
                </h3>
                <div className="flex flex-col gap-2.5">
                  {ASSISTANCE_OPTIONS.map((a) => {
                    const active = travelPrefs.assistanceRequirements.includes(a.id);
                    return (
                      <OptionRow
                        key={a.id}
                        icon={ASSISTANCE_ICON_MAP[a.id]}
                        title={a.label}
                        description={a.clarification}
                        selected={active}
                        trailing="check"
                        iconSize={36}
                        onClick={() =>
                          updateTravelPrefs((prev) => ({
                            ...prev,
                            assistanceRequirements: active
                              ? prev.assistanceRequirements.filter((x) => x !== a.id)
                              : [...prev.assistanceRequirements, a.id],
                          }))
                        }
                      />
                    );
                  })}
                </div>
              </section>
            </>
          )}

          {mode !== 'context' && (
            <>
              <section className="flex flex-col gap-2.5">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Preferred Vehicle
                </h3>
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2.5">
                  {VEHICLE_TYPES.map((v) => {
                    const active = travelPrefs.selectedVehicle === v.id;
                    return (
                      <OptionRow
                        key={v.id}
                        icon={PREF_VEHICLE_ICON_MAP[v.id]}
                        title={v.label}
                        selected={active}
                        trailing="check"
                        iconSize={34}
                        onClick={() =>
                          updateTravelPrefs((prev) => ({
                            ...prev,
                            selectedVehicle: prev.selectedVehicle === v.id ? null : v.id,
                          }))
                        }
                      />
                    );
                  })}
                </div>
              </section>
              <section className="flex flex-col gap-2.5">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Route Preferences
                </h3>
                <div className="flex flex-col gap-2.5">
                  {ROUTE_PREFERENCES.map((r) => {
                    const active = travelPrefs.routePreferences.includes(r.id);
                    return (
                      <OptionRow
                        key={r.id}
                        icon={PREF_ROUTE_ICON_MAP[r.id]}
                        title={r.label}
                        description={r.clarification}
                        selected={active}
                        trailing="check"
                        iconSize={36}
                        onClick={() =>
                          updateTravelPrefs((prev) => ({
                            ...prev,
                            routePreferences: active
                              ? prev.routePreferences.filter((x) => x !== r.id)
                              : [...prev.routePreferences, r.id],
                          }))
                        }
                      />
                    );
                  })}
                </div>
              </section>
            </>
          )}
        </div>
      </div>
    </div>
  );
}

export function HelpAboutScreen() {
  const { popHome } = useApp();
  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader title="Help & About" onBack={popHome} />
      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-2xl mx-auto p-6 flex flex-col items-center text-center gap-5">
          <img
            src={PRESERVED_BRAND_ASSETS.splashLogo}
            alt="ContextRoute AI"
            className="w-28 h-28 object-contain"
          />
          <div>
            <h2 className="text-3xl font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              ContextRoute <span className="text-[#1a73e8] dark:text-[#8ab4f8]">AI</span>
            </h2>
            <p className="text-sm text-[#566070] dark:text-[#aeb8c7] mt-1.5 max-w-md">
              Context-aware intelligent route recommendation and India travel discovery application.
            </p>
          </div>
          <SurfaceCard padding="p-5" className="w-full text-left text-xs text-[#566070] dark:text-[#aeb8c7] flex flex-col gap-3 leading-relaxed">
            <p>
              <strong className="text-[#0f1e36] dark:text-[#f3f6fb]">Maps &amp; Routing:</strong>{' '}
              Powered by OpenStreetMap, Photon geocoding, Overpass POIs, and OSRM routing with offline fallback estimation.
            </p>
            <p>
              <strong className="text-[#0f1e36] dark:text-[#f3f6fb]">Local Data:</strong>{' '}
              Saved destinations, recent searches, preferences, and hazard reports are persisted locally in your browser.
            </p>
            <p>
              <strong className="text-[#0f1e36] dark:text-[#f3f6fb]">Made by Team ATS</strong>
            </p>
          </SurfaceCard>
        </div>
      </div>
    </div>
  );
}
