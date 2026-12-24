import React, { useState } from 'react';
import { Camera, CheckCircle2, MapPin, Trash2, X } from 'lucide-react';
import type { GeoPoint, HazardCategoryId, HazardReport } from '../types';
import { HAZARD_CATEGORIES, getHazardCategory } from '../data/catalog';
import { formatRelativeAge } from '../utils/formatters';
import { HazardIsoIcon } from '../components/BrandAndIcons';

interface ReportHazardScreenProps {
  reports: HazardReport[];
  userGpsLocation: GeoPoint | null;
  onSubmitReport: (report: Omit<HazardReport, 'reportId' | 'createdAtMillis' | 'localStatus' | 'syncStatusLabel'>) => void;
  onDeleteReport: (id: string) => void;
  onFeedback: (msg: string) => void;
}

export const ReportHazardScreen: React.FC<ReportHazardScreenProps> = ({
  reports,
  userGpsLocation,
  onSubmitReport,
  onDeleteReport,
  onFeedback,
}) => {
  const [selectedCat, setSelectedCat] = useState<HazardCategoryId>('pothole');
  const [locationName, setLocationName] = useState(
    userGpsLocation
      ? `Current GPS (${userGpsLocation.latitude.toFixed(4)}, ${userGpsLocation.longitude.toFixed(4)})`
      : 'NH44 Highway Corridor'
  );
  const [description, setDescription] = useState('');
  const [photoDataUrl, setPhotoDataUrl] = useState<string | null>(null);
  const [submittedBanner, setSubmittedBanner] = useState(false);

  const selectedDef = getHazardCategory(selectedCat);

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setPhotoDataUrl(reader.result);
      }
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const loc = userGpsLocation ?? { latitude: 22.5937, longitude: 78.9629 };
    onSubmitReport({
      hazardType: selectedCat,
      description: description.trim() || selectedDef.shortDescription,
      latitude: loc.latitude,
      longitude: loc.longitude,
      locationName: locationName.trim() || 'Reported Location',
      photoDataUrl,
    });
    setDescription('');
    setPhotoDataUrl(null);
    setSubmittedBanner(true);
    onFeedback(`${selectedDef.label} saved locally.`);
    window.setTimeout(() => setSubmittedBanner(false), 3500);
  };

  return (
    <div className="flex flex-col h-full overflow-y-auto cr-scroll bg-[#F5F8FC] dark:bg-[#0D1520] pb-28">
      <header className="cr-premium-header text-white px-4 py-5 shrink-0">
        <div className="max-w-5xl mx-auto flex items-center justify-between gap-4">
          <div>
            <h1 className="font-display font-bold text-2xl">Report Road Hazard</h1>
            <p className="text-xs text-[#EAF3FF] mt-0.5">
              Select a hazard category to warn fellow travellers along the corridor.
            </p>
          </div>
          <HazardIsoIcon category={selectedCat} size={52} />
        </div>
      </header>

      <div className="max-w-5xl mx-auto w-full p-4 space-y-6">
        {submittedBanner && (
          <div className="flex items-center gap-2.5 px-4 py-3 rounded-2xl bg-[#ECFDF3] dark:bg-[#052E16] border border-[#1E8E3E]/40 text-sm text-[#065F46] dark:text-[#A7F3D0]">
            <CheckCircle2 className="w-5 h-5 shrink-0" />
            <span>Hazard report saved locally on this device.</span>
          </div>
        )}

        <form onSubmit={handleSubmit} className="space-y-5">
          {/* 13 Isometric Hazard Categories Grid */}
          <section className="space-y-2.5">
            <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
              Choose Hazard Type (13)
            </h2>
            <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 lg:grid-cols-5 gap-2.5">
              {HAZARD_CATEGORIES.map((cat) => {
                const active = selectedCat === cat.id;
                return (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() => setSelectedCat(cat.id)}
                    className={`p-3 rounded-2xl border flex flex-col items-center gap-2 text-center transition-all cursor-pointer ${
                      active
                        ? 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 border-[#005BDB] dark:border-[#8AB4F8] shadow-sm'
                        : 'bg-white dark:bg-[#131E2E] border-[#C9D8ED] dark:border-[#25364E] hover:border-[#7285A0]'
                    }`}
                  >
                    <HazardIsoIcon category={cat.id} size={46} />
                    <span className="text-xs font-semibold text-[#101C32] dark:text-white leading-tight line-clamp-2">
                      {cat.shortLabel}
                    </span>
                  </button>
                );
              })}
            </div>
          </section>

          {/* Details Card */}
          <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-4">
            <div className="flex items-center gap-3">
              <HazardIsoIcon category={selectedCat} size={44} />
              <div>
                <h3 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                  {selectedDef.label}
                </h3>
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                  {selectedDef.shortDescription} ·{' '}
                  {selectedDef.severity === 'HIGH_RISK' ? 'High risk' : 'Caution'}
                </p>
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[#101C32] dark:text-white block">
                Location / Landmark
              </label>
              <div className="flex items-center gap-2 bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] rounded-xl px-3 py-2.5">
                <MapPin className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
                <input
                  type="text"
                  value={locationName}
                  onChange={(e) => setLocationName(e.target.value)}
                  placeholder="Enter road name or landmark"
                  className="flex-1 bg-transparent text-sm text-[#101C32] dark:text-white focus:outline-none"
                />
              </div>
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-[#101C32] dark:text-white block">
                Details (optional)
              </label>
              <textarea
                rows={3}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Add details about the road condition..."
                className="w-full rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] px-3 py-2.5 text-sm text-[#101C32] dark:text-white placeholder:text-[#7285A0] focus:outline-none focus:ring-2 focus:ring-[#005BDB]"
              />
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <label className="h-10 px-4 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-semibold text-[#101C32] dark:text-white flex items-center gap-2 cursor-pointer hover:border-[#005BDB]">
                <Camera className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8]" />
                <span>{photoDataUrl ? 'Change photo' : 'Attach photo'}</span>
                <input
                  type="file"
                  accept="image/*"
                  onChange={handlePhotoUpload}
                  className="hidden"
                />
              </label>

              {photoDataUrl && (
                <div className="relative inline-block">
                  <img
                    src={photoDataUrl}
                    alt="Hazard preview"
                    className="w-16 h-12 rounded-lg object-cover border border-[#C9D8ED]"
                  />
                  <button
                    type="button"
                    onClick={() => setPhotoDataUrl(null)}
                    className="absolute -top-1.5 -right-1.5 w-5 h-5 rounded-full bg-black/70 text-white flex items-center justify-center cursor-pointer"
                  >
                    <X className="w-3 h-3" />
                  </button>
                </div>
              )}
            </div>

            <button
              type="submit"
              className="w-full h-12 rounded-xl bg-[#005BDB] text-white font-semibold text-sm hover:bg-[#092C64] transition-colors cursor-pointer"
            >
              Submit Hazard Report
            </button>
          </section>
        </form>

        {/* Local Hazard History */}
        <section className="space-y-3">
          <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
            Your Reported Hazards ({reports.length})
          </h2>
          {reports.length === 0 ? (
            <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-6 border border-[#C9D8ED] dark:border-[#25364E] text-center text-xs text-[#465873] dark:text-[#BDC1C6]">
              No hazard reports saved yet. Submitted reports are stored locally and shown on the map.
            </div>
          ) : (
            <div className="space-y-2.5">
              {reports.map((report) => {
                const cat = getHazardCategory(report.hazardType);
                return (
                  <div
                    key={report.reportId}
                    className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex items-start gap-3"
                  >
                    <HazardIsoIcon category={report.hazardType} size={42} />
                    <div className="min-w-0 flex-1">
                      <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                        {cat.label}
                      </p>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                        {report.locationName} · {formatRelativeAge(report.createdAtMillis)}
                      </p>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-1 line-clamp-2">
                        {report.description}
                      </p>
                      <p className="text-[11px] text-[#7285A0] mt-1">
                        {report.syncStatusLabel}
                      </p>
                    </div>
                    {report.photoDataUrl && (
                      <img
                        src={report.photoDataUrl}
                        alt="Attached hazard"
                        className="w-16 h-12 rounded-lg object-cover shrink-0"
                      />
                    )}
                    <button
                      type="button"
                      onClick={() => onDeleteReport(report.reportId)}
                      aria-label="Delete report"
                      className="p-2 rounded-lg text-[#B42318] hover:bg-[#FEE4E2] dark:hover:bg-[#3D1A18] cursor-pointer shrink-0"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                );
              })}
            </div>
          )}
        </section>
      </div>
    </div>
  );
};
