import { useMemo, useState } from 'react';
import {
  Bookmark,
  BookmarkCheck,
  Compass,
  MapPin,
  Navigation,
  Search,
  Share2,
  X,
} from 'lucide-react';
import { useApp } from '../context/AppContext';
import {
  EXPLORE_CATEGORIES,
  getCategoryById,
  getDestinationById,
  getDestinationCityState,
  getDestinationsByCategory,
  getFeaturedDestinations,
  searchExplore,
} from '../data/exploreData';
import { MANUAL_CITIES, NEARBY_PLACES } from '../data/nearbyEmergencyData';
import {
  ExploreCategoryId,
  INDIA_REGIONS,
  IndiaRegion,
  NEARBY_FACILITY_CATEGORIES,
  NearbyFacilityCategory,
  getRegionLabel,
} from '../types/models';
import { GenderAvatar, getEffectiveGender, SafeImage } from '../components/Common';
import {
  PrimaryButton,
  ScreenHeader,
  SecondaryButton,
  SectionHeading,
  SurfaceCard,
} from '../components/DesignSystem';
import { PremiumStatePanel } from '../components/PremiumIcons';
import { distanceInKm } from '../lib/formatters';

export function ExploreHomeScreen() {
  const { pushExplore, openProfile, profile } = useApp();
  const [query, setQuery] = useState('');
  const [regionFilter, setRegionFilter] = useState<IndiaRegion | null>(null);

  const featured = useMemo(() => {
    const base = getFeaturedDestinations();
    return regionFilter ? base.filter((d) => d.region === regionFilter) : base;
  }, [regionFilter]);

  const suggestions = useMemo(() => searchExplore(query), [query]);

  return (
    <div className="h-full overflow-y-auto cr-scroll bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <div className="max-w-6xl mx-auto px-4 sm:px-6 pt-6 pb-10 flex flex-col gap-7">
        {/* Header */}
        <header className="flex items-start justify-between gap-4">
          <div>
            <h1 className="text-[28px] sm:text-[32px] font-bold font-display tracking-[-0.02em] text-[#0f1e36] dark:text-[#f3f6fb]">
              Explore India
            </h1>
            <p className="text-sm text-[#566070] dark:text-[#aeb8c7] mt-1">
              Discover heritage landmarks, scenic getaways, temples, and nearby stops.
            </p>
          </div>
          <button
            type="button"
            onClick={openProfile}
            aria-label="Open Profile"
            className="lg:hidden w-11 h-11 rounded-full border border-[#e3e8f0] dark:border-[#1f2e42] bg-white dark:bg-[#111b29] cr-shadow-sm flex items-center justify-center shrink-0 cr-press cursor-pointer"
          >
            <GenderAvatar
              gender={getEffectiveGender(profile.displayName, profile.avatarColorIndex)}
              className="w-9 h-9 rounded-full"
            />
          </button>
        </header>

        {/* Search Bar */}
        <div className="relative max-w-2xl">
          <Search className="w-5 h-5 text-[#1a73e8] dark:text-[#8ab4f8] absolute left-4 top-1/2 -translate-y-1/2" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Search destinations, cities, temples, or hill stations"
            className="w-full h-12 pl-12 pr-11 rounded-2xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-white dark:bg-[#111b29] text-sm cr-shadow-sm focus:border-[#1a73e8] dark:focus:border-[#8ab4f8] transition-colors"
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery('')}
              aria-label="Clear search"
              className="absolute right-2 top-1/2 -translate-y-1/2 w-9 h-9 rounded-full flex items-center justify-center text-[#566070] hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}

          {query.trim().length > 0 && (
            <div className="absolute left-0 right-0 top-[56px] z-20 rounded-2xl bg-white dark:bg-[#111b29] border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-float overflow-hidden max-h-[360px] overflow-y-auto cr-scroll">
              {suggestions.categories.length === 0 && suggestions.destinations.length === 0 ? (
                <div className="p-3">
                  <PremiumStatePanel
                    icon="state_empty_search"
                    title="No matching places found"
                    description="Try searching an Indian city, temple, hill station, beach, waterfall, or fort."
                  />
                </div>
              ) : (
                <div className="divide-y divide-[#edf2f9] dark:divide-[#1f2e42]">
                  {suggestions.categories.map((cat) => (
                    <button
                      key={cat.id}
                      type="button"
                      onClick={() => {
                        setQuery('');
                        if (cat.id === 'nearby_places') pushExplore({ screen: 'nearby_places' });
                        else pushExplore({ screen: 'category_results', categoryId: cat.id });
                      }}
                      className="w-full px-4 py-3 flex items-center gap-3 text-left hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cursor-pointer"
                    >
                      <Compass className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8] shrink-0" />
                      <div>
                        <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                          {cat.title}
                        </p>
                        <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">Category</p>
                      </div>
                    </button>
                  ))}
                  {suggestions.destinations.map((dest) => (
                    <button
                      key={dest.destinationId}
                      type="button"
                      onClick={() => {
                        setQuery('');
                        pushExplore({
                          screen: 'destination_details',
                          destinationId: dest.destinationId,
                        });
                      }}
                      className="w-full px-4 py-3 flex items-center gap-3 text-left hover:bg-[#f4f7fc] dark:hover:bg-[#162233] cursor-pointer"
                    >
                      <MapPin className="w-4 h-4 text-[#1a73e8] dark:text-[#8ab4f8] shrink-0" />
                      <div>
                        <p className="text-sm font-semibold text-[#0f1e36] dark:text-[#f3f6fb]">
                          {dest.destinationName}
                        </p>
                        <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                          {getDestinationCityState(dest)}
                        </p>
                      </div>
                    </button>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

        {/* Region Filter Buttons */}
        <section className="flex flex-col gap-3">
          <div className="flex gap-2 overflow-x-auto pb-1 cr-scroll">
            <button
              type="button"
              onClick={() => setRegionFilter(null)}
              className={`min-h-[38px] px-4 rounded-xl text-xs font-semibold border whitespace-nowrap shrink-0 cr-press cursor-pointer ${
                regionFilter === null
                  ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                  : 'bg-white dark:bg-[#111b29] text-[#566070] dark:text-[#aeb8c7] border-[#e3e8f0] dark:border-[#1f2e42] hover:border-[#1a73e8]'
              }`}
            >
              All Regions
            </button>
            {INDIA_REGIONS.map((reg) => {
              const active = regionFilter === reg.id;
              return (
                <button
                  key={reg.id}
                  type="button"
                  onClick={() => setRegionFilter(active ? null : reg.id)}
                  className={`min-h-[38px] px-4 rounded-xl text-xs font-semibold border whitespace-nowrap shrink-0 cr-press cursor-pointer ${
                    active
                      ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                      : 'bg-white dark:bg-[#111b29] text-[#566070] dark:text-[#aeb8c7] border-[#e3e8f0] dark:border-[#1f2e42] hover:border-[#1a73e8]'
                  }`}
                >
                  {reg.label}
                </button>
              );
            })}
          </div>
        </section>

        {/* Featured Destinations */}
        <section className="flex flex-col gap-3.5">
          <SectionHeading
            title="Featured Destinations"
            subtitle={
              regionFilter
                ? `Showing highlights in ${getRegionLabel(regionFilter)}`
                : 'Handpicked iconic destinations across India'
            }
            actionLabel={regionFilter ? 'Clear filter' : undefined}
            onAction={regionFilter ? () => setRegionFilter(null) : undefined}
          />

          <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
            {featured.map((dest) => (
              <button
                key={dest.destinationId}
                type="button"
                onClick={() =>
                  pushExplore({ screen: 'destination_details', destinationId: dest.destinationId })
                }
                className="relative h-[196px] rounded-2xl overflow-hidden text-left group cursor-pointer cr-shadow-sm border border-[#e3e8f0] dark:border-[#1f2e42] cr-press"
              >
                <SafeImage
                  src={dest.images[0]}
                  alt={dest.destinationName}
                  className="w-full h-full object-cover group-hover:scale-[1.04] transition-transform duration-300"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/80 via-black/25 to-transparent" />
                <div className="absolute bottom-3.5 left-4 right-4 text-white">
                  <p className="text-[11px] font-medium text-white/80">
                    {getRegionLabel(dest.region)} · {getDestinationCityState(dest)}
                  </p>
                  <p className="text-[17px] font-bold font-display leading-snug mt-0.5">
                    {dest.destinationName}
                  </p>
                </div>
              </button>
            ))}
          </div>
        </section>

        {/* Discover by Category */}
        <section className="flex flex-col gap-3.5">
          <SectionHeading
            title="Discover by Category"
            subtitle="Browse by travel interest or find essential nearby stops"
          />
          <div className="grid grid-cols-2 sm:grid-cols-3 lg:grid-cols-4 gap-3.5">
            {EXPLORE_CATEGORIES.map((cat) => (
              <button
                key={cat.id}
                type="button"
                onClick={() =>
                  cat.id === 'nearby_places'
                    ? pushExplore({ screen: 'nearby_places' })
                    : pushExplore({ screen: 'category_results', categoryId: cat.id })
                }
                className="relative h-[132px] rounded-2xl overflow-hidden text-left group cursor-pointer cr-shadow-sm border border-[#e3e8f0] dark:border-[#1f2e42] cr-press"
              >
                <SafeImage
                  src={cat.imageUrl}
                  alt={cat.title}
                  className="w-full h-full object-cover group-hover:scale-[1.04] transition-transform duration-300"
                />
                <div className="absolute inset-0 bg-gradient-to-t from-black/82 via-black/30 to-black/10" />
                <div className="absolute bottom-3 left-3.5 right-3.5 text-white">
                  <p className="text-[15px] font-bold font-display leading-tight">{cat.title}</p>
                  <p className="text-[11px] text-white/80 line-clamp-1 mt-0.5">{cat.subtitle}</p>
                </div>
              </button>
            ))}
          </div>
        </section>

        <p className="text-[11px] text-[#737e8f]">
          Images: Wikipedia / Wikimedia Commons &amp; Local Media
        </p>
      </div>
    </div>
  );
}

export function CategoryResultsScreen({ categoryId }: { categoryId: ExploreCategoryId }) {
  const { popExplore, pushExplore, savedDestIds, toggleSavedDestination, userGpsLocation } = useApp();
  const category = getCategoryById(categoryId);
  const [search, setSearch] = useState('');
  const [familyOnly, setFamilyOnly] = useState(false);

  const items = useMemo(() => {
    let list = getDestinationsByCategory(categoryId);
    if (familyOnly) list = list.filter((d) => d.isFamilyFriendly);
    if (search.trim()) {
      const q = search.toLowerCase();
      list = list.filter(
        (d) =>
          d.destinationName.toLowerCase().includes(q) ||
          d.city.toLowerCase().includes(q) ||
          d.state.toLowerCase().includes(q)
      );
    }
    return list;
  }, [categoryId, familyOnly, search]);

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title={category.title}
        subtitle={`${items.length} destination${items.length === 1 ? '' : 's'}`}
        onBack={popExplore}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-6xl mx-auto p-4 sm:p-6 flex flex-col gap-5">
          <div className="relative h-44 sm:h-52 rounded-2xl overflow-hidden cr-shadow-sm border border-[#e3e8f0] dark:border-[#1f2e42]">
            <SafeImage src={category.imageUrl} alt={category.title} className="w-full h-full object-cover" />
            <div className="absolute inset-0 bg-gradient-to-t from-black/82 via-black/30 to-transparent" />
            <div className="absolute bottom-4 left-5 right-5 text-white">
              <h2 className="text-2xl font-bold font-display">{category.title}</h2>
              <p className="text-sm text-white/85 mt-1 max-w-2xl">{category.bannerDescription}</p>
            </div>
          </div>

          <div className="flex flex-wrap gap-2.5 items-center">
            <div className="relative flex-1 min-w-[200px] max-w-md">
              <Search className="w-4 h-4 text-[#737e8f] absolute left-3.5 top-1/2 -translate-y-1/2" />
              <input
                type="text"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder={`Filter in ${category.title}...`}
                className="w-full h-11 pl-10 pr-3.5 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-white dark:bg-[#111b29] text-sm"
              />
            </div>
            <button
              type="button"
              onClick={() => setFamilyOnly((f) => !f)}
              className={`h-11 px-4 rounded-xl text-xs font-semibold border cr-press cursor-pointer ${
                familyOnly
                  ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                  : 'bg-white dark:bg-[#111b29] border-[#cfd8e3] dark:border-[#2c3d54] text-[#566070] dark:text-[#aeb8c7]'
              }`}
            >
              Family friendly
            </button>
          </div>

          {items.length === 0 ? (
            <PremiumStatePanel
              icon="state_empty_search"
              title="No matching places"
              description="No destinations in this category match your current filters."
              actionLabel="Reset Filters"
              onAction={() => {
                setSearch('');
                setFamilyOnly(false);
              }}
            />
          ) : (
            <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
              {items.map((dest) => {
                const isSaved = savedDestIds.includes(dest.destinationId);
                const dist = userGpsLocation
                  ? distanceInKm(
                      userGpsLocation.latitude,
                      userGpsLocation.longitude,
                      dest.latitude,
                      dest.longitude
                    )
                  : null;
                return (
                  <div
                    key={dest.destinationId}
                    onClick={() =>
                      pushExplore({
                        screen: 'destination_details',
                        destinationId: dest.destinationId,
                      })
                    }
                    className="rounded-2xl border border-[#e3e8f0] dark:border-[#1f2e42] overflow-hidden bg-white dark:bg-[#111b29] hover:border-[#1a73e8] dark:hover:border-[#8ab4f8] cr-shadow-sm cr-press cursor-pointer flex flex-col"
                  >
                    <SafeImage
                      src={dest.images[0]}
                      alt={dest.destinationName}
                      className="w-full h-40 object-cover"
                    />
                    <div className="p-4 flex flex-col gap-1.5 flex-1">
                      <div className="flex items-start justify-between gap-2">
                        <h3 className="text-[16px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                          {dest.destinationName}
                        </h3>
                        <button
                          type="button"
                          onClick={(e) => {
                            e.stopPropagation();
                            toggleSavedDestination(dest.destinationId);
                          }}
                          aria-label={isSaved ? 'Remove saved' : 'Save place'}
                          className="w-9 h-9 -mr-1.5 -mt-1.5 rounded-full flex items-center justify-center text-[#1a73e8] dark:text-[#8ab4f8] hover:bg-[#e8f0fe] dark:hover:bg-[#1a73e8]/18 shrink-0 cursor-pointer"
                        >
                          {isSaved ? (
                            <BookmarkCheck className="w-5 h-5" />
                          ) : (
                            <Bookmark className="w-5 h-5" />
                          )}
                        </button>
                      </div>
                      <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                        {getDestinationCityState(dest)}
                        {dist != null ? ` · ${dist.toFixed(0)} km away` : ''}
                      </p>
                      <p className="text-xs text-[#1c2431] dark:text-[#edf1f7] line-clamp-2 leading-relaxed mt-0.5">
                        {dest.shortIntroduction}
                      </p>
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
}

export function DestinationDetailsScreen({ destinationId }: { destinationId: string }) {
  const {
    popExplore,
    savedDestIds,
    toggleSavedDestination,
    planRouteToDestination,
    showToast,
  } = useApp();
  const dest = getDestinationById(destinationId);

  if (!dest) {
    return (
      <div className="flex flex-col h-full items-center justify-center p-6 bg-[#f8fafd] dark:bg-[#0b121c]">
        <PremiumStatePanel
          icon="state_error"
          title="Destination Not Found"
          description="This destination entry could not be located in the local India travel catalog."
          actionLabel="Go Back"
          onAction={popExplore}
        />
      </div>
    );
  }

  const isSaved = savedDestIds.includes(dest.destinationId);

  const handleShare = () => {
    const text = `${dest.destinationName} (${getDestinationCityState(dest)}) — ${dest.shortIntroduction}`;
    if (navigator.share) {
      navigator.share({ title: dest.destinationName, text }).catch(() => {});
    } else if (navigator.clipboard) {
      navigator.clipboard.writeText(text).then(() => showToast('Copied destination details'));
    }
  };

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title={dest.destinationName}
        subtitle={getDestinationCityState(dest)}
        onBack={popExplore}
        rightSlot={
          <button
            type="button"
            onClick={handleShare}
            aria-label="Share destination"
            className="w-11 h-11 rounded-full flex items-center justify-center hover:bg-[#f4f7fc] dark:hover:bg-[#1c2b40] cursor-pointer"
          >
            <Share2 className="w-5 h-5" />
          </button>
        }
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 sm:p-6">
          <div className="grid grid-cols-1 lg:grid-cols-[1.2fr_1fr] gap-6 items-start">
            <div className="flex flex-col gap-5">
              <div className="rounded-3xl overflow-hidden border border-[#e3e8f0] dark:border-[#1f2e42] cr-shadow-sm">
                <SafeImage
                  src={dest.images[0]}
                  alt={dest.destinationName}
                  className="w-full h-64 sm:h-80 object-cover"
                />
              </div>

              <SurfaceCard padding="p-5" className="flex flex-col gap-3">
                <div>
                  <p className="text-xs font-medium text-[#566070] dark:text-[#aeb8c7]">
                    {getRegionLabel(dest.region)} · {getDestinationCityState(dest)}
                  </p>
                  <h2 className="text-2xl font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] mt-1">
                    {dest.destinationName}
                  </h2>
                </div>
                <p className="text-sm leading-relaxed text-[#1c2431] dark:text-[#edf1f7]">
                  {dest.description}
                </p>
              </SurfaceCard>
            </div>

            <div className="flex flex-col gap-4 lg:sticky lg:top-6">
              <SurfaceCard padding="p-5" className="flex flex-col gap-3">
                <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                  Plan Your Visit
                </h3>
                <p className="text-xs text-[#566070] dark:text-[#aeb8c7]">
                  Start context-aware routing from your current location straight to{' '}
                  {dest.destinationName}.
                </p>
                <div className="flex flex-col sm:flex-row gap-2.5 pt-1">
                  <PrimaryButton onClick={() => planRouteToDestination(dest)} className="flex-1">
                    <Navigation className="w-4 h-4" /> Plan Route
                  </PrimaryButton>
                  <SecondaryButton
                    onClick={() => toggleSavedDestination(dest.destinationId)}
                    className={
                      isSaved
                        ? 'border-[#1a73e8] dark:border-[#8ab4f8] text-[#1a73e8] dark:text-[#8ab4f8] bg-[#e8f0fe]/60 dark:bg-[#1a73e8]/18'
                        : ''
                    }
                  >
                    {isSaved ? (
                      <BookmarkCheck className="w-4 h-4" />
                    ) : (
                      <Bookmark className="w-4 h-4" />
                    )}
                    {isSaved ? 'Saved' : 'Save'}
                  </SecondaryButton>
                </div>
              </SurfaceCard>

              {dest.highlights.length > 0 && (
                <SurfaceCard padding="p-5">
                  <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] mb-2.5">
                    Highlights &amp; Attractions
                  </h3>
                  <ul className="flex flex-col gap-2 text-sm text-[#1c2431] dark:text-[#edf1f7]">
                    {dest.highlights.map((h) => (
                      <li key={h} className="flex items-start gap-2">
                        <span className="text-[#1a73e8] dark:text-[#8ab4f8] mt-0.5">·</span>
                        <span>{h}</span>
                      </li>
                    ))}
                  </ul>
                </SurfaceCard>
              )}

              {dest.nearbyAttractions.length > 0 && (
                <SurfaceCard padding="p-5">
                  <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] mb-1.5">
                    Nearby Attractions
                  </h3>
                  <p className="text-xs leading-relaxed text-[#566070] dark:text-[#aeb8c7]">
                    {dest.nearbyAttractions.join(' · ')}
                  </p>
                </SurfaceCard>
              )}

              {dest.travelNotes && (
                <SurfaceCard padding="p-5" className="bg-[#f4f7fc] dark:bg-[#162233]">
                  <h3 className="text-sm font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb] mb-1">
                    Travel Information
                  </h3>
                  <p className="text-xs leading-relaxed text-[#566070] dark:text-[#aeb8c7]">
                    {dest.travelNotes}
                  </p>
                </SurfaceCard>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}

export function NearbyPlacesScreen() {
  const { popExplore, pushExplore, planRouteToNearbyPlace, userGpsLocation } = useApp();
  const [selectedCityId, setSelectedCityId] = useState<string>('city_delhi');
  const [selectedCategory, setSelectedCategory] = useState<NearbyFacilityCategory>('ALL');

  const city = MANUAL_CITIES.find((c) => c.id === selectedCityId) ?? MANUAL_CITIES[0];
  const refCenter = userGpsLocation ?? { latitude: city.latitude, longitude: city.longitude };

  const places = useMemo(() => {
    return NEARBY_PLACES.filter((p) => {
      const catMatch = selectedCategory === 'ALL' || p.category === selectedCategory;
      const cityMatch = userGpsLocation
        ? true
        : p.city.toLowerCase() === city.cityName.toLowerCase();
      return catMatch && cityMatch;
    })
      .map((p) => ({
        place: p,
        dist: distanceInKm(refCenter.latitude, refCenter.longitude, p.latitude, p.longitude),
      }))
      .sort((a, b) => a.dist - b.dist);
  }, [selectedCategory, city, userGpsLocation, refCenter.latitude, refCenter.longitude]);

  return (
    <div className="flex flex-col h-full bg-[#f8fafd] dark:bg-[#0b121c] animate-cr-screen-in">
      <ScreenHeader
        title="Nearby Places"
        subtitle={userGpsLocation ? 'Around your GPS location' : `${city.cityName}, ${city.state}`}
        onBack={popExplore}
      />

      <div className="flex-1 overflow-y-auto cr-scroll">
        <div className="max-w-5xl mx-auto p-4 sm:p-6 flex flex-col gap-4">
          <SurfaceCard
            padding="px-4 py-3"
            className="flex flex-wrap items-center justify-between gap-2 bg-[#f4f7fc] dark:bg-[#162233]"
          >
            <span className="text-xs text-[#566070] dark:text-[#aeb8c7]">
              Local demo directory · Operating hours are not verified
            </span>
            {!userGpsLocation && (
              <select
                value={selectedCityId}
                onChange={(e) => setSelectedCityId(e.target.value)}
                className="h-9 rounded-xl border border-[#cfd8e3] dark:border-[#2c3d54] bg-white dark:bg-[#111b29] px-3 text-xs font-semibold text-[#0f1e36] dark:text-[#f3f6fb]"
              >
                {MANUAL_CITIES.map((c) => (
                  <option key={c.id} value={c.id}>
                    {c.cityName}, {c.state}
                  </option>
                ))}
              </select>
            )}
          </SurfaceCard>

          <div className="flex gap-2 overflow-x-auto pb-1 cr-scroll">
            {NEARBY_FACILITY_CATEGORIES.map((c) => (
              <button
                key={c.id}
                type="button"
                onClick={() => setSelectedCategory(c.id)}
                className={`min-h-[38px] px-3.5 rounded-xl text-xs font-semibold whitespace-nowrap shrink-0 border cr-press cursor-pointer ${
                  selectedCategory === c.id
                    ? 'bg-[#1a73e8] dark:bg-[#8ab4f8] text-white dark:text-[#0b121c] border-[#1a73e8] dark:border-[#8ab4f8]'
                    : 'bg-white dark:bg-[#111b29] border-[#e3e8f0] dark:border-[#1f2e42] text-[#566070] dark:text-[#aeb8c7]'
                }`}
              >
                {c.label}
              </button>
            ))}
          </div>

          {places.length === 0 ? (
            <PremiumStatePanel
              icon="state_empty_search"
              title="No Nearby Facilities Found"
              description="No local demo facilities match this category and city. Try switching to All categories."
              actionLabel="Show All"
              onAction={() => setSelectedCategory('ALL')}
            />
          ) : (
            <div className="grid grid-cols-1 md:grid-cols-2 gap-3.5">
              {places.map(({ place, dist }) => (
                <SurfaceCard key={place.placeId} className="flex flex-col gap-2.5">
                  <div>
                    <h3 className="text-[15px] font-bold font-display text-[#0f1e36] dark:text-[#f3f6fb]">
                      {place.name}
                    </h3>
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7] mt-0.5">
                      {place.address}, {place.city} ·{' '}
                      <span className="tabular-nums">{dist.toFixed(1)} km away</span>
                    </p>
                  </div>
                  {place.facilityNote && (
                    <p className="text-xs text-[#566070] dark:text-[#aeb8c7] leading-relaxed">
                      {place.facilityNote}
                    </p>
                  )}
                  <div className="flex gap-2 pt-1 mt-auto">
                    <PrimaryButton
                      onClick={() => planRouteToNearbyPlace(place)}
                      className="h-10 px-4 text-xs"
                    >
                      Plan Route
                    </PrimaryButton>
                    {place.linkedDestinationId && (
                      <SecondaryButton
                        onClick={() =>
                          pushExplore({
                            screen: 'destination_details',
                            destinationId: place.linkedDestinationId!,
                          })
                        }
                        className="h-10 px-4 text-xs"
                      >
                        View Details
                      </SecondaryButton>
                    )}
                  </div>
                </SurfaceCard>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
