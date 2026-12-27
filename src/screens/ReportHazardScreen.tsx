import React, { useState } from 'react';
import {
  ArrowLeft,
  Camera,
  Check,
  CheckCircle2,
  Crosshair,
  Image as ImageIcon,
  Map as MapIcon,
  Trash2,
  X,
} from 'lucide-react';
import type { GeoPoint, HazardCategoryId, HazardReport } from '../types';
import { HAZARD_CATEGORIES, getHazardCategory } from '../data/catalog';
import { formatRelativeAge } from '../utils/formatters';
import { HazardIsoIcon } from '../components/BrandAndIcons';
import { LeafletMapView } from '../components/LeafletMapView';

interface ReportHazardScreenProps {
  reports: HazardReport[];
  userGpsLocation: GeoPoint | null;
  showOsmTiles?: boolean;
  onBack?: () => void;
  onOpenEmergency?: () => void;
  onRequestGps?: () => void;
  onSubmitReport: (
    report: Omit<HazardReport, 'reportId' | 'createdAtMillis' | 'localStatus' | 'syncStatusLabel'>
  ) => void;
  onDeleteReport: (id: string) => void;
  onFeedback: (msg: string) => void;
}

export const ReportHazardScreen: React.FC<ReportHazardScreenProps> = ({
  reports,
  userGpsLocation,
  showOsmTiles = true,
  onBack,
  onRequestGps,
  onSubmitReport,
  onDeleteReport,
  onFeedback,
}) => {
  const [tab, setTab] = useState<'new' | 'mine'>('new');
  const [selectedCat, setSelectedCat] = useState<HazardCategoryId>('pothole');
  const [locationName, setLocationName] = useState('');
  const [pickedCoords, setPickedCoords] = useState<GeoPoint | null>(userGpsLocation);
  const [description, setDescription] = useState('');
  const [photoDataUrl, setPhotoDataUrl] = useState<string | null>(null);
  const [submittedBanner, setSubmittedBanner] = useState(false);
  const [showMapPicker, setShowMapPicker] = useState(false);
  const [pickerCenter, setPickerCenter] = useState<GeoPoint>(
    userGpsLocation ?? { latitude: 17.385, longitude: 78.4867 }
  );
  const [showReview, setShowReview] = useState(false);

  const selectedDef = getHazardCategory(selectedCat);

  const handlePhotoUpload = (e: React.ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') {
        setPhotoDataUrl(reader.result);
        onFeedback('Photo attached.');
      }
    };
    reader.readAsDataURL(file);
  };

  const handleUseGps = () => {
    if (userGpsLocation) {
      setPickedCoords(userGpsLocation);
      setLocationName(
        `GPS: ${userGpsLocation.latitude.toFixed(4)}, ${userGpsLocation.longitude.toFixed(4)}`
      );
      onFeedback('GPS location added.');
    } else if (onRequestGps) {
      onRequestGps();
    } else if (navigator.geolocation) {
      navigator.geolocation.getCurrentPosition(
        (pos) => {
          const pt = { latitude: pos.coords.latitude, longitude: pos.coords.longitude };
          setPickedCoords(pt);
          setLocationName(`GPS: ${pt.latitude.toFixed(4)}, ${pt.longitude.toFixed(4)}`);
          onFeedback('GPS location added.');
        },
        () => onFeedback('Could not fetch GPS. Try picking on the map.')
      );
    }
  };

  const handleConfirmReport = () => {
    const loc = pickedCoords ?? userGpsLocation ?? { latitude: 22.5937, longitude: 78.9629 };
    onSubmitReport({
      hazardType: selectedCat,
      description: description.trim() || selectedDef.shortDescription,
      latitude: loc.latitude,
      longitude: loc.longitude,
      locationName: locationName.trim() || 'Reported Location',
      photoDataUrl,
    });
    setShowReview(false);
    setDescription('');
    setLocationName('');
    setPhotoDataUrl(null);
    setSubmittedBanner(true);
    onFeedback(`${selectedDef.label} saved locally.`);
    window.setTimeout(() => setSubmittedBanner(false), 3500);
  };

  // Interactive Map Picker View
  if (showMapPicker) {
    return (
      <div className="flex flex-col h-full bg-[#F4F6FA] dark:bg-[#0D1520]">
        <header className="cr-seamless-header text-white px-4 py-3.5 shrink-0">
          <div className="max-w-xl mx-auto flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => setShowMapPicker(false)}
              aria-label="Back"
              className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer -ml-2"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <div>
              <h1 className="font-display font-semibold text-base leading-tight">
                Pick Hazard Location
              </h1>
              <p className="text-xs text-[#BFD9FF]">Move map or tap to position pin</p>
            </div>
          </div>
        </header>

        <div className="relative flex-1 min-h-0">
          <LeafletMapView
            center={pickerCenter}
            zoom={13}
            userGpsLocation={userGpsLocation}
            showOsmTiles={showOsmTiles}
            pickerMode
            onViewportChanged={(c) => setPickerCenter(c)}
            onMapClick={(pt) => setPickerCenter(pt)}
          />
          <div className="absolute bottom-24 inset-x-4 max-w-md mx-auto z-[500]">
            <div className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-xl space-y-3">
              <p className="text-xs text-[#5F6368] dark:text-[#BDC1C6] tabular-nums">
                Selected: {pickerCenter.latitude.toFixed(5)}, {pickerCenter.longitude.toFixed(5)}
              </p>
              <button
                type="button"
                onClick={() => {
                  setPickedCoords(pickerCenter);
                  setLocationName(
                    `Pinned (${pickerCenter.latitude.toFixed(4)}, ${pickerCenter.longitude.toFixed(4)})`
                  );
                  setShowMapPicker(false);
                }}
                className="w-full h-11 rounded-xl bg-[#0D56BE] hover:bg-[#0B439E] text-white font-display font-semibold text-sm cursor-pointer"
              >
                Use This Location
              </button>
            </div>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="flex flex-col h-full overflow-y-auto cr-scroll cr-header-fade-report pb-28">
      {/* Seamless Continuous Royal Blue Header (no divider line / no hard cut) */}
      <header className="text-white px-4 pt-4 pb-3 shrink-0">
        <div className="max-w-xl mx-auto flex items-center gap-2.5">
          {onBack && (
            <button
              type="button"
              onClick={onBack}
              aria-label="Back"
              className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0 -ml-2"
            >
              <ArrowLeft className="w-5 h-5" strokeWidth={2.2} />
            </button>
          )}
          <div className="min-w-0">
            <h1 className="font-display font-semibold text-[21px] leading-tight tracking-tight truncate">
              Report Road Hazard
            </h1>
            <p className="text-[12.5px] leading-tight mt-0.5 text-[#CFE1FF]">
              ContextRoute <span className="text-white/95 font-medium">AI</span>
            </p>
          </div>
        </div>
      </header>

      <div className="max-w-xl mx-auto w-full px-4 space-y-4">
        {/* Segmented Toggle floating cleanly inside the seamless gradient fade */}
        <div className="bg-[#DCE6F5] dark:bg-[#1B293D] rounded-full p-1 grid grid-cols-2 shadow-[0_6px_20px_rgba(11,67,158,0.14)]">
          <button
            type="button"
            onClick={() => setTab('new')}
            className={`h-10 rounded-full text-[13px] font-semibold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
              tab === 'new'
                ? 'bg-white dark:bg-[#131E2E] text-[#0D47A1] dark:text-white shadow-xs'
                : 'text-[#4B5E78] dark:text-[#CBD5E1] hover:text-[#101C32]'
            }`}
          >
            {tab === 'new' && <Check className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" strokeWidth={2.8} />}
            <span>New Report</span>
          </button>
          <button
            type="button"
            onClick={() => setTab('mine')}
            className={`h-10 rounded-full text-[13px] font-semibold flex items-center justify-center gap-1.5 transition-all cursor-pointer ${
              tab === 'mine'
                ? 'bg-white dark:bg-[#131E2E] text-[#0D47A1] dark:text-white shadow-xs'
                : 'text-[#4B5E78] dark:text-[#CBD5E1] hover:text-[#101C32]'
            }`}
          >
            {tab === 'mine' && <Check className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" strokeWidth={2.8} />}
            <span>My Reports ({reports.length})</span>
          </button>
        </div>

        {tab === 'new' ? (
          <div className="space-y-4 pt-1">
            {submittedBanner && (
              <div className="flex items-center gap-2.5 px-4 py-3 rounded-[14px] bg-[#ECFDF3] dark:bg-[#052E16] border border-[#2E7D32]/30 text-sm text-[#1B5E20] dark:text-[#A7F3D0]">
                <CheckCircle2 className="w-5 h-5 shrink-0" />
                <span>Hazard report saved locally on this device.</span>
              </div>
            )}

            {/* 1. Hazard Category (3-column compact isometric cards) */}
            <section className="space-y-2.5">
              <h2 className="font-display font-semibold text-[15px] text-[#101C32] dark:text-white">
                1. Hazard Category
              </h2>
              <div className="grid grid-cols-3 gap-2">
                {HAZARD_CATEGORIES.map((cat) => {
                  const active = selectedCat === cat.id;
                  return (
                    <button
                      key={cat.id}
                      type="button"
                      onClick={() => setSelectedCat(cat.id)}
                      className={`px-2 py-2.5 rounded-[12px] flex flex-col items-center justify-center gap-1.5 text-center transition-all cursor-pointer min-h-[82px] ${
                        active
                          ? 'bg-[#EBF3FF] dark:bg-[#162B4D] border-2 border-[#1A73E8] shadow-[0_3px_10px_rgba(26,115,232,0.12)]'
                          : 'bg-white dark:bg-[#131E2E] border border-[#E2E8F0] dark:border-[#25364E] shadow-[0_2px_8px_rgba(0,0,0,0.03)] hover:border-[#1A73E8]/40'
                      }`}
                    >
                      <HazardIsoIcon category={cat.id} size={38} />
                      <span
                        className={`text-[11px] leading-tight line-clamp-2 ${
                          active
                            ? 'font-semibold text-[#0D47A1] dark:text-white'
                            : 'font-medium text-[#1F2937] dark:text-white'
                        }`}
                      >
                        {cat.shortLabel}
                      </span>
                    </button>
                  );
                })}
              </div>
            </section>

            {/* 2. Location (Optional) */}
            <section className="space-y-2">
              <h2 className="font-display font-semibold text-[14.5px] text-[#101C32] dark:text-white">
                2. Location <span className="font-normal text-[#5F6368] text-[13px]">(Optional)</span>
              </h2>
              <input
                type="text"
                value={locationName}
                onChange={(e) => setLocationName(e.target.value)}
                placeholder="Road name, landmark, or area"
                className="w-full h-11 px-3.5 rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] text-[13.5px] text-[#101C32] dark:text-white placeholder:text-[#64748B] focus:outline-none focus:ring-2 focus:ring-[#1A73E8]"
              />
              <div className="grid grid-cols-2 gap-2.5">
                <button
                  type="button"
                  onClick={handleUseGps}
                  className="h-10 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] text-[#101C32] dark:text-white text-[13px] font-semibold flex items-center justify-center gap-1.5 hover:border-[#1A73E8] hover:bg-[#EBF3FF]/50 cursor-pointer transition-colors"
                >
                  <Crosshair className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
                  <span>Use GPS</span>
                </button>
                <button
                  type="button"
                  onClick={() => {
                    setPickerCenter(
                      pickedCoords ?? userGpsLocation ?? { latitude: 17.385, longitude: 78.4867 }
                    );
                    setShowMapPicker(true);
                  }}
                  className="h-10 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] text-[#101C32] dark:text-white text-[13px] font-semibold flex items-center justify-center gap-1.5 hover:border-[#1A73E8] hover:bg-[#EBF3FF]/50 cursor-pointer transition-colors"
                >
                  <MapIcon className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
                  <span>Pick on Map</span>
                </button>
              </div>
            </section>

            {/* 3. Road Condition Details */}
            <section className="space-y-2">
              <h2 className="font-display font-semibold text-[14.5px] text-[#101C32] dark:text-white">
                3. Road Condition Details
              </h2>
              <textarea
                rows={3}
                value={description}
                onChange={(e) => setDescription(e.target.value)}
                placeholder="Add details about the road condition..."
                className="w-full rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] px-3.5 py-2.5 text-[13.5px] text-[#101C32] dark:text-white placeholder:text-[#64748B] focus:outline-none focus:ring-2 focus:ring-[#1A73E8] resize-none"
              />
            </section>

            {/* 4. Attach Photo (Optional) */}
            <section className="space-y-2">
              <h2 className="font-display font-semibold text-[14.5px] text-[#101C32] dark:text-white">
                4. Attach Photo <span className="font-normal text-[#5F6368] text-[13px]">(Optional)</span>
              </h2>
              <div className="grid grid-cols-2 gap-2.5">
                <label className="h-10 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] text-[#101C32] dark:text-white text-[13px] font-semibold flex items-center justify-center gap-2 hover:border-[#1A73E8] hover:bg-[#EBF3FF]/50 cursor-pointer transition-colors">
                  <ImageIcon className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
                  <span>Choose Photo</span>
                  <input
                    type="file"
                    accept="image/*"
                    onChange={handlePhotoUpload}
                    className="hidden"
                  />
                </label>
                <label className="h-10 px-3 rounded-xl bg-white dark:bg-[#131E2E] border border-[#D8E2EE] dark:border-[#25364E] text-[#101C32] dark:text-white text-[13px] font-semibold flex items-center justify-center gap-2 hover:border-[#1A73E8] hover:bg-[#EBF3FF]/50 cursor-pointer transition-colors">
                  <Camera className="w-4 h-4 text-[#0D56BE] dark:text-[#8AB4F8]" />
                  <span>Take Photo</span>
                  <input
                    type="file"
                    accept="image/*"
                    capture="environment"
                    onChange={handlePhotoUpload}
                    className="hidden"
                  />
                </label>
              </div>

              {photoDataUrl && (
                <div className="relative inline-block pt-1">
                  <img
                    src={photoDataUrl}
                    alt="Attached hazard preview"
                    className="w-28 h-20 rounded-xl object-cover border border-[#DCE6F3]"
                  />
                  <button
                    type="button"
                    onClick={() => setPhotoDataUrl(null)}
                    aria-label="Remove photo"
                    className="absolute -top-1 -right-2 w-6 h-6 rounded-full bg-[#C62828] text-white flex items-center justify-center shadow-sm cursor-pointer"
                  >
                    <X className="w-3.5 h-3.5" />
                  </button>
                </div>
              )}
            </section>

            {/* Primary Action Button: Review Report (No Emergency Card on this screen) */}
            <div className="pt-1">
              <button
                type="button"
                onClick={() => setShowReview(true)}
                className="w-full h-[48px] rounded-xl bg-[#0D56BE] hover:bg-[#0B439E] text-white font-display font-semibold text-[15px] shadow-[0_6px_16px_rgba(13,86,190,0.24)] transition-colors cursor-pointer"
              >
                Review Report
              </button>
            </div>
          </div>
        ) : (
          <section className="space-y-3 pt-1">
            {reports.length === 0 ? (
              <div className="bg-white dark:bg-[#131E2E] rounded-[16px] p-8 shadow-[0_4px_16px_rgba(0,0,0,0.04)] text-center space-y-2">
                <p className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                  No hazard reports yet
                </p>
                <p className="text-xs text-[#5F6368] dark:text-[#BDC1C6]">
                  Submitted reports are stored locally on this device and displayed on maps.
                </p>
                <button
                  type="button"
                  onClick={() => setTab('new')}
                  className="mt-2 h-10 px-5 rounded-xl bg-[#0D56BE] text-white text-sm font-semibold cursor-pointer"
                >
                  Create New Report
                </button>
              </div>
            ) : (
              reports.map((report) => {
                const cat = getHazardCategory(report.hazardType);
                return (
                  <div
                    key={report.reportId}
                    className="bg-white dark:bg-[#131E2E] rounded-[16px] p-4 shadow-[0_4px_16px_rgba(0,0,0,0.04)] flex items-start gap-3"
                  >
                    <HazardIsoIcon category={report.hazardType} size={42} />
                    <div className="min-w-0 flex-1">
                      <p className="font-display font-semibold text-[14.5px] text-[#101C32] dark:text-white">
                        {cat.label}
                      </p>
                      <p className="text-xs text-[#5F6368] dark:text-[#BDC1C6] truncate">
                        {report.locationName} · {formatRelativeAge(report.createdAtMillis)}
                      </p>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] mt-1 line-clamp-2">
                        {report.description}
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
                      className="p-2 rounded-lg text-[#C62828] hover:bg-[#FEE4E2] dark:hover:bg-[#3D1A18] cursor-pointer shrink-0"
                    >
                      <Trash2 className="w-4 h-4" />
                    </button>
                  </div>
                );
              })
            )}
          </section>
        )}
      </div>

      {/* Review Report Confirmation Modal Sheet */}
      {showReview && (
        <div className="fixed inset-0 z-[700] bg-black/50 backdrop-blur-xs flex items-end sm:items-center justify-center p-4">
          <div className="w-full max-w-md bg-white dark:bg-[#131E2E] rounded-[20px] p-5 shadow-2xl space-y-4">
            <div className="flex items-center justify-between">
              <h3 className="font-display font-bold text-lg text-[#101C32] dark:text-white">
                Review Report
              </h3>
              <button
                type="button"
                onClick={() => setShowReview(false)}
                aria-label="Close"
                className="w-9 h-9 rounded-full hover:bg-[#F4F6FA] dark:hover:bg-[#1B293D] flex items-center justify-center cursor-pointer"
              >
                <X className="w-5 h-5 text-[#5F6368]" />
              </button>
            </div>

            <div className="flex items-center gap-3 p-3.5 rounded-[14px] bg-[#EBF3FF] dark:bg-[#162B4D]">
              <HazardIsoIcon category={selectedCat} size={46} />
              <div>
                <p className="font-display font-bold text-[15px] text-[#0D47A1] dark:text-white">
                  {selectedDef.label}
                </p>
                <p className="text-xs text-[#5F6368] dark:text-[#CBD5E1]">
                  {selectedDef.severity === 'HIGH_RISK' ? 'High risk hazard' : 'Caution advisory'}
                </p>
              </div>
            </div>

            <div className="space-y-2 text-[13.5px]">
              <p className="text-[#101C32] dark:text-white">
                <span className="font-semibold text-[#5F6368]">Location: </span>
                {locationName.trim() || 'Current / default coordinates'}
              </p>
              <p className="text-[#101C32] dark:text-white">
                <span className="font-semibold text-[#5F6368]">Details: </span>
                {description.trim() || selectedDef.shortDescription}
              </p>
              {photoDataUrl && (
                <img
                  src={photoDataUrl}
                  alt="Hazard review"
                  className="w-full h-32 rounded-xl object-cover mt-1"
                />
              )}
            </div>

            <div className="flex items-center gap-3 pt-1">
              <button
                type="button"
                onClick={() => setShowReview(false)}
                className="flex-1 h-11 rounded-xl bg-white dark:bg-[#172233] border border-[#DCE6F3] dark:border-[#2C4466] text-[#101C32] dark:text-white font-display font-semibold text-sm cursor-pointer"
              >
                Edit
              </button>
              <button
                type="button"
                onClick={handleConfirmReport}
                className="flex-1 h-11 rounded-xl bg-[#0D56BE] hover:bg-[#0B439E] text-white font-display font-semibold text-sm shadow-sm cursor-pointer"
              >
                Submit Report
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
