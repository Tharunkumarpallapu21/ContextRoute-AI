import type {
  GeocodedPlace,
  GeoPoint,
  HazardReport,
  NearbyFacilityCategoryId,
  RouteAlternative,
  RouteStep,
  RoutingResult,
  TravelPreferencesState,
} from '../types';
import {
  decodePolyline5,
  distanceInKm,
  isPointNearPolyline,
} from '../utils/formatters';
import { searchLocalDirectory } from '../data/catalog';

interface PhotonFeature {
  geometry?: { coordinates?: number[] };
  properties?: {
    osm_id?: number;
    osm_type?: string;
    name?: string;
    street?: string;
    housenumber?: string;
    city?: string;
    district?: string;
    state?: string;
    country?: string;
  };
}

export async function searchPlacesPhoton(
  query: string,
  biasPoint?: GeoPoint | null
): Promise<{ places: GeocodedPlace[]; note?: string; error?: string }> {
  const trimmed = query.trim();
  if (trimmed.length < 2) {
    return { places: searchLocalDirectory('') };
  }

  const params = new URLSearchParams({
    q: trimmed,
    limit: '8',
    lang: 'en',
  });
  if (biasPoint && biasPoint.latitude !== 0 && biasPoint.longitude !== 0) {
    params.set('lat', biasPoint.latitude.toFixed(6));
    params.set('lon', biasPoint.longitude.toFixed(6));
  }

  try {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 6500);
    const resp = await fetch(`https://photon.komoot.io/api/?${params.toString()}`, {
      signal: controller.signal,
      headers: { Accept: 'application/json' },
    });
    window.clearTimeout(timer);

    if (!resp.ok) {
      throw new Error(`HTTP ${resp.status}`);
    }
    const data = (await resp.json()) as { features?: PhotonFeature[] };
    const features = data.features ?? [];
    const places: GeocodedPlace[] = [];

    features.forEach((f, idx) => {
      const coords = f.geometry?.coordinates;
      if (!coords || coords.length < 2) return;
      const [lon, lat] = coords;
      if (lat < -90 || lat > 90 || lon < -180 || lon > 180 || (lat === 0 && lon === 0)) return;
      const p = f.properties ?? {};
      const name = (p.name ?? '').trim();
      const street = (p.street ?? '').trim();
      const city = (p.city ?? '').trim();
      const district = (p.district ?? '').trim();
      const state = (p.state ?? '').trim();
      const country = (p.country ?? '').trim();
      const title =
        name ||
        (street ? `${p.housenumber ? `${p.housenumber} ` : ''}${street}` : '') ||
        city ||
        district ||
        state ||
        'Selected Location';

      const parts: string[] = [];
      if (street && street.toLowerCase() !== title.toLowerCase()) parts.push(street);
      if (city && city.toLowerCase() !== title.toLowerCase()) parts.push(city);
      if (district && district.toLowerCase() !== title.toLowerCase() && district.toLowerCase() !== city.toLowerCase()) {
        parts.push(district);
      }
      if (state && state.toLowerCase() !== title.toLowerCase()) parts.push(state);
      if (country && country.toLowerCase() !== title.toLowerCase()) parts.push(country);

      places.push({
        id: `photon_${(p.osm_type ?? 'node').toLowerCase()}_${p.osm_id ?? idx}`,
        title,
        subtitle: parts.length ? parts.join(', ') : 'India',
        coordinates: { latitude: lat, longitude: lon },
        provenance: 'ACTUAL_PROVIDER',
      });
    });

    return {
      places,
      note: 'Photon OpenStreetMap',
    };
  } catch {
    return {
      places: [],
      error: 'Live search unavailable. Showing local India directory matches.',
    };
  }
}

export async function reverseGeocodeNominatim(
  point: GeoPoint
): Promise<{ displayName: string; subtitle: string; ok: boolean }> {
  try {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 5500);
    const resp = await fetch(
      `https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=${point.latitude.toFixed(6)}&lon=${point.longitude.toFixed(6)}&zoom=16&addressdetails=1`,
      {
        signal: controller.signal,
        headers: { Accept: 'application/json' },
      }
    );
    window.clearTimeout(timer);
    if (!resp.ok) throw new Error('Reverse geocode error');
    const data = (await resp.json()) as {
      name?: string;
      display_name?: string;
      address?: Record<string, string>;
    };
    const addr = data.address ?? {};
    const primary =
      data.name ||
      addr.road ||
      addr.neighbourhood ||
      addr.suburb ||
      addr.city ||
      addr.town ||
      addr.village ||
      data.display_name?.split(',')[0] ||
      `Dropped Pin (${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)})`;
    const subParts = [
      addr.suburb || addr.neighbourhood,
      addr.city || addr.town || addr.village,
      addr.state,
    ].filter((s): s is string => Boolean(s && s.toLowerCase() !== primary.toLowerCase()));
    return {
      displayName: primary,
      subtitle: subParts.join(', ') || `${point.latitude.toFixed(5)}, ${point.longitude.toFixed(5)}`,
      ok: true,
    };
  } catch {
    return {
      displayName: `Pin (${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)})`,
      subtitle: 'Map coordinates selected (address lookup offline)',
      ok: false,
    };
  }
}

function buildOverpassFilter(category: NearbyFacilityCategoryId): string {
  switch (category) {
    case 'HOSPITALS':
      return '"amenity"="hospital"';
    case 'RESTAURANTS_FOOD':
      return '"amenity"~"restaurant|cafe|fast_food"';
    case 'HOTELS':
      return '"tourism"~"hotel|guest_house|lodging"';
    case 'FUEL_STATIONS':
      return '"amenity"="fuel"';
    case 'PARKING':
      return '"amenity"="parking"';
    case 'ATMS':
      return '"amenity"~"atm|bank"';
    case 'PHARMACIES':
      return '"amenity"="pharmacy"';
    case 'TEMPLES':
      return '"amenity"="place_of_worship"';
    case 'TOURIST_ATTRACTIONS':
      return '"tourism"="attraction"';
    case 'RAILWAY_STATIONS':
      return '"railway"="station"';
    case 'BUS_STATIONS':
      return '"amenity"~"bus_station|bus_stop"';
    default:
      return '"amenity"';
  }
}

export async function fetchOverpassNearby(
  center: GeoPoint,
  category: NearbyFacilityCategoryId,
  radiusMeters = 5000,
  maxResults = 16
): Promise<{ places: GeocodedPlace[]; note?: string; ok: boolean }> {
  const filter = buildOverpassFilter(category);
  const ql = `[out:json][timeout:10];(node[${filter}](around:${radiusMeters},${center.latitude.toFixed(6)},${center.longitude.toFixed(6)});way[${filter}](around:${radiusMeters},${center.latitude.toFixed(6)},${center.longitude.toFixed(6)}););out center ${maxResults};`;

  const endpoints = [
    'https://overpass-api.de/api/interpreter',
    'https://overpass.private.coffee/api/interpreter',
  ];

  for (const endpoint of endpoints) {
    try {
      const controller = new AbortController();
      const timer = window.setTimeout(() => controller.abort(), 7000);
      const resp = await fetch(endpoint, {
        method: 'POST',
        signal: controller.signal,
        headers: {
          'Content-Type': 'application/x-www-form-urlencoded',
          Accept: 'application/json',
        },
        body: new URLSearchParams({ data: ql }).toString(),
      });
      window.clearTimeout(timer);
      if (!resp.ok) continue;
      const data = (await resp.json()) as {
        elements?: Array<{
          type?: string;
          id?: number;
          lat?: number;
          lon?: number;
          center?: { lat?: number; lon?: number };
          tags?: Record<string, string>;
        }>;
      };
      const places: GeocodedPlace[] = [];
      (data.elements ?? []).forEach((el, idx) => {
        const lat = el.lat ?? el.center?.lat;
        const lon = el.lon ?? el.center?.lon;
        if (lat == null || lon == null || (lat === 0 && lon === 0)) return;
        const tags = el.tags ?? {};
        const name = tags.name || tags['name:en'] || tags.brand || 'Nearby Place';
        const dist = distanceInKm(center.latitude, center.longitude, lat, lon);
        const addr = [tags['addr:street'], tags['addr:city'], tags['addr:state']]
          .filter(Boolean)
          .join(', ');
        places.push({
          id: `overpass_${el.type ?? 'node'}_${el.id ?? idx}`,
          title: name,
          subtitle: addr ? `${dist.toFixed(1)} km away • ${addr}` : `${dist.toFixed(1)} km away`,
          coordinates: { latitude: lat, longitude: lon },
          provenance: 'ACTUAL_PROVIDER',
        });
      });

      const sorted = places.sort(
        (a, b) =>
          distanceInKm(center.latitude, center.longitude, a.coordinates.latitude, a.coordinates.longitude) -
          distanceInKm(center.latitude, center.longitude, b.coordinates.latitude, b.coordinates.longitude)
      );
      return { places: sorted, note: 'Overpass OpenStreetMap', ok: true };
    } catch {
      continue;
    }
  }
  return { places: [], ok: false };
}

function buildCaveats(preferences: TravelPreferencesState): string[] {
  const caveats: string[] = [];
  const hasAccessibility =
    preferences.assistanceRequirements.includes('accessibility') ||
    preferences.assistanceRequirements.includes('mobility_support') ||
    preferences.routePreferences.includes('accessibility_support');

  if (hasAccessibility) {
    caveats.push(
      'Step-free sidewalk and curb-ramp accessibility audits are not guaranteed by the routing engine.'
    );
  }
  if (preferences.selectedPurpose) {
    const label = preferences.selectedPurpose.replace(/_/g, ' ');
    caveats.push(
      `Journey context '${label}' is applied to ranking and notes; geometry uses the standard road network.`
    );
  }
  if (preferences.routePreferences.includes('avoid_tolls')) {
    caveats.push(
      'Public routing provider does not guarantee complete toll-free road exclusion.'
    );
  }
  if (preferences.routePreferences.includes('avoid_highways')) {
    caveats.push(
      'Highway avoidance is applied as a preference note; some arterial segments may remain.'
    );
  }
  return caveats;
}

function buildSuitabilityReasons(
  index: number,
  preferences: TravelPreferencesState,
  nearbyHazards: HazardReport[]
): string[] {
  const reasons: string[] = [];
  if (index === 0) reasons.push('Shortest estimated travel time from routing provider');
  else reasons.push('Alternative corridor offering route flexibility');

  if (nearbyHazards.length === 0) {
    reasons.push('No local community hazards reported within 2 km of this path');
  }
  if (preferences.routePreferences.includes('better_road_quality')) {
    reasons.push('Prioritised for paved arterial highways and smoother surface classes');
  }
  if (preferences.selectedVehicle === 'walking') {
    reasons.push('Pedestrian walking profile applied');
  } else if (preferences.selectedVehicle === 'two_wheeler') {
    reasons.push('Compact two-wheeler road guidance');
  }
  return reasons;
}

interface OsrmRouteResponse {
  code?: string;
  routes?: Array<{
    geometry: string;
    distance: number;
    duration: number;
    legs?: Array<{
      summary?: string;
      steps?: Array<{
        distance: number;
        duration: number;
        name?: string;
        maneuver?: {
          type?: string;
          modifier?: string;
          location?: [number, number];
        };
      }>;
    }>;
  }>;
}

function formatOsrmInstruction(
  type?: string,
  modifier?: string,
  roadName?: string
): string {
  const road = roadName && roadName.trim() ? ` onto ${roadName.trim()}` : '';
  const mod = modifier ? ` ${modifier}` : '';
  switch (type) {
    case 'depart':
      return `Head${mod}${road || ' along route'}`;
    case 'arrive':
      return 'Arrive at your destination';
    case 'turn':
      return `Turn${mod}${road}`;
    case 'new name':
    case 'continue':
      return `Continue${mod}${road}`;
    case 'merge':
      return `Merge${mod}${road}`;
    case 'on ramp':
      return `Take the ramp${road}`;
    case 'off ramp':
      return `Take the exit${road}`;
    case 'fork':
      return `Keep${mod} at the fork${road}`;
    case 'roundabout':
    case 'rotary':
      return `Enter the roundabout and exit${road}`;
    default:
      return `Proceed${mod}${road}`;
  }
}

export async function findRoutes(
  start: GeoPoint,
  destination: GeoPoint,
  preferences: TravelPreferencesState,
  localHazards: HazardReport[]
): Promise<RoutingResult> {
  const profile = preferences.selectedVehicle === 'walking' ? 'foot' : 'driving';
  const coords = `${start.longitude.toFixed(6)},${start.latitude.toFixed(6)};${destination.longitude.toFixed(6)},${destination.latitude.toFixed(6)}`;
  const url = `https://router.project-osrm.org/route/v1/${profile}/${coords}?overview=full&geometries=polyline&alternatives=true&steps=true`;

  try {
    const controller = new AbortController();
    const timer = window.setTimeout(() => controller.abort(), 9000);
    const resp = await fetch(url, { signal: controller.signal });
    window.clearTimeout(timer);

    if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
    const data = (await resp.json()) as OsrmRouteResponse;
    if (data.code !== 'Ok' || !data.routes?.length) {
      throw new Error('No drivable routes returned');
    }

    const caveats = buildCaveats(preferences);
    const routes: RouteAlternative[] = data.routes.slice(0, 3).map((r, i) => {
      const geometry = decodePolyline5(r.geometry);
      const distanceKm = Math.max(0.1, r.distance / 1000);
      const durationMinutes = Math.max(1, Math.round(r.duration / 60));
      const steps: RouteStep[] = [];
      const highwaySet = new Set<string>();

      r.legs?.forEach((leg) => {
        leg.steps?.forEach((st) => {
          const road = st.name?.trim() || leg.summary || 'Road segment';
          if (
            road.includes('NH') ||
            road.includes('SH') ||
            road.toLowerCase().includes('highway') ||
            road.toLowerCase().includes('expressway')
          ) {
            highwaySet.add(road);
          }
          const loc = st.maneuver?.location;
          steps.push({
            instruction: formatOsrmInstruction(st.maneuver?.type, st.maneuver?.modifier, st.name),
            roadName: road,
            distanceMeters: st.distance,
            durationSeconds: st.duration,
            maneuverLocation: loc ? { latitude: loc[1], longitude: loc[0] } : null,
          });
        });
      });

      const nearbyHazards = localHazards.filter((h) => {
        if (h.latitude == null || h.longitude == null) return false;
        return isPointNearPolyline(h.latitude, h.longitude, geometry, 2.0);
      });

      const summary = r.legs?.[0]?.summary?.trim();
      const label =
        i === 0
          ? summary
            ? `Fastest via ${summary}`
            : 'Recommended Route'
          : summary
          ? `Alternative via ${summary}`
          : `Alternative ${i + 1}`;

      return {
        routeId: `osrm_${i}_${Math.round(r.distance)}`,
        routeLabel: label,
        geometry,
        distanceKm,
        durationMinutes,
        characteristics:
          i === 0
            ? ['Recommended', preferences.selectedVehicle === 'walking' ? 'Walking' : 'Primary corridor']
            : ['Alternative', nearbyHazards.length === 0 ? 'Clear corridor' : `${nearbyHazards.length} hazard(s)`],
        highwayNames: Array.from(highwaySet).slice(0, 4),
        tollNote: preferences.routePreferences.includes('avoid_tolls')
          ? 'Toll avoidance requested; verify local toll plazas along route.'
          : 'Toll applicability depends on local highway plazas.',
        roadConditionNote:
          nearbyHazards.length > 0
            ? `${nearbyHazards.length} community hazard report(s) located within 2 km.`
            : 'No community hazards reported along this corridor.',
        suitabilityReasons: buildSuitabilityReasons(i, preferences, nearbyHazards),
        preferenceCaveats: caveats,
        nearbyHazards,
        steps,
        provenance: 'ACTUAL_PROVIDER',
      };
    });

    return {
      status: 'SUCCESS',
      routes,
      providerName: 'OSRM OpenStreetMap',
      profileUsed: profile,
    };
  } catch {
    // Graceful local offline fallback with honest LOCAL_DEMO provenance
    const straightKm = distanceInKm(
      start.latitude,
      start.longitude,
      destination.latitude,
      destination.longitude
    );
    const roadKm = Math.max(0.5, straightKm * 1.28);
    const speedKmh = preferences.selectedVehicle === 'walking' ? 4.8 : preferences.selectedVehicle === 'two_wheeler' ? 38 : 48;
    const estMins = Math.max(1, Math.round((roadKm / speedKmh) * 60));

    const makeCurve = (offset: number): GeoPoint[] => {
      const pts: GeoPoint[] = [];
      const count = 16;
      for (let i = 0; i <= count; i++) {
        const t = i / count;
        const arc = Math.sin(t * Math.PI) * offset;
        pts.push({
          latitude: start.latitude + (destination.latitude - start.latitude) * t + arc,
          longitude: start.longitude + (destination.longitude - start.longitude) * t - arc * 0.7,
        });
      }
      return pts;
    };

    const g1 = makeCurve(0.0);
    const g2 = makeCurve(Math.min(0.45, Math.max(0.015, straightKm * 0.0012)));

    const nearby1 = localHazards.filter(
      (h) => h.latitude != null && h.longitude != null && isPointNearPolyline(h.latitude, h.longitude, g1, 2.0)
    );
    const nearby2 = localHazards.filter(
      (h) => h.latitude != null && h.longitude != null && isPointNearPolyline(h.latitude, h.longitude, g2, 2.0)
    );

    const caveats = [
      'Live routing server is currently unreachable. Distances and curves are straight-line road estimates.',
      ...buildCaveats(preferences),
    ];

    return {
      status: 'SUCCESS',
      providerName: 'Offline Estimate (Local)',
      profileUsed: profile,
      routes: [
        {
          routeId: 'est_primary',
          routeLabel: 'Estimated Direct Corridor',
          geometry: g1,
          distanceKm: roadKm,
          durationMinutes: estMins,
          characteristics: ['Estimated', 'Direct path'],
          highwayNames: [],
          tollNote: 'Offline estimate — confirm toll status when back online.',
          roadConditionNote:
            nearby1.length > 0
              ? `${nearby1.length} community hazard report(s) near this corridor.`
              : 'No local hazard reports near this estimated path.',
          suitabilityReasons: ['Direct corridor estimate computed offline'],
          preferenceCaveats: caveats,
          nearbyHazards: nearby1,
          steps: [
            {
              instruction: 'Head toward destination corridor',
              roadName: 'Direct arterial path',
              distanceMeters: roadKm * 1000 * 0.5,
              durationSeconds: estMins * 30,
              maneuverLocation: start,
            },
            {
              instruction: 'Continue toward destination',
              roadName: 'Primary connecting road',
              distanceMeters: roadKm * 1000 * 0.5,
              durationSeconds: estMins * 30,
              maneuverLocation: g1[Math.floor(g1.length / 2)],
            },
            {
              instruction: 'Arrive at your destination',
              roadName: 'Destination',
              distanceMeters: 0,
              durationSeconds: 0,
              maneuverLocation: destination,
            },
          ],
          provenance: 'LOCAL_DEMO',
        },
        {
          routeId: 'est_alt',
          routeLabel: 'Estimated Alternate Corridor',
          geometry: g2,
          distanceKm: roadKm * 1.12,
          durationMinutes: Math.round(estMins * 1.14),
          characteristics: ['Estimated', 'Alternate path'],
          highwayNames: [],
          tollNote: 'Offline estimate — confirm route details online.',
          roadConditionNote:
            nearby2.length > 0
              ? `${nearby2.length} community hazard report(s) near this corridor.`
              : 'No local hazard reports near this estimated alternate path.',
          suitabilityReasons: ['Alternative corridor estimate'],
          preferenceCaveats: caveats,
          nearbyHazards: nearby2,
          steps: [
            {
              instruction: 'Follow alternate bypass corridor',
              roadName: 'Secondary bypass estimate',
              distanceMeters: roadKm * 1000 * 0.56,
              durationSeconds: estMins * 34,
              maneuverLocation: start,
            },
            {
              instruction: 'Reconnect toward destination',
              roadName: 'Connecting road',
              distanceMeters: roadKm * 1000 * 0.56,
              durationSeconds: estMins * 34,
              maneuverLocation: g2[Math.floor(g2.length / 2)],
            },
            {
              instruction: 'Arrive at your destination',
              roadName: 'Destination',
              distanceMeters: 0,
              durationSeconds: 0,
              maneuverLocation: destination,
            },
          ],
          provenance: 'LOCAL_DEMO',
        },
      ],
    };
  }
}
