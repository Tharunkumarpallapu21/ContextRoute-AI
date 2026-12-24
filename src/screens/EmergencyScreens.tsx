import React, { useMemo, useState } from 'react';
import {
  ArrowLeft,
  Phone,
  ShieldAlert,
  Hospital,
  MapPin,
  Navigation,
  UserCheck,
  ChevronRight,
} from 'lucide-react';
import type { EmergencyFacility, EmergencyFacilityType, GeoPoint, UserProfile } from '../types';
import { EMERGENCY_FACILITIES, MANUAL_CITIES } from '../data/catalog';
import { distanceInKm, formatDistanceKm } from '../utils/formatters';

const TYPE_LABEL: Record<EmergencyFacilityType | 'ALL', string> = {
  ALL: 'All Services',
  HOSPITALS: 'Hospitals',
  EMERGENCY_MEDICAL: 'Trauma & Urgent Care',
  POLICE_STATIONS: 'Police Stations',
  OTHER: 'Fire & Rescue',
};

/* ── Emergency Assistance (Screen 10) ── */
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

  const nearest = useMemo(() => {
    const ref = userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 };
    return [...EMERGENCY_FACILITIES]
      .sort(
        (a, b) =>
          distanceInKm(ref.latitude, ref.longitude, a.latitude, a.longitude) -
          distanceInKm(ref.latitude, ref.longitude, b.latitude, b.longitude)
      )
      .slice(0, 3);
  }, [userGpsLocation]);

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="bg-[#7A271A] text-white px-4 py-3 shrink-0">
        <div className="max-w-4xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-display font-semibold text-lg truncate">Emergency Assistance</h1>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-4xl mx-auto p-4 pb-12 space-y-5">
          {/* National Emergency 112 Card */}
          <div className="bg-[#FEE4E2] dark:bg-[#3D1A18] border border-[#B42318]/40 rounded-2xl p-5 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <div className="flex items-start gap-3.5">
              <div className="w-12 h-12 rounded-2xl bg-[#B42318] text-white flex items-center justify-center shrink-0">
                <ShieldAlert className="w-6 h-6" />
              </div>
              <div>
                <h2 className="font-display font-bold text-lg text-[#7A271A] dark:text-[#FEE4E2]">
                  India Emergency Number: 112
                </h2>
                <p className="text-xs text-[#7A271A]/85 dark:text-[#FEE4E2]/80 mt-0.5">
                  Single dispatch for Police, Ambulance, Fire &amp; Disaster response across India.
                </p>
              </div>
            </div>
            <a
              href="tel:112"
              className="h-12 px-6 rounded-xl bg-[#B42318] text-white font-semibold text-sm flex items-center justify-center gap-2 hover:brightness-95 shrink-0"
            >
              <Phone className="w-4 h-4" />
              <span>Call 112</span>
            </a>
          </div>

          {/* Personal Emergency Contact */}
          <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-3">
            <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white flex items-center gap-2">
              <UserCheck className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />
              <span>Personal Emergency Contact</span>
            </h2>
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-3">
              <input
                type="text"
                value={name}
                onChange={(e) => setName(e.target.value)}
                placeholder="Contact name"
                className="h-11 px-3.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-sm text-[#101C32] dark:text-white focus:outline-none focus:ring-2 focus:ring-[#005BDB]"
              />
              <input
                type="tel"
                value={phone}
                onChange={(e) => setPhone(e.target.value)}
                placeholder="Phone number (+91 ...)"
                className="h-11 px-3.5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-sm text-[#101C32] dark:text-white focus:outline-none focus:ring-2 focus:ring-[#005BDB]"
              />
            </div>
            <div className="flex flex-wrap gap-2">
              <button
                type="button"
                onClick={() => {
                  onSaveContact(name.trim(), phone.trim());
                  onFeedback('Emergency contact saved locally.');
                }}
                className="h-10 px-4 rounded-xl bg-[#005BDB] text-white text-xs font-semibold cursor-pointer"
              >
                Save Contact
              </button>
              {phone.trim() && (
                <a
                  href={`tel:${phone.trim()}`}
                  className="h-10 px-4 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-white text-xs font-semibold flex items-center gap-1.5"
                >
                  <Phone className="w-3.5 h-3.5" />
                  <span>Call {name.trim() || 'Contact'}</span>
                </a>
              )}
            </div>
          </section>

          {/* Nearest Facilities Preview */}
          <section className="space-y-2.5">
            <div className="flex items-center justify-between">
              <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                Nearby Emergency Facilities
              </h2>
              <button
                type="button"
                onClick={onOpenNearbyEmergency}
                className="text-xs font-semibold text-[#005BDB] dark:text-[#8AB4F8] flex items-center gap-0.5 hover:underline cursor-pointer"
              >
                <span>View all</span>
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            </div>
            <p className="text-[11px] text-[#465873] dark:text-[#BDC1C6]">
              Local demo directory · Operating hours are not verified. Always call 112 in urgent emergencies.
            </p>
            <div className="space-y-2.5">
              {nearest.map((f) => (
                <div
                  key={f.facilityId}
                  className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex items-center justify-between gap-3"
                >
                  <div className="min-w-0 flex-1">
                    <p className="text-[11px] text-[#B42318] dark:text-[#F97066]">
                      {TYPE_LABEL[f.type]}
                    </p>
                    <p className="font-semibold text-sm text-[#101C32] dark:text-white truncate">
                      {f.name}
                    </p>
                    <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                      {f.address}, {f.city}
                    </p>
                  </div>
                  <button
                    type="button"
                    onClick={() => onPlanDirections(f)}
                    className="h-9 px-3.5 rounded-xl bg-[#005BDB] text-white text-xs font-semibold shrink-0 cursor-pointer flex items-center gap-1.5"
                  >
                    <Navigation className="w-3.5 h-3.5" />
                    <span>Route</span>
                  </button>
                </div>
              ))}
            </div>
          </section>
        </div>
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
    : userGpsLocation ?? { latitude: 28.6139, longitude: 77.209 };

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
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="bg-[#7A271A] text-white px-4 py-3 shrink-0">
        <div className="max-w-5xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <h1 className="font-display font-semibold text-lg truncate">
            Emergency Facilities Directory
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
                    ? 'bg-[#B42318] text-white'
                    : 'bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white'
                }`}
              >
                {TYPE_LABEL[t]}
              </button>
            ))}
            <select
              value={cityId}
              onChange={(e) => setCityId(e.target.value)}
              className="h-9 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white"
            >
              <option value="ALL">All Indian Cities</option>
              {MANUAL_CITIES.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.cityName}
                </option>
              ))}
            </select>
          </div>

          <div className="space-y-2.5">
            {facilities.map((f) => {
              const dist = distanceInKm(refPoint.latitude, refPoint.longitude, f.latitude, f.longitude);
              return (
                <div
                  key={f.facilityId}
                  className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                >
                  <div className="flex items-start gap-3 min-w-0">
                    <Hospital className="w-5 h-5 text-[#B42318] dark:text-[#F97066] mt-0.5 shrink-0" />
                    <div className="min-w-0">
                      <p className="text-[11px] text-[#465873] dark:text-[#BDC1C6]">
                        {TYPE_LABEL[f.type]} · {formatDistanceKm(dist)} away
                      </p>
                      <h3 className="font-semibold text-sm text-[#101C32] dark:text-white">
                        {f.name}
                      </h3>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] flex items-center gap-1 mt-0.5">
                        <MapPin className="w-3.5 h-3.5 shrink-0" />
                        <span className="truncate">
                          {f.address}, {f.city}, {f.state}
                        </span>
                      </p>
                      {f.operatingHoursNote && (
                        <p className="text-[11px] text-[#7285A0] mt-0.5">{f.operatingHoursNote}</p>
                      )}
                    </div>
                  </div>
                  <div className="flex items-center gap-2 shrink-0">
                    {f.phoneNumber && (
                      <a
                        href={`tel:${f.phoneNumber}`}
                        className="h-9 px-3.5 rounded-xl bg-[#FEE4E2] text-[#7A271A] text-xs font-semibold flex items-center gap-1.5"
                      >
                        <Phone className="w-3.5 h-3.5" />
                        <span>{f.phoneNumber}</span>
                      </a>
                    )}
                    <button
                      type="button"
                      onClick={() => onPlanDirections(f)}
                      className="h-9 px-3.5 rounded-xl bg-[#005BDB] text-white text-xs font-semibold cursor-pointer flex items-center gap-1.5"
                    >
                      <Navigation className="w-3.5 h-3.5" />
                      <span>Route</span>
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
