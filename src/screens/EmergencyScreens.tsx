import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Copy,
  Hospital,
  MapPin,
  Navigation,
  Phone,
  Share2,
  UserPlus,
  Users,
} from 'lucide-react';
import type { EmergencyFacility, EmergencyFacilityType, GeoPoint, UserProfile } from '../types';
import { EMERGENCY_FACILITIES, MANUAL_CITIES } from '../data/catalog';
import { distanceInKm, formatDistanceKm } from '../utils/formatters';
import {
  IsoHospitalBuilding,
} from '../components/IsometricIllustrations';
import { Iso3DAsset } from '../data/iconRegistry';

const TYPE_LABEL: Record<EmergencyFacilityType | 'ALL', string> = {
  ALL: 'All Services',
  HOSPITALS: 'Hospitals',
  EMERGENCY_MEDICAL: 'Trauma & Urgent Care',
  POLICE_STATIONS: 'Police Stations',
  OTHER: 'Fire & Rescue',
};

const EMERGENCY_HELPLINES: {
  kind: '112' | '108' | '100' | '1033';
  title: string;
  number: string;
}[] = [
  { kind: '112', title: 'National emergency', number: '112' },
  { kind: '108', title: 'Ambulance', number: '108' },
  { kind: '100', title: 'Police helpline', number: '100' },
  { kind: '1033', title: 'Highway helpline', number: '1033' },
];

function formatSimplePlusCode(point: GeoPoint): string {
  const chars = '23456789CFGHJMPQRVWX';
  const latIdx = Math.abs(Math.floor(point.latitude * 100));
  const lngIdx = Math.abs(Math.floor(point.longitude * 100));
  const c = (n: number) => chars[n % chars.length];
  return `${c(latIdx)}${c(lngIdx)}+${c(latIdx + 3)}${c(lngIdx + 5)}${c(latIdx + 7)}${c(lngIdx + 1)} AP`;
}

/* ── Emergency Help Screen (Matching reference image) ── */
export const EmergencyAssistanceScreen: React.FC<{
  userProfile: UserProfile;
  userGpsLocation: GeoPoint | null;
  onBack: () => void;
  onSaveContact: (name: string, phone: string) => void;
  onOpenNearbyEmergency: () => void;
  onPlanDirections: (facility: EmergencyFacility) => void;
  onFeedback: (msg: string) => void;
}> = ({
  userProfile,
  userGpsLocation,
  onBack,
  onSaveContact,
  onOpenNearbyEmergency,
  onPlanDirections,
  onFeedback,
}) => {
  const [name, setName] = useState(userProfile.emergencyContactName);
  const [phone, setPhone] = useState(userProfile.emergencyContactPhone);
  const [editingContact, setEditingContact] = useState(false);

  const locationPoint = userGpsLocation ?? { latitude: 13.9892, longitude: 78.5162 };
  const plusCode = userGpsLocation ? formatSimplePlusCode(userGpsLocation) : 'X9+36FR AP';

  const nearest = useMemo(() => {
    return [...EMERGENCY_FACILITIES]
      .sort(
        (a, b) =>
          distanceInKm(locationPoint.latitude, locationPoint.longitude, a.latitude, a.longitude) -
          distanceInKm(locationPoint.latitude, locationPoint.longitude, b.latitude, b.longitude)
      )
      .slice(0, 4);
  }, [locationPoint.latitude, locationPoint.longitude]);

  const locationSummary = `Emergency Location\nPlus Code: ${plusCode}\nCoordinates: ${locationPoint.latitude.toFixed(
    4
  )}° N, ${locationPoint.longitude.toFixed(4)}° E`;

  const handleCopyLocation = async () => {
    try {
      await navigator.clipboard.writeText(locationSummary);
      onFeedback('Location copied to clipboard.');
    } catch {
      onFeedback('Could not copy location.');
    }
  };

  const handleShareLocation = async () => {
    try {
      if (navigator.share) {
        await navigator.share({ title: 'My Emergency Location', text: locationSummary });
      } else {
        await navigator.clipboard.writeText(locationSummary);
        onFeedback('Location copied for sharing.');
      }
    } catch {
      onFeedback('Share cancelled.');
    }
  };

  const handlePickContact = async () => {
    const navAny = navigator as Navigator & {
      contacts?: {
        select: (
          props: string[],
          opts?: { multiple?: boolean }
        ) => Promise<Array<{ name?: string[]; tel?: string[] }>>;
      };
    };
    if (navAny.contacts?.select) {
      try {
        const picked = await navAny.contacts.select(['name', 'tel'], { multiple: false });
        if (picked && picked[0]) {
          const pickedName = picked[0].name?.[0] ?? '';
          const pickedTel = picked[0].tel?.[0] ?? '';
          setName(pickedName);
          setPhone(pickedTel);
          onSaveContact(pickedName, pickedTel);
          onFeedback('Trusted contact saved.');
          return;
        }
      } catch {
        // Fallback to manual inline form
      }
    }
    setEditingContact(true);
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto cr-scroll cr-header-fade-emergency pb-8">
      {/* Seamless Continuous Royal Blue Header (no dividing line / smooth fade behind top alert card) */}
      <header className="text-white px-4 pt-4 pb-3 shrink-0">
        <div className="max-w-xl mx-auto flex items-center gap-2.5">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0 -ml-2"
          >
            <ArrowLeft className="w-5 h-5" strokeWidth={2.2} />
          </button>
          <div className="min-w-0">
            <h1 className="font-display font-semibold text-[21px] leading-tight tracking-tight truncate">
              Emergency Help
            </h1>
            <p className="text-[12.5px] text-[#D0E3FF] leading-tight mt-0.5">
              India · Emergency services
            </p>
          </div>
        </div>
      </header>

      <div className="max-w-xl mx-auto w-full px-4 space-y-3.5">
        {/* Top Alert Card sitting smoothly over the seamless gradient fade */}
        <section className="rounded-[16px] bg-[#FCEAEA] dark:bg-[#3A1717] border border-[#D9534F]/70 dark:border-[#993333] p-4 shadow-[0_8px_24px_rgba(11,67,158,0.14)] space-y-3">
          <div className="flex items-center gap-3">
            <div className="shrink-0">
              <Iso3DAsset id="emergency_help" size={68} />
            </div>
            <div className="min-w-0">
              <h2 className="font-display font-bold text-[17.5px] text-[#C62828] dark:text-[#FCA5A5] leading-snug">
                Need emergency help?
              </h2>
              <p className="text-[13px] text-[#7A271A] dark:text-[#FEE4E2] leading-snug">
                Police, fire and medical assistance
              </p>
            </div>
          </div>

          <div className="space-y-2">
            <a
              href="tel:112"
              className="w-full h-[46px] rounded-xl bg-[#D32F2F] hover:bg-[#B71C1C] text-white font-display font-semibold text-[15px] flex items-center justify-center gap-2 shadow-sm transition-colors"
            >
              <Phone className="w-4 h-4" />
              <span>Call 112</span>
            </a>
            <button
              type="button"
              onClick={handleShareLocation}
              className="w-full h-[40px] rounded-xl bg-white/80 dark:bg-[#2B1212] border border-[#D97A7A] text-[#C62828] dark:text-[#FCA5A5] font-display font-semibold text-[13.5px] flex items-center justify-center gap-2 hover:bg-white cursor-pointer transition-colors"
            >
              <Share2 className="w-4 h-4" />
              <span>Share location</span>
            </button>
          </div>
        </section>

        {/* Your Location Card */}
        <section className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-[0_4px_16px_rgba(0,0,0,0.04)] border border-[#E6EDF7] dark:border-[#25364E] space-y-3">
          <div className="flex items-start gap-3">
            <Iso3DAsset id="current_location" size={54} />
            <div className="min-w-0 flex-1">
              <h2 className="font-display font-bold text-[15px] text-[#101C32] dark:text-white leading-tight">
                Your location
              </h2>
              <p className="text-[12.5px] text-[#334155] dark:text-[#CBD5E1] mt-0.5 tabular-nums">
                Plus Code: {plusCode}
              </p>
              <p className="text-[12px] text-[#5F6368] dark:text-[#94A3B8] tabular-nums">
                {locationPoint.latitude.toFixed(4)}° N, {locationPoint.longitude.toFixed(4)}° E ·{' '}
                <span className="text-[#2E7D32] dark:text-[#86EFAC] font-medium">
                  {userGpsLocation ? 'Device GPS active' : 'Device GPS ready'}
                </span>
              </p>
            </div>
          </div>

          <button
            type="button"
            onClick={handleCopyLocation}
            className="w-full h-10 rounded-xl bg-white dark:bg-[#172233] border border-[#D8E2EE] dark:border-[#2C4466] text-[#101C32] dark:text-[#EAF3FF] font-display font-semibold text-[13px] flex items-center justify-center gap-2 hover:bg-[#F4F6FA] cursor-pointer transition-colors"
          >
            <Copy className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
            <span>Copy Location</span>
          </button>
        </section>

        {/* Emergency Helplines List */}
        <section className="space-y-2">
          <h2 className="font-display font-bold text-[15.5px] text-[#101C32] dark:text-white px-0.5">
            Emergency Helplines
          </h2>
          <div className="bg-white dark:bg-[#131E2E] rounded-[16px] shadow-[0_4px_16px_rgba(0,0,0,0.04)] border border-[#E6EDF7] dark:border-[#25364E] divide-y divide-[#EEF2F7] dark:divide-[#25364E] overflow-hidden">
            {EMERGENCY_HELPLINES.map((line) => (
              <a
                key={line.kind}
                href={`tel:${line.number}`}
                className="px-4 py-3 flex items-center justify-between gap-3 hover:bg-[#F4F6FA] dark:hover:bg-[#1B293D] transition-colors"
              >
                <div className="flex items-center gap-3 min-w-0">
                  {line.kind === '112' ? (
                    <Iso3DAsset id="helpline_112" size={40} />
                  ) : line.kind === '108' ? (
                    <Iso3DAsset id="helpline_108" size={40} />
                  ) : line.kind === '100' ? (
                    <Iso3DAsset id="police_station" size={40} />
                  ) : (
                    <Iso3DAsset id="helpline_1033" size={40} />
                  )}
                  <p className="font-display font-medium text-[14.5px] text-[#101C32] dark:text-white truncate">
                    {line.title}
                  </p>
                </div>
                <div className="flex items-center gap-2.5 shrink-0">
                  <span className="font-display font-bold text-[15px] text-[#101C32] dark:text-white tabular-nums">
                    {line.number}
                  </span>
                  <Phone className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
                </div>
              </a>
            ))}
          </div>
        </section>

        {/* Trusted Contact Card */}
        <section className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-[0_4px_16px_rgba(0,0,0,0.04)] border border-[#E6EDF7] dark:border-[#25364E] space-y-3">
          <div className="flex items-start justify-between gap-2">
            <div className="flex items-start gap-2.5 min-w-0">
              <Users className="w-5 h-5 text-[#0D56BE] dark:text-[#8AB4F8] mt-0.5 shrink-0" />
              <div className="min-w-0">
                <h2 className="font-display font-bold text-[15px] text-[#101C32] dark:text-white leading-tight">
                  Trusted contact
                </h2>
                <p className="text-[12.5px] text-[#5F6368] dark:text-[#BDC1C6] truncate mt-0.5">
                  {userProfile.emergencyContactPhone
                    ? `${userProfile.emergencyContactName || 'Contact'} · ${userProfile.emergencyContactPhone}`
                    : 'No emergency contact added'}
                </p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setEditingContact((v) => !v)}
              className="text-[13px] font-semibold text-[#0D56BE] dark:text-[#8AB4F8] hover:underline shrink-0 cursor-pointer"
            >
              {editingContact ? 'Close' : 'Manage'}
            </button>
          </div>

          {editingContact ? (
            <div className="space-y-2.5 pt-1">
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Contact name"
                className="w-full h-10 px-3.5 rounded-xl bg-[#F4F6FA] dark:bg-[#1B293D] border border-[#DCE6F3] dark:border-[#25364E] text-sm text-[#101C32] dark:text-white focus:outline-none focus:ring-2 focus:ring-[#1A73E8]"
              />
              <input
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="Phone number (+91 ...)"
                className="w-full h-10 px-3.5 rounded-xl bg-[#F4F6FA] dark:bg-[#1B293D] border border-[#DCE6F3] dark:border-[#25364E] text-sm text-[#101C32] dark:text-white focus:outline-none focus:ring-2 focus:ring-[#1A73E8]"
              />
              <div className="flex gap-2">
                <button
                  type="button"
                  onClick={() => setEditingContact(false)}
                  className="flex-1 h-10 rounded-xl bg-[#F4F6FA] dark:bg-[#1B293D] text-xs font-semibold text-[#5F6368] dark:text-[#CBD5E1] cursor-pointer"
                >
                  Cancel
                </button>
                <button
                  type="button"
                  onClick={() => {
                    onSaveContact(name.trim(), phone.trim());
                    setEditingContact(false);
                    onFeedback('Trusted contact saved.');
                  }}
                  className="flex-1 h-10 rounded-xl bg-[#0D56BE] text-white text-xs font-semibold cursor-pointer"
                >
                  Save Contact
                </button>
              </div>
            </div>
          ) : (
            <button
              type="button"
              onClick={handlePickContact}
              className="w-full h-10 rounded-xl bg-white dark:bg-[#172233] border border-[#D8E2EE] dark:border-[#2C4466] text-[#101C32] dark:text-[#EAF3FF] font-display font-semibold text-[13px] flex items-center justify-center gap-2 hover:bg-[#F4F6FA] cursor-pointer transition-colors"
            >
              <UserPlus className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
              <span>Pick from Phone Contacts</span>
            </button>
          )}
        </section>

        {/* Hospitals & Trauma Care Directory */}
        <section className="space-y-2">
          <div className="flex items-center justify-between px-0.5">
            <h2 className="font-display font-bold text-[15.5px] text-[#101C32] dark:text-white">
              Hospitals &amp; trauma care
            </h2>
            <button
              type="button"
              onClick={onOpenNearbyEmergency}
              className="text-[13px] font-semibold text-[#0D56BE] dark:text-[#8AB4F8] hover:underline cursor-pointer"
            >
              See all
            </button>
          </div>
          <p className="text-[11.5px] text-[#5F6368] dark:text-[#BDC1C6] px-0.5 leading-snug">
            Bundled directory · Approximate straight-line distances. Verify availability before travel.
          </p>

          <div className="space-y-2.5 pt-0.5">
            {nearest.map((f) => {
              const dist = distanceInKm(
                locationPoint.latitude,
                locationPoint.longitude,
                f.latitude,
                f.longitude
              );
              return (
                <div
                  key={f.facilityId}
                  className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-[0_4px_16px_rgba(0,0,0,0.04)] border border-[#E6EDF7] dark:border-[#25364E] space-y-3"
                >
                  <div className="flex items-start gap-3">
                    <div className="shrink-0">
                      {f.type === 'POLICE_STATIONS' ? (
                        <Iso3DAsset id="police_station" size={52} />
                      ) : f.type === 'HOSPITALS' || f.type === 'EMERGENCY_MEDICAL' ? (
                        <Iso3DAsset id="hospital_building" size={52} />
                      ) : (
                        <IsoHospitalBuilding size={44} />
                      )}
                    </div>
                    <div className="min-w-0 flex-1">
                      <h3 className="font-display font-bold text-[14.5px] text-[#101C32] dark:text-white leading-snug">
                        {f.name}
                      </h3>
                      <p className="text-[12px] text-[#5F6368] dark:text-[#BDC1C6] truncate mt-0.5">
                        {f.address}, {f.city} · {TYPE_LABEL[f.type]}
                      </p>
                      <p className="text-[12px] text-[#334155] dark:text-[#CBD5E1] mt-0.5 tabular-nums">
                        {formatDistanceKm(dist)} · straight-line estimate
                      </p>
                    </div>
                  </div>

                  <button
                    type="button"
                    onClick={() => onPlanDirections(f)}
                    className="w-full h-10 rounded-xl bg-[#0D56BE] hover:bg-[#0B439E] text-white font-display font-semibold text-[13.5px] flex items-center justify-center gap-2 shadow-xs cursor-pointer transition-colors"
                  >
                    <Navigation className="w-3.5 h-3.5" />
                    <span>Plan directions</span>
                  </button>
                </div>
              );
            })}
          </div>
        </section>
      </div>
    </div>
  );
};

/* ── Nearby Emergency Facilities (Screen 11) ── */
export const NearbyEmergencyFacilitiesScreen: React.FC<{
  userGpsLocation: GeoPoint | null;
  onBack: () => void;
  onPlanDirections: (facility: EmergencyFacility) => void;
}> = ({ userGpsLocation, onBack, onPlanDirections }) => {
  const [typeFilter, setTypeFilter] = useState<EmergencyFacilityType | 'ALL'>('ALL');
  const [cityId, setCityId] = useState<string>('ALL');

  const selectedCity = MANUAL_CITIES.find((c) => c.id === cityId);
  const refPoint: GeoPoint = selectedCity
    ? { latitude: selectedCity.latitude, longitude: selectedCity.longitude }
    : userGpsLocation ?? { latitude: 13.9892, longitude: 78.5162 };

  const facilities = useMemo(() => {
    return EMERGENCY_FACILITIES.filter((f) => {
      if (typeFilter !== 'ALL' && f.type !== typeFilter) return false;
      if (selectedCity && f.city.toLowerCase() !== selectedCity.cityName.toLowerCase()) return false;
      return true;
    }).sort(
      (a, b) =>
        distanceInKm(refPoint.latitude, refPoint.longitude, a.latitude, a.longitude) -
        distanceInKm(refPoint.latitude, refPoint.longitude, b.latitude, b.longitude)
    );
  }, [typeFilter, selectedCity, refPoint]);

  return (
    <div className="flex flex-col h-full bg-[#F4F6FA] dark:bg-[#0D1520]">
      <header className="cr-seamless-header text-white px-4 py-3.5 shrink-0">
        <div className="max-w-5xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer -ml-2"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-display font-semibold text-lg truncate">
            Hospitals &amp; Emergency Services
          </h1>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 pb-12 space-y-4">
          <div className="flex flex-wrap gap-2">
            {(Object.keys(TYPE_LABEL) as Array<EmergencyFacilityType | 'ALL'>).map((t) => (
              <button
                key={t}
                type="button"
                onClick={() => setTypeFilter(t)}
                className={`px-3.5 py-2 rounded-xl text-xs font-semibold cursor-pointer ${
                  typeFilter === t
                    ? 'bg-[#C62828] text-white'
                    : 'bg-white dark:bg-[#131E2E] border border-[#DCE6F3] dark:border-[#25364E] text-[#101C32] dark:text-white'
                }`}
              >
                {TYPE_LABEL[t]}
              </button>
            ))}
            <select
              value={cityId}
              onChange={(e) => setCityId(e.target.value)}
              className="h-9 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#DCE6F3] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white"
            >
              <option value="ALL">All Indian Cities</option>
              {MANUAL_CITIES.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.cityName}
                </option>
              ))}
            </select>
          </div>

          <div className="space-y-3">
            {facilities.map((f) => {
              const dist = distanceInKm(refPoint.latitude, refPoint.longitude, f.latitude, f.longitude);
              return (
                <div
                  key={f.facilityId}
                  className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-[0_4px_16px_rgba(0,0,0,0.04)] flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                >
                  <div className="flex items-start gap-3 min-w-0">
                    {f.type === 'POLICE_STATIONS' ? (
                      <Iso3DAsset id="police_station" size={48} className="mt-0.5" />
                    ) : f.type === 'HOSPITALS' || f.type === 'EMERGENCY_MEDICAL' ? (
                      <Iso3DAsset id="hospital_building" size={48} className="mt-0.5" />
                    ) : (
                      <Hospital className="w-5 h-5 text-[#C62828] dark:text-[#F97066] mt-0.5 shrink-0" />
                    )}
                    <div className="min-w-0">
                      <p className="text-[11px] text-[#5F6368] dark:text-[#BDC1C6] tabular-nums">
                        {TYPE_LABEL[f.type]} · {formatDistanceKm(dist)} away
                      </p>
                      <h3 className="font-display font-semibold text-sm text-[#101C32] dark:text-white">
                        {f.name}
                      </h3>
                      <p className="text-xs text-[#5F6368] dark:text-[#BDC1C6] flex items-center gap-1 mt-0.5">
                        <MapPin className="w-3.5 h-3.5 shrink-0" />
                        <span className="truncate">
                          {f.address}, {f.city}, {f.state}
                        </span>
                      </p>
                      {f.operatingHoursNote && (
                        <p className="text-[11px] text-[#2E7D32] dark:text-[#86EFAC] mt-0.5">
                          {f.operatingHoursNote}
                        </p>
                      )}
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    {f.phoneNumber && (
                      <a
                        href={`tel:${f.phoneNumber}`}
                        className="h-9 px-3.5 rounded-xl bg-[#FEE4E2] text-[#C62828] text-xs font-semibold flex items-center gap-1.5"
                      >
                        <Phone className="w-3.5 h-3.5" />
                        <span>{f.phoneNumber}</span>
                      </a>
                    )}
                    <button
                      type="button"
                      onClick={() => onPlanDirections(f)}
                      className="h-9 px-3.5 rounded-xl bg-[#0D56BE] text-white text-xs font-semibold cursor-pointer flex items-center gap-1.5"
                    >
                      <Navigation className="w-3.5 h-3.5" />
                      <span>Plan directions</span>
                    </button>
                  </div>
                </div>
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
};
