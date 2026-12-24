import { ChangeEvent, useState } from 'react';
import {
  Camera,
  Crosshair,
  History,
  Map as MapIcon,
  Pencil,
  PlusCircle,
  Trash2,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import {
  GeoPoint,
  getHazardMeta,
  HAZARD_CATEGORIES,
  HazardCategory,
  HazardReport,
} from '../types/models';
import { HazardBadgeIcon } from '../components/Common';
import {
  PrimaryButton,
  ScreenHeader,
  SecondaryButton,
  SegmentedTabs,
  SurfaceCard,
} from '../components/DesignSystem';
import { PremiumIllustration, PremiumStatePanel } from '../components/PremiumIcons';
import { ContextRouteMap } from '../components/ContextRouteMap';
import { formatRelativeAge } from '../lib/formatters';

export function ReportHazardScreen() {
  const {
    hazards,
    addHazardReport,
    updateHazardDescription,
    deleteHazardReport,
    userGpsLocation,
    refreshGpsLocation,
    mapCenter,
    settings,
    showToast,
  } = useApp();

  const [tab, setTab] = useState<'new' | 'history'>('new');
  const [selectedType, setSelectedType] = useState<HazardCategory>('pothole');
  const [description, setDescription] = useState('');
  const [locationName, setLocationName] = useState('');
  const [coords, setCoords] = useState<GeoPoint | null>(userGpsLocation);
  const [photoDataUrl, setPhotoDataUrl] = useState<string | null>(null);
  const [showMapPicker, setShowMapPicker] = useState(false);
  const [pickerCenter, setPickerCenter] = useState<GeoPoint>(
    userGpsLocation ?? {
      latitude: mapCenter.latitude || 20.5937,
      longitude: mapCenter.longitude || 78.9629,
    }
  );
  const [editingReport, setEditingReport] = useState<HazardReport | null>(null);
  const [editText, setEditText] = useState('');

  const selectedMeta = getHazardMeta(selectedType);

  const handlePhotoUpload = (e: ChangeEvent<HTMLInputElement>) => {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      if (typeof reader.result === 'string') setPhotoDataUrl(reader.result);
    };
    reader.readAsDataURL(file);
  };

  const handleSubmit = () => {
    addHazardReport({
      hazardType: selectedType,
      description: description.trim() || selectedMeta.shortDescription,
      latitude: coords?.latitude ?? userGpsLocation?.latitude ?? null,
      longitude: coords?.longitude ?? userGpsLocation?.longitude ?? null,
      locationName:
        locationName.trim() ||
        (coords
          ? `${coords.latitude.toFixed(4)}, ${coords.longitude.toFixed(4)}`
          : 'Current area'),
      photoDataUrl,
    });
    setDescription('');
    setLocationName('');
    setPhotoDataUrl(null);
    setTab('history');
  };

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Road Hazard Reports"
        subtitle="Help keep Indian corridors safer with community alerts"
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 sm:p-6 flex flex-col gap-5">
          <div className="max-w-md">
            <SegmentedTabs
              value={tab}
              onChange={setTab}
              options={[
                { id: 'new', label: 'New Report', icon: <PlusCircle className="w-4 h-4" /> },
                {
                  id: 'history',
                  label: `History (${hazards.length})`,
                  icon: <History className="w-4 h-4" />,
                },
              ]}
            />
          </div>

          {tab === 'new' ? (
            <div className="grid grid-cols-1 lg:grid-cols-[1.3fr_1fr] gap-5 items-start">
              <div className="flex flex-col gap-4">
                <SurfaceCard padding="p-4" className="flex items-center gap-4 bg-[#f4f7fc] dark:bg-[#162233]">
                  <PremiumIllustration
                    asset="hazardReport"
                    alt="Report Road Hazard"
                    containerClassName="w-20 h-20 shrink-0 cr-shadow-sm"
                  />
                  <div className="min-w-0 flex-1">
                    <h2 className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                      Select Hazard Category
                    </h2>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5 leading-relaxed">
                      Choose from 13 road safety categories to warn nearby drivers and riders.
                    </p>
                  </div>
                </SurfaceCard>

                <div className="grid grid-cols-2 sm:grid-cols-3 gap-2.5">
                  {HAZARD_CATEGORIES.map((cat) => {
                    const active = selectedType === cat.id;
                    return (
                      <button
                        key={cat.id}
                        type="button"
                        onClick={() => setSelectedType(cat.id)}
                        className={`min-h-[64px] p-3 rounded-2xl border flex items-center gap-2.5 text-left cr-press cursor-pointer ${
                          active
                            ? 'bg-[#e8f0fe]/70 dark:bg-[#1a73e8]/18 border-[#1a73e8] dark:border-[#8ab4f8] cr-shadow-sm'
                            : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] hover:bg-[#f4f7fc] dark:hover:bg-[#162233]'
                        }`}
                      >
                        <HazardBadgeIcon category={cat.id} size="sm" />
                        <span className="text-xs font-semibold leading-tight text-[#0f1e36] dark:text-[#f3f6fb]">
                          {cat.shortLabel}
                        </span>
                      </button>
                    );
                  })}
                </div>
              </div>

              <SurfaceCard padding="p-5" className="flex flex-col gap-4 lg:sticky lg:top-6">
                <div className="flex items-center gap-3 pb-3 border-b border-[#e3e8f0] dark:border-[#1f2e42]">
                  <HazardBadgeIcon category={selectedType} size="md" />
                  <div className="min-w-0">
                    <p className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                      {selectedMeta.label}
                    </p>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                      {selectedMeta.shortDescription}
                    </p>
                  </div>
                </div>

                <section className="flex flex-col gap-2">
                  <label className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                    Location
                  </label>
                  <input
                    type="text"
                    value={locationName}
                    onChange={(e) => setLocationName(e.target.value)}
                    placeholder="Road name or landmark"
                    className="w-full h-11 px-3.5 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm focus:bg-white dark:focus:bg-[#111b29] focus:border-[#1a73e8]"
                  />
                  <div className="flex flex-wrap gap-2">
                    <SecondaryButton
                      onClick={() => {
                        refreshGpsLocation(false, false);
                        if (userGpsLocation) {
                          setCoords(userGpsLocation);
                          setLocationName(
                            `GPS (${userGpsLocation.latitude.toFixed(4)}, ${userGpsLocation.longitude.toFixed(4)})`
                          );
                          showToast('Attached current GPS location');
                        } else {
                          showToast('Requesting GPS location...');
                        }
                      }}
                      className="h-9 px-3 text-xs"
                    >
                      <Crosshair className="w-3.5 h-3.5 text-[#1a73e8] dark:text-[#8ab4f8]" /> Use GPS
                    </SecondaryButton>
                    <SecondaryButton
                      onClick={() => setShowMapPicker(true)}
                      className="h-9 px-3 text-xs"
                    >
                      <MapIcon className="w-3.5 h-3.5 text-[#1a73e8] dark:text-[#8ab4f8]" /> Pin on Map
                    </SecondaryButton>
                  </div>
                </section>

                <section className="flex flex-col gap-2">
                  <label className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                    Details
                  </label>
                  <textarea
                    value={description}
                    onChange={(e) => setDescription(e.target.value)}
                    rows={3}
                    placeholder="Add details about severity, lane blockage, or lighting..."
                    className="w-full p-3.5 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm focus:bg-white dark:focus:bg-[#111b29] focus:border-[#1a73e8] resize-none"
                  />
                </section>

                <section className="flex flex-col gap-2">
                  <label className="text-xs font-semibold text-[#566070] dark:text-[#aeb8c7]">
                    Optional Photo
                  </label>
                  <label className="inline-flex items-center justify-center gap-2 px-4 h-11 rounded-xl border border-dashed border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-xs font-semibold text-[#1a73e8] dark:text-[#8ab4f8] cursor-pointer hover:border-[#1a73e8] transition-colors">
                    <Camera className="w-4 h-4" />
                    {photoDataUrl ? 'Replace Photo' : 'Attach Photo'}
                    <input
                      type="file"
                      accept="image/*"
                      onChange={handlePhotoUpload}
                      className="hidden"
                    />
                  </label>
                  {photoDataUrl && (
                    <img
                      src={photoDataUrl}
                      alt="Hazard preview"
                      className="w-full h-36 object-cover rounded-xl border border-[#e3e8f0] dark:border-[#1f2e42]"
                    />
                  )}
                </section>

                <PrimaryButton onClick={handleSubmit} className="w-full mt-1">
                  Save Hazard Report
                </PrimaryButton>
              </SurfaceCard>
            </div>
          ) : hazards.length === 0 ? (
            <div className="max-w-lg">
              <PremiumStatePanel
                icon="state_empty_hazards"
                raster="hazardReport"
                title="No Hazards Reported Yet"
                description="Submit a pothole, roadworks, waterlogging, or blockage report to alert travellers along this corridor."
                actionLabel="Create Report"
                onAction={() => setTab('new')}
              />
            </div>
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              {hazards.map((h) => {
                const meta = getHazardMeta(h.hazardType);
                return (
                  <SurfaceCard key={h.reportId} className="flex flex-col gap-2.5">
                    <div className="flex items-start gap-3">
                      <HazardBadgeIcon category={h.hazardType} />
                      <div className="flex-1 min-w-0">
                        <p className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                          {meta.label}
                        </p>
                        <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                          {h.locationName} · {formatRelativeAge(h.createdAtMillis)}
                        </p>
                      </div>
                      <button
                        type="button"
                        onClick={() => {
                          setEditingReport(h);
                          setEditText(h.description);
                        }}
                        aria-label="Edit report"
                        className="w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#f4f7fc] dark:hover:bg-[#162233] hover:text-[#1a73e8] cursor-pointer"
                      >
                        <Pencil className="w-4 h-4" />
                      </button>
                      <button
                        type="button"
                        onClick={() => deleteHazardReport(h.reportId)}
                        aria-label="Delete report"
                        className="w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#fef2f2] dark:hover:bg-[#d32f2f]/15 hover:text-[#d32f2f] cursor-pointer"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                    <p className="text-sm text-[#1c2431] dark:text-[#edf1f7] leading-relaxed">
                      {h.description}
                    </p>
                    {h.photoDataUrl && (
                      <img
                        src={h.photoDataUrl}
                        alt="Attached hazard"
                        className="w-full h-36 object-cover rounded-xl border border-[#e3e8f0] dark:border-[#1f2e42]"
                      />
                    )}
                    <p className="text-[11px] font-medium text-[#737e8f] dark:text-[#8a96a8] mt-auto">
                      {h.syncStatusLabel}
                    </p>
                  </SurfaceCard>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Pin Hazard Location Modal */}
      {showMapPicker && (
        <div className="fixed inset-0 z-30 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-w-lg rounded-3xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] p-5 flex flex-col gap-3.5 cr-shadow-float">
            <h3 className="text-base font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              Pin Hazard Location
            </h3>
            <div className="h-[300px] rounded-2xl overflow-hidden border border-[#e3e8f0] dark:border-[#1f2e42]">
              <ContextRouteMap
                center={pickerCenter}
                zoom={12}
                userGpsLocation={userGpsLocation}
                showOsmTiles={settings.showOsmTiles}
                isPickerMode
                onViewportChanged={(c) => setPickerCenter(c)}
              />
            </div>
            <div className="flex gap-2.5 justify-end">
              <SecondaryButton onClick={() => setShowMapPicker(false)} className="h-10 px-4 text-xs">
                Cancel
              </SecondaryButton>
              <PrimaryButton
                onClick={() => {
                  setCoords(pickerCenter);
                  setLocationName(
                    `Pinned (${pickerCenter.latitude.toFixed(4)}, ${pickerCenter.longitude.toFixed(4)})`
                  );
                  setShowMapPicker(false);
                }}
                className="h-10 px-4 text-xs"
              >
                Confirm Location
              </PrimaryButton>
            </div>
          </div>
        </div>
      )}

      {/* Edit Report Modal */}
      {editingReport && (
        <div className="fixed inset-0 z-30 bg-black/50 backdrop-blur-sm flex items-center justify-center p-4">
          <div className="w-full max-w-md rounded-3xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] p-5 flex flex-col gap-3.5 cr-shadow-float">
            <h3 className="text-base font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
              Edit Hazard Details
            </h3>
            <textarea
              value={editText}
              onChange={(e) => setEditText(e.target.value)}
              rows={3}
              className="w-full p-3.5 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-[#f4f7fc] dark:bg-[#162233] text-sm resize-none"
            />
            <div className="flex gap-2.5 justify-end">
              <SecondaryButton onClick={() => setEditingReport(null)} className="h-10 px-4 text-xs">
                Cancel
              </SecondaryButton>
              <PrimaryButton
                onClick={() => {
                  updateHazardDescription(editingReport.reportId, editText);
                  setEditingReport(null);
                }}
                className="h-10 px-4 text-xs"
              >
                Save Changes
              </PrimaryButton>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
