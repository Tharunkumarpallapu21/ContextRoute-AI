import React, { useEffect, useMemo, useState } from 'react';
import {
  ArrowLeft,
  Bookmark,
  BookmarkCheck,
  Search,
  Share2,
  Navigation,
  MapPin,
  X,
  SlidersHorizontal,
  Compass,
  RefreshCw,
} from 'lucide-react';
import type {
  Destination,
  ExploreCategoryId,
  GeoPoint,
  IndiaRegion,
  ManualCityLocation,
  NearbyFacilityCategoryId,
} from '../types';
import { INDIA_REGION_LABEL } from '../types';
import {
  DESTINATIONS,
  EXPLORE_CATEGORIES,
  MANUAL_CITIES,
  NEARBY_FACILITY_CATEGORIES,
  NEARBY_PLACES,
  getDestinationById,
  getDestinationsByCategory,
  getExploreCategory,
} from '../data/catalog';
import { distanceInKm, formatDistanceKm } from '../utils/formatters';
import { fetchOverpassNearby } from '../services/providers';
import { Iso3DAsset } from '../data/iconRegistry';
const PRIMARY_EXPLORE_CATEGORY_IDS: ExploreCategoryId[] = [
  'tourist_places',
  'temples_pilgrimage',
  'hill_stations',
  'beaches',
  'waterfalls',
  'historical_places',
  'forts_heritage',
  'nature_wildlife',
  'lakes_parks',
  'weekend_getaways',
  'family_destinations',
  'nearby_places',
];

const REGION_CHIPS: { id: IndiaRegion; label: string }[] = [
  { id: 'NORTH', label: 'North India' },
  { id: 'SOUTH', label: 'South India' },
  { id: 'WEST', label: 'West India' },
  { id: 'EAST', label: 'East India' },
];

/* ── Explore Home (High-fidelity upgrade) ── */
export const ExploreHomeScreen: React.FC<{
  savedIds: string[];
  displayName: string;
  avatarColorIndex: number;
  photoDataUrl: string;
  onToggleSave: (id: string) => void;
  onOpenCategory: (id: ExploreCategoryId) => void;
  onOpenDestination: (id: string) => void;
  onOpenNearby: () => void;
  onOpenProfile: () => void;
}> = ({
  savedIds,
  displayName,
  photoDataUrl,
  onToggleSave,
  onOpenCategory,
  onOpenDestination,
  onOpenNearby,
  onOpenProfile,
}) => {
  const [query, setQuery] = useState('');
  const [selectedRegion, setSelectedRegion] = useState<IndiaRegion | null>(null);

  const primaryCategories = useMemo(
    () =>
      PRIMARY_EXPLORE_CATEGORY_IDS.map((id) =>
        EXPLORE_CATEGORIES.find((c) => c.id === id)
      ).filter((c): c is (typeof EXPLORE_CATEGORIES)[number] => Boolean(c)),
    []
  );

  const featuredDestinations = useMemo(() => {
    const priorityIds = ['dest_taj_mahal', 'dest_munnar', 'dest_hampi', 'dest_jaipur', 'dest_varanasi'];
    const ordered = priorityIds
      .map((id) => DESTINATIONS.find((d) => d.destinationId === id))
      .filter((d): d is Destination => Boolean(d));
    return ordered.length > 0 ? ordered : DESTINATIONS.slice(0, 5);
  }, []);

  const regionDestinations = useMemo(() => {
    if (!selectedRegion) return [];
    return DESTINATIONS.filter((d) => d.region === selectedRegion).slice(0, 6);
  }, [selectedRegion]);

  const initialLetter = (displayName.trim()[0] || 'T').toUpperCase();

  const searchResults = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return null;
    const cats = EXPLORE_CATEGORIES.filter(
      (c) => c.title.toLowerCase().includes(q) || c.subtitle.toLowerCase().includes(q)
    );
    const dests = DESTINATIONS.filter(
      (d) =>
        d.destinationName.toLowerCase().includes(q) ||
        d.city.toLowerCase().includes(q) ||
        d.state.toLowerCase().includes(q) ||
        d.shortIntroduction.toLowerCase().includes(q)
    );
    return { cats, dests };
  }, [query]);

  return (
    <div className="flex flex-col h-full overflow-y-auto cr-scroll bg-[#F5F7FA] dark:bg-[#0D1520] pb-32">
      {/* Seamless Continuous Royal Blue Header */}
      <div className="relative overflow-hidden cr-seamless-header px-5 pt-6 pb-14 shrink-0">
        <img
          src="/assets/img_dest_taj_mahal.jpg"
          alt=""
          aria-hidden="true"
          referrerPolicy="no-referrer"
          className="absolute inset-0 w-full h-full object-cover object-center opacity-60"
        />
        <div className="absolute inset-0 cr-explore-overlay" />
        <div className="absolute inset-x-0 bottom-0 h-8 bg-gradient-to-b from-transparent to-[#F5F7FA]/35 dark:to-[#0D1520]/50 pointer-events-none" />

        <div className="relative max-w-4xl mx-auto">
          <div className="flex items-start justify-between gap-3">
            <div className="space-y-1">
              <div className="font-display text-[19px] leading-tight tracking-tight drop-shadow-xs">
                <span className="font-bold text-white">ContextRoute </span>
                <span className="font-medium text-[#8EC5FF]">AI</span>
              </div>
              <h1 className="font-display font-bold text-[32px] leading-tight text-white tracking-tight pt-0.5 drop-shadow-xs">
                Explore
              </h1>
            </div>

            <button
              type="button"
              onClick={onOpenProfile}
              aria-label="Open Profile"
              className="w-11 h-11 rounded-full bg-white text-[#0D47A1] shadow-[0_4px_14px_rgba(13,71,161,0.28)] flex items-center justify-center font-display font-bold text-base overflow-hidden shrink-0 cursor-pointer hover:scale-105 transition-transform"
            >
              {photoDataUrl ? (
                <img
                  src={photoDataUrl}
                  alt={displayName || 'Profile'}
                  referrerPolicy="no-referrer"
                  className="w-full h-full object-cover"
                />
              ) : (
                <span>{initialLetter}</span>
              )}
            </button>
          </div>
        </div>
      </div>

      {/* Elevated White Pill-Shaped Search Bar */}
      <div className="relative z-10 max-w-4xl w-full mx-auto px-5 -mt-7">
        <div className="flex items-center gap-3 bg-white dark:bg-[#131E2E] rounded-full px-5 py-3.5 shadow-[0_8px_24px_rgba(13,71,161,0.14)]">
          <Search className="w-5 h-5 text-[#1A73E8] dark:text-[#8AB4F8] shrink-0" strokeWidth={2.3} />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search destinations or places"
            className="flex-1 bg-transparent text-[15px] text-[#101C32] dark:text-white placeholder:text-[#5F6368] dark:placeholder:text-[#94A3B8] focus:outline-none"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="p-1 text-[#5F6368] hover:text-[#101C32] dark:hover:text-white cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      {/* Main Content */}
      <div className="max-w-4xl mx-auto w-full px-5 pt-6 space-y-7">
        {searchResults ? (
          <section className="space-y-4">
            <div className="flex items-center justify-between">
              <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                Search Results ({searchResults.cats.length + searchResults.dests.length})
              </h2>
              <button
                type="button"
                onClick={() => setQuery('')}
                className="text-xs font-semibold text-[#1A73E8] dark:text-[#8AB4F8] hover:underline cursor-pointer"
              >
                Clear search
              </button>
            </div>

            {searchResults.cats.length === 0 && searchResults.dests.length === 0 ? (
              <div className="py-10 bg-white dark:bg-[#131E2E] rounded-[16px] shadow-[0_4px_16px_rgba(0,0,0,0.04)] text-center space-y-1">
                <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                  No matching places found
                </p>
                <p className="text-xs text-[#5F6368] dark:text-[#BDC1C6]">
                  Try searching an Indian city, temple, hill station, beach, waterfall, or fort.
                </p>
              </div>
            ) : (
              <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5">
                {searchResults.dests.map((dest) => (
                  <DestinationCard
                    key={dest.destinationId}
                    dest={dest}
                    isSaved={savedIds.includes(dest.destinationId)}
                    onToggleSave={() => onToggleSave(dest.destinationId)}
                    onOpen={() => onOpenDestination(dest.destinationId)}
                  />
                ))}
                {searchResults.cats.map((cat) => (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() =>
                      cat.id === 'nearby_places' ? onOpenNearby() : onOpenCategory(cat.id)
                    }
                    className="group relative aspect-[4/3.2] rounded-[16px] overflow-hidden text-left shadow-[0_4px_16px_rgba(0,0,0,0.06)] cursor-pointer"
                  >
                    <img
                      src={cat.imageUrl}
                      alt={cat.title}
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/15 to-transparent" />
                    <span className="absolute bottom-3 left-3.5 right-3 font-display font-semibold text-[15px] leading-snug text-white">
                      {cat.title}
                    </span>
                  </button>
                ))}
              </div>
            )}
          </section>
        ) : (
          <>
            {/* Discover by Category: 12 Real Photo Cards */}
            <section className="space-y-3.5">
              <h2 className="font-display font-bold text-[20px] tracking-tight text-[#1A1A1A] dark:text-white">
                Discover by Category
              </h2>
              <div className="grid grid-cols-2 sm:grid-cols-3 md:grid-cols-4 gap-3.5">
                {primaryCategories.map((cat) => (
                  <button
                    key={cat.id}
                    type="button"
                    onClick={() =>
                      cat.id === 'nearby_places' ? onOpenNearby() : onOpenCategory(cat.id)
                    }
                    className="group relative aspect-[4/3.35] rounded-[16px] overflow-hidden text-left shadow-[0_4px_16px_rgba(0,0,0,0.08)] bg-[#E8F0FA] dark:bg-[#1B293D] cursor-pointer active:scale-[0.98] transition-transform focus:outline-none focus-visible:ring-2 focus-visible:ring-[#1A73E8]"
                  >
                    <img
                      src={cat.imageUrl}
                      alt={cat.title}
                      referrerPolicy="no-referrer"
                      className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                    />
                    <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/20 to-transparent" />
                    <span className="absolute bottom-3 left-3.5 right-3 font-display font-bold text-[14.5px] leading-tight text-white drop-shadow-sm">
                      {cat.title}
                    </span>
                  </button>
                ))}
              </div>
            </section>

            {/* Featured Destinations: Horizontal Scroll Cards */}
            <section className="space-y-3.5">
              <div className="flex items-center justify-between">
                <h2 className="font-display font-bold text-[20px] tracking-tight text-[#1A1A1A] dark:text-white">
                  Featured Destinations
                </h2>
                <button
                  type="button"
                  onClick={() => onOpenCategory('tourist_places')}
                  className="text-xs font-semibold text-[#1A73E8] dark:text-[#8AB4F8] hover:underline cursor-pointer"
                >
                  See all
                </button>
              </div>

              <div className="flex gap-3.5 overflow-x-auto no-scrollbar pb-1 -mx-5 px-5 snap-x">
                {featuredDestinations.map((dest) => {
                  const isSaved = savedIds.includes(dest.destinationId);
                  return (
                    <article
                      key={dest.destinationId}
                      onClick={() => onOpenDestination(dest.destinationId)}
                      className="group relative w-[252px] sm:w-[272px] shrink-0 snap-start rounded-[16px] overflow-hidden bg-white dark:bg-[#131E2E] shadow-[0_4px_16px_rgba(0,0,0,0.06)] cursor-pointer transition-transform active:scale-[0.99]"
                    >
                      <div className="relative h-[162px] bg-[#E8F0FA] dark:bg-[#1B293D] overflow-hidden">
                        <img
                          src={dest.images[0]}
                          alt={dest.destinationName}
                          referrerPolicy="no-referrer"
                          className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
                        />
                        <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/15 to-transparent" />
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            onToggleSave(dest.destinationId);
                          }}
                          aria-label={isSaved ? 'Remove from saved places' : 'Save place'}
                          className="absolute top-2.5 right-2.5 w-9 h-9 rounded-full bg-black/40 backdrop-blur-xs text-white flex items-center justify-center hover:bg-black/60 transition-colors cursor-pointer"
                        >
                          {isSaved ? (
                            <BookmarkCheck className="w-4 h-4 text-[#8EC5FF]" />
                          ) : (
                            <Bookmark className="w-4 h-4" />
                          )}
                        </button>
                        <div className="absolute bottom-3 left-3.5 right-3.5 text-white">
                          <h3 className="font-display font-bold text-[16px] leading-snug line-clamp-1">
                            {dest.destinationName}
                          </h3>
                          <p className="text-[12.5px] text-white/90 flex items-center gap-1 mt-0.5 truncate">
                            <MapPin className="w-3.5 h-3.5 shrink-0" />
                            <span className="truncate">
                              {dest.city}, {dest.state}
                            </span>
                          </p>
                        </div>
                      </div>
                    </article>
                  );
                })}
              </div>
            </section>

            {/* More to Discover: Horizontal Region Pill Chips */}
            <section className="space-y-3.5">
              <h2 className="font-display font-bold text-[19px] tracking-tight text-[#101C32] dark:text-white">
                More to Discover
              </h2>
              <div className="flex gap-2.5 overflow-x-auto no-scrollbar pb-1 -mx-5 px-5">
                {REGION_CHIPS.map((chip) => {
                  const active = selectedRegion === chip.id;
                  return (
                    <button
                      key={chip.id}
                      type="button"
                      onClick={() => setSelectedRegion((prev) => (prev === chip.id ? null : chip.id))}
                      className={`h-11 px-4 rounded-full text-[13.5px] font-semibold inline-flex items-center gap-2 whitespace-nowrap shrink-0 transition-all cursor-pointer shadow-[0_2px_10px_rgba(0,0,0,0.04)] ${
                        active
                          ? 'bg-[#1A73E8] text-white shadow-[0_4px_14px_rgba(26,115,232,0.28)]'
                          : 'bg-white dark:bg-[#131E2E] text-[#101C32] dark:text-white border border-[#DCE6F3] dark:border-[#25364E] hover:border-[#1A73E8]'
                      }`}
                    >
                      <Compass
                        className={`w-4 h-4 ${
                          active ? 'text-white' : 'text-[#1A73E8] dark:text-[#8AB4F8]'
                        }`}
                      />
                      <span>{chip.label}</span>
                    </button>
                  );
                })}
              </div>

              {selectedRegion && (
                <div className="grid grid-cols-1 sm:grid-cols-2 gap-3.5 pt-1">
                  {regionDestinations.map((dest) => (
                    <DestinationCard
                      key={dest.destinationId}
                      dest={dest}
                      isSaved={savedIds.includes(dest.destinationId)}
                      onToggleSave={() => onToggleSave(dest.destinationId)}
                      onOpen={() => onOpenDestination(dest.destinationId)}
                    />
                  ))}
                </div>
              )}
            </section>
          </>
        )}
      </div>
    </div>
  );
};

const DestinationCard: React.FC<{
  dest: Destination;
  isSaved: boolean;
  distanceKm?: number | null;
  onToggleSave: () => void;
  onOpen: () => void;
}> = ({ dest, isSaved, distanceKm, onToggleSave, onOpen }) => (
  <article
    onClick={onOpen}
    className="group bg-white dark:bg-[#131E2E] rounded-2xl overflow-hidden border border-[#C9D8ED] dark:border-[#25364E] hover:border-[#005BDB] transition-colors cursor-pointer flex flex-col"
  >
    <div className="relative aspect-[4/3] overflow-hidden bg-[#E8F0FA] dark:bg-[#1B293D]">
      <img
        src={dest.images[0]}
        alt={dest.destinationName}
        className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-300"
      />
      <button
        type="button"
        onClick={(e) => {
          e.stopPropagation();
          onToggleSave();
        }}
        aria-label={isSaved ? 'Remove from saved places' : 'Save place'}
        className="absolute top-2.5 right-2.5 w-9 h-9 rounded-full bg-black/45 text-white flex items-center justify-center hover:bg-black/65 transition-colors cursor-pointer"
      >
        {isSaved ? (
          <BookmarkCheck className="w-4 h-4 text-[#9CCAFF]" />
        ) : (
          <Bookmark className="w-4 h-4" />
        )}
      </button>
    </div>
    <div className="p-3.5 flex-1 flex flex-col gap-1">
      <p className="text-[11px] text-[#465873] dark:text-[#BDC1C6] truncate">
        {dest.city}, {dest.state}
        {distanceKm != null ? ` · ${formatDistanceKm(distanceKm)}` : ''}
      </p>
      <h3 className="font-display font-semibold text-sm text-[#101C32] dark:text-white line-clamp-1">
        {dest.destinationName}
      </h3>
      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] line-clamp-2 mt-0.5">
        {dest.shortIntroduction}
      </p>
    </div>
  </article>
);

/* ── Category Results (Screen 13) ── */
export const CategoryResultsScreen: React.FC<{
  categoryId: ExploreCategoryId;
  savedIds: string[];
  userGpsLocation: GeoPoint | null;
  onBack: () => void;
  onToggleSave: (id: string) => void;
  onOpenDestination: (id: string) => void;
}> = ({ categoryId, savedIds, userGpsLocation, onBack, onToggleSave, onOpenDestination }) => {
  const category = getExploreCategory(categoryId);
  const [regionFilter, setRegionFilter] = useState<IndiaRegion | 'ALL'>('ALL');
  const [familyOnly, setFamilyOnly] = useState(false);
  const [sortBy, setSortBy] = useState<'name' | 'distance'>('name');
  const [query, setQuery] = useState('');

  const items = useMemo(() => {
    let list = getDestinationsByCategory(categoryId);
    if (regionFilter !== 'ALL') list = list.filter((d) => d.region === regionFilter);
    if (familyOnly) list = list.filter((d) => d.isFamilyFriendly);
    const q = query.trim().toLowerCase();
    if (q) {
      list = list.filter(
        (d) =>
          d.destinationName.toLowerCase().includes(q) ||
          d.city.toLowerCase().includes(q) ||
          d.state.toLowerCase().includes(q)
      );
    }
    return [...list].sort((a, b) => {
      if (sortBy === 'distance' && userGpsLocation) {
        return (
          distanceInKm(userGpsLocation.latitude, userGpsLocation.longitude, a.latitude, a.longitude) -
          distanceInKm(userGpsLocation.latitude, userGpsLocation.longitude, b.latitude, b.longitude)
        );
      }
      return a.destinationName.localeCompare(b.destinationName);
    });
  }, [categoryId, regionFilter, familyOnly, query, sortBy, userGpsLocation]);

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-4 py-3 shrink-0">
        <div className="max-w-6xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer shrink-0"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display font-semibold text-lg truncate">{category.title}</h1>
            <p className="text-xs text-[#EAF3FF] truncate">{category.subtitle}</p>
          </div>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-6xl mx-auto p-4 pb-12 space-y-4">
          {/* Search + Filter Controls */}
          <div className="bg-white dark:bg-[#131E2E] rounded-2xl p-3.5 border border-[#C9D8ED] dark:border-[#25364E] space-y-3">
            <div className="flex flex-wrap items-center gap-2.5">
              <div className="flex-1 min-w-[200px] flex items-center gap-2 px-3 py-2 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E]">
                <Search className="w-4 h-4 text-[#7285A0]" />
                <input
                  type="text"
                  value={query}
                  onChange={(e) => setQuery(e.target.value)}
                  placeholder={`Search in ${category.title}`}
                  className="flex-1 bg-transparent text-xs text-[#101C32] dark:text-white focus:outline-none"
                />
              </div>

              <select
                value={regionFilter}
                onChange={(e) => setRegionFilter(e.target.value as IndiaRegion | 'ALL')}
                className="h-9 px-3 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white"
              >
                <option value="ALL">All Regions</option>
                {(Object.keys(INDIA_REGION_LABEL) as IndiaRegion[]).map((r) => (
                  <option key={r} value={r}>
                    {INDIA_REGION_LABEL[r]}
                  </option>
                ))}
              </select>

              <button
                type="button"
                onClick={() => setFamilyOnly((v) => !v)}
                className={`h-9 px-3 rounded-xl text-xs font-medium border cursor-pointer ${
                  familyOnly
                    ? 'bg-[#005BDB] border-[#005BDB] text-white'
                    : 'bg-[#F5F8FC] dark:bg-[#1B293D] border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white'
                }`}
              >
                Family-friendly
              </button>

              <button
                type="button"
                onClick={() => setSortBy((s) => (s === 'name' ? 'distance' : 'name'))}
                className="h-9 px-3 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-xs font-semibold text-[#092C64] dark:text-white flex items-center gap-1.5 cursor-pointer"
              >
                <SlidersHorizontal className="w-3.5 h-3.5" />
                <span>Sort: {sortBy === 'name' ? 'A–Z' : 'Nearest'}</span>
              </button>
            </div>
          </div>

          {items.length === 0 ? (
            <div className="py-12 text-center space-y-2">
              <p className="font-semibold text-sm text-[#101C32] dark:text-white">
                No places match these filters
              </p>
              <button
                type="button"
                onClick={() => {
                  setRegionFilter('ALL');
                  setFamilyOnly(false);
                  setQuery('');
                }}
                className="text-xs font-semibold text-[#005BDB] dark:text-[#8AB4F8] hover:underline cursor-pointer"
              >
                Clear filters
              </button>
            </div>
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
              {items.map((dest) => (
                <DestinationCard
                  key={dest.destinationId}
                  dest={dest}
                  isSaved={savedIds.includes(dest.destinationId)}
                  distanceKm={
                    userGpsLocation
                      ? distanceInKm(
                          userGpsLocation.latitude,
                          userGpsLocation.longitude,
                          dest.latitude,
                          dest.longitude
                        )
                      : null
                  }
                  onToggleSave={() => onToggleSave(dest.destinationId)}
                  onOpen={() => onOpenDestination(dest.destinationId)}
                />
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

/* ── Destination Details (Screen 14) ── */
export const DestinationDetailsScreen: React.FC<{
  destinationId: string;
  isSaved: boolean;
  onBack: () => void;
  onToggleSave: (id: string) => void;
  onPlanRoute: (dest: Destination) => void;
  onFeedback: (msg: string) => void;
}> = ({ destinationId, isSaved, onBack, onToggleSave, onPlanRoute, onFeedback }) => {
  const dest = getDestinationById(destinationId);

  if (!dest) {
    return (
      <div className="p-8 text-center">
        <p className="text-sm">Destination not found.</p>
        <button type="button" onClick={onBack} className="mt-4 text-[#005BDB] font-semibold">
          Go Back
        </button>
      </div>
    );
  }

  const handleShare = async () => {
    const text = `${dest.destinationName} (${dest.city}, ${dest.state}) — ${dest.shortIntroduction}`;
    try {
      if (navigator.share) {
        await navigator.share({ title: dest.destinationName, text });
      } else {
        await navigator.clipboard.writeText(text);
        onFeedback('Destination details copied to clipboard.');
      }
    } catch {
      onFeedback('Share cancelled.');
    }
  };

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <div className="flex-1 overflow-y-auto cr-scroll pb-24">
        <div className="relative h-72 sm:h-80 bg-[#092C64]">
          <img
            src={dest.images[0]}
            alt={dest.destinationName}
            className="w-full h-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-black/75 via-black/25 to-black/35" />
          <div className="absolute top-3 inset-x-3 max-w-5xl mx-auto flex items-center justify-between">
            <button
              type="button"
              onClick={onBack}
              aria-label="Back"
              className="w-10 h-10 rounded-full bg-black/40 text-white flex items-center justify-center hover:bg-black/60 cursor-pointer"
            >
              <ArrowLeft className="w-5 h-5" />
            </button>
            <div className="flex items-center gap-2">
              <button
                type="button"
                onClick={handleShare}
                aria-label="Share destination"
                className="w-10 h-10 rounded-full bg-black/40 text-white flex items-center justify-center hover:bg-black/60 cursor-pointer"
              >
                <Share2 className="w-4 h-4" />
              </button>
              <button
                type="button"
                onClick={() => onToggleSave(dest.destinationId)}
                aria-label={isSaved ? 'Remove saved' : 'Save place'}
                className="w-10 h-10 rounded-full bg-black/40 text-white flex items-center justify-center hover:bg-black/60 cursor-pointer"
              >
                {isSaved ? (
                  <BookmarkCheck className="w-4 h-4 text-[#9CCAFF]" />
                ) : (
                  <Bookmark className="w-4 h-4" />
                )}
              </button>
            </div>
          </div>

          <div className="absolute bottom-4 inset-x-4 max-w-5xl mx-auto text-white">
            <p className="text-xs text-white/85">
              {dest.city}, {dest.state} · {INDIA_REGION_LABEL[dest.region]} · Local demo listing
            </p>
            <h1 className="font-display font-bold text-2xl sm:text-3xl mt-0.5">
              {dest.destinationName}
            </h1>
          </div>
        </div>

        <div className="max-w-5xl mx-auto p-4 space-y-5">
          <p className="text-sm leading-relaxed text-[#101C32] dark:text-[#F1F3F4]">
            {dest.description}
          </p>

          <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2.5">
            <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
              Highlights &amp; Main Attractions
            </h2>
            <ul className="space-y-1.5 text-sm text-[#465873] dark:text-[#BDC1C6] list-disc list-inside">
              {dest.highlights.map((h) => (
                <li key={h}>{h}</li>
              ))}
            </ul>
          </section>

          {dest.nearbyAttractions.length > 0 && (
            <section className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] space-y-2">
              <h2 className="font-display font-semibold text-base text-[#101C32] dark:text-white">
                Nearby Attractions
              </h2>
              <p className="text-sm text-[#465873] dark:text-[#BDC1C6]">
                {dest.nearbyAttractions.join(' · ')}
              </p>
            </section>
          )}

          {dest.travelNotes && (
            <section className="bg-[#EAF3FF] dark:bg-[#174EA6]/30 rounded-2xl p-4 border border-[#005BDB]/20 space-y-1">
              <h2 className="font-semibold text-sm text-[#092C64] dark:text-white">
                Travel Information
              </h2>
              <p className="text-xs text-[#465873] dark:text-[#EAF3FF]">{dest.travelNotes}</p>
            </section>
          )}
        </div>
      </div>

      <div className="p-4 bg-white dark:bg-[#131E2E] border-t border-[#C9D8ED] dark:border-[#25364E] shrink-0">
        <div className="max-w-5xl mx-auto flex gap-3">
          <button
            type="button"
            onClick={() => onToggleSave(dest.destinationId)}
            className="h-12 px-5 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-sm font-semibold text-[#101C32] dark:text-white flex items-center gap-2 cursor-pointer"
          >
            {isSaved ? <BookmarkCheck className="w-4 h-4 text-[#005BDB]" /> : <Bookmark className="w-4 h-4" />}
            <span>{isSaved ? 'Saved' : 'Save Place'}</span>
          </button>
          <button
            type="button"
            onClick={() => onPlanRoute(dest)}
            className="flex-1 h-12 rounded-xl bg-[#005BDB] text-white text-sm font-semibold flex items-center justify-center gap-2 hover:bg-[#092C64] transition-colors cursor-pointer"
          >
            <Navigation className="w-4 h-4" />
            <span>Plan Route</span>
          </button>
        </div>
      </div>
    </div>
  );
};

/* ── Nearby Places (Screen 15) ── */
export const NearbyPlacesScreen: React.FC<{
  userGpsLocation: GeoPoint | null;
  onBack: () => void;
  onPlanRouteToPoint: (label: string, point: GeoPoint, subtitle: string) => void;
}> = ({ userGpsLocation, onBack, onPlanRouteToPoint }) => {
  const [selectedCity, setSelectedCity] = useState<ManualCityLocation>(MANUAL_CITIES[0]);
  const [useGps, setUseGps] = useState<boolean>(Boolean(userGpsLocation));
  const [category, setCategory] = useState<NearbyFacilityCategoryId>('ALL');
  const [livePlaces, setLivePlaces] = useState<
    Array<{ id: string; name: string; subtitle: string; point: GeoPoint; source: string }>
  >([]);
  const [loadingLive, setLoadingLive] = useState(false);

  const referencePoint: GeoPoint =
    useGps && userGpsLocation
      ? userGpsLocation
      : { latitude: selectedCity.latitude, longitude: selectedCity.longitude };

  useEffect(() => {
    if (category === 'ALL') {
      setLivePlaces([]);
      return;
    }
    let cancelled = false;
    setLoadingLive(true);
    fetchOverpassNearby(referencePoint, category, 5000, 12).then((res) => {
      if (cancelled) return;
      setLoadingLive(false);
      if (res.ok) {
        setLivePlaces(
          res.places.map((p) => ({
            id: p.id,
            name: p.title,
            subtitle: p.subtitle,
            point: p.coordinates,
            source: 'Overpass OpenStreetMap',
          }))
        );
      } else {
        setLivePlaces([]);
      }
    });
    return () => {
      cancelled = true;
    };
  }, [category, referencePoint.latitude, referencePoint.longitude]);

  const demoFiltered = useMemo(() => {
    return NEARBY_PLACES.filter((p) => {
      if (category !== 'ALL' && p.category !== category) return false;
      const dist = distanceInKm(
        referencePoint.latitude,
        referencePoint.longitude,
        p.latitude,
        p.longitude
      );
      return dist <= 80;
    }).sort(
      (a, b) =>
        distanceInKm(referencePoint.latitude, referencePoint.longitude, a.latitude, a.longitude) -
        distanceInKm(referencePoint.latitude, referencePoint.longitude, b.latitude, b.longitude)
    );
  }, [category, referencePoint]);

  return (
    <div className="flex flex-col h-full bg-[#F5F8FC] dark:bg-[#0D1520]">
      <header className="cr-premium-header text-white px-4 py-3 shrink-0">
        <div className="max-w-5xl mx-auto flex items-center gap-3">
          <button
            type="button"
            onClick={onBack}
            aria-label="Back"
            className="w-10 h-10 rounded-full hover:bg-white/15 flex items-center justify-center cursor-pointer"
          >
            <ArrowLeft className="w-5 h-5" />
          </button>
          <div className="min-w-0 flex-1">
            <h1 className="font-display font-semibold text-lg truncate">Nearby Places</h1>
            <p className="text-xs text-[#EAF3FF] truncate">
              {useGps && userGpsLocation
                ? 'Using your GPS location'
                : `${selectedCity.cityName}, ${selectedCity.state}`}
            </p>
          </div>
        </div>
      </header>

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 pb-12 space-y-4">
          <div className="flex flex-wrap items-center gap-2.5 bg-white dark:bg-[#131E2E] rounded-2xl p-3.5 border border-[#C9D8ED] dark:border-[#25364E]">
            <select
              value={selectedCity.id}
              onChange={(e) => {
                const found = MANUAL_CITIES.find((c) => c.id === e.target.value);
                if (found) {
                  setSelectedCity(found);
                  setUseGps(false);
                }
              }}
              className="h-10 px-3 rounded-xl bg-[#F5F8FC] dark:bg-[#1B293D] border border-[#C9D8ED] dark:border-[#25364E] text-xs font-medium text-[#101C32] dark:text-white"
            >
              {MANUAL_CITIES.map((c) => (
                <option key={c.id} value={c.id}>
                  {c.cityName}, {c.state}
                </option>
              ))}
            </select>
            {userGpsLocation && (
              <button
                type="button"
                onClick={() => setUseGps(true)}
                className={`h-10 px-3.5 rounded-xl text-xs font-semibold cursor-pointer ${
                  useGps
                    ? 'bg-[#005BDB] text-white'
                    : 'bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-white'
                }`}
              >
                Use device location
              </button>
            )}
          </div>

          <div className="flex gap-2 overflow-x-auto pb-1">
            {NEARBY_FACILITY_CATEGORIES.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setCategory(c.id)}
                className={`px-3.5 py-2 rounded-xl text-xs font-semibold whitespace-nowrap shrink-0 cursor-pointer ${
                  category === c.id
                    ? 'bg-[#005BDB] text-white'
                    : 'bg-white dark:bg-[#131E2E] border border-[#C9D8ED] dark:border-[#25364E] text-[#101C32] dark:text-white'
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>

          {loadingLive && (
            <div className="flex items-center gap-2 text-xs text-[#465873] dark:text-[#BDC1C6] px-1">
              <RefreshCw className="w-3.5 h-3.5 animate-spin" />
              <span>Checking OpenStreetMap Overpass for nearby places...</span>
            </div>
          )}

          {livePlaces.length > 0 && (
            <section className="space-y-2">
              <p className="text-xs font-semibold text-[#465873] dark:text-[#BDC1C6] px-1">
                Live OpenStreetMap Results ({livePlaces.length})
              </p>
              <div className="space-y-2.5">
                {livePlaces.map((p) => (
                  <div
                    key={p.id}
                    className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex items-center justify-between gap-3"
                  >
                    <div className="min-w-0 flex-1">
                      <p className="text-sm font-semibold text-[#101C32] dark:text-white truncate">
                        {p.name}
                      </p>
                      <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate mt-0.5">
                        {p.subtitle} · {p.source}
                      </p>
                    </div>
                    <button
                      type="button"
                      onClick={() => onPlanRouteToPoint(p.name, p.point, p.subtitle)}
                      className="h-9 px-3.5 rounded-xl bg-[#005BDB] text-white text-xs font-semibold shrink-0 cursor-pointer"
                    >
                      Route
                    </button>
                  </div>
                ))}
              </div>
            </section>
          )}

          <section className="space-y-2">
            <p className="text-xs text-[#465873] dark:text-[#BDC1C6] px-1">
              Local demo results · Operating hours are not verified
            </p>
            {demoFiltered.length === 0 && livePlaces.length === 0 ? (
              <div className="py-10 text-center space-y-1 bg-white dark:bg-[#131E2E] rounded-2xl border border-[#C9D8ED] dark:border-[#25364E]">
                <Compass className="w-6 h-6 text-[#7285A0] mx-auto" />
                <p className="text-sm font-semibold text-[#101C32] dark:text-white">
                  No nearby demo facilities in this category
                </p>
                <p className="text-xs text-[#465873] dark:text-[#BDC1C6]">
                  Try another category or select a different Indian city.
                </p>
              </div>
            ) : (
              <div className="space-y-2.5">
                {demoFiltered.map((place) => {
                  const dist = distanceInKm(
                    referencePoint.latitude,
                    referencePoint.longitude,
                    place.latitude,
                    place.longitude
                  );
                  return (
                    <div
                      key={place.placeId}
                      className="bg-white dark:bg-[#131E2E] rounded-2xl p-4 border border-[#C9D8ED] dark:border-[#25364E] flex items-center justify-between gap-3"
                    >
                      <div className="min-w-0 flex-1 flex items-center gap-3">
                        {place.category === 'FUEL_STATIONS' ? (
                          <Iso3DAsset id="fuel_ev_station" size={48} />
                        ) : place.category === 'PARKING' ? (
                          <Iso3DAsset id="nearby_parking" size={48} />
                        ) : place.category === 'RESTAURANTS_FOOD' ? (
                          <Iso3DAsset id="nearby_restaurant" size={48} />
                        ) : (
                          <MapPin className="w-4 h-4 text-[#005BDB] dark:text-[#8AB4F8] shrink-0" />
                        )}
                        <div className="min-w-0">
                          <p className="text-sm font-semibold text-[#101C32] dark:text-white truncate">
                            {place.name}
                          </p>
                          <p className="text-xs text-[#465873] dark:text-[#BDC1C6] truncate">
                            {place.address} · {formatDistanceKm(dist)} away
                          </p>
                          {place.facilityNote && (
                            <p className="text-[11px] text-[#7285A0] mt-0.5 truncate">
                              {place.facilityNote}
                            </p>
                          )}
                        </div>
                      </div>
                      <button
                        type="button"
                        onClick={() =>
                          onPlanRouteToPoint(
                            place.name,
                            { latitude: place.latitude, longitude: place.longitude },
                            `${place.address}, ${place.city}`
                          )
                        }
                        className="h-9 px-3.5 rounded-xl bg-[#EAF3FF] dark:bg-[#174EA6]/40 text-[#092C64] dark:text-white text-xs font-semibold shrink-0 cursor-pointer hover:brightness-95"
                      >
                        Route
                      </button>
                    </div>
                  );
                })}
              </div>
            )}
          </section>
        </div>
      </div>
    </div>
  );
};
