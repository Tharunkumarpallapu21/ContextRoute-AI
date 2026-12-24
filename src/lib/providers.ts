import {
  GeocodedPlace,
  GeoPoint,
  HazardReport,
  NearbyFacilityCategory,
  RouteAlternative,
  RouteStep,
  RoutingResult,
  TravelPreferencesState,
} from '../types/models';
import { ALL_DESTINATIONS, getDestinationCityState } from '../data/exploreData';
import { MANUAL_CITIES, NEARBY_PLACES } from '../data/nearbyEmergencyData';
import { distanceInKm, formatEtaMinutes, isPointNearPolyline } from '../lib/formatters';

// Photon OpenStreetMap autocomplete with graceful local fallback
export async function searchPlaces(
  query: string,
  biasPoint: GeoPoint | null
): Promise<GeocodedPlace[]> {
  const trimmed = query.trim();
  if (trimmed.length < 2) return [];

  const localMatches = getLocalMatches(trimmed);

  try {
    const params = new URLSearchParams({
      q: trimmed,
      limit: '8',
      lang: 'en',
    });
    if (biasPoint && biasPoint.latitude !== 0 && biasPoint.longitude !== 0) {
      params.set('lat', biasPoint.latitude.toFixed(6));
      params.set('lon', biasPoint.longitude.toFixed(6));
    }
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 5000);
    const res = await fetch(`https://photon.komoot.io/api/?${params.toString()}`, {
      signal: controller.signal,
    });
    clearTimeout(timeout);
    if (!res.ok) return localMatches;
    const json = await res.json();
    const features: Array<{
      geometry?: { coordinates?: [number, number] };
      properties?: Record<string, string | number | undefined>;
    }> = json?.features ?? [];

    const remotePlaces: GeocodedPlace[] = [];
    features.forEach((f, i) => {
      const coords = f.geometry?.coordinates;
      if (!coords || coords.length < 2) return;
      const [lon, lat] = coords;
      if (lat < -90 || lat > 90 || lon < -180 || lon > 180 || (lat === 0 && lon === 0)) return;
      const p = f.properties ?? {};
      const name = String(p.name ?? '').trim();
      const street = String(p.street ?? '').trim();
      const city = String(p.city ?? '').trim();
      const district = String(p.district ?? '').trim();
      const state = String(p.state ?? '').trim();
      const country = String(p.country ?? '').trim();
      const title = name || street || city || district || state || 'Selected Location';
      const subtitleParts = [street, city, district, state, country]
        .filter((part, idx, arr) => part && part.toLowerCase() !== title.toLowerCase() && arr.indexOf(part) === idx);
      remotePlaces.push({
        id: `photon_${String(p.osm_type ?? 'node').toLowerCase()}_${String(p.osm_id ?? i)}`,
        title,
        subtitle: subtitleParts.join(', ') || 'India',
        coordinates: { latitude: lat, longitude: lon },
        provenance: 'ACTUAL_PROVIDER',
      });
    });

    const combined = [...localMatches.slice(0, 3), ...remotePlaces];
    const seen = new Set<string>();
    return combined.filter((p) => {
      const key = `${p.title.toLowerCase()}_${p.coordinates.latitude.toFixed(2)}_${p.coordinates.longitude.toFixed(2)}`;
      if (seen.has(key)) return false;
      seen.add(key);
      return true;
    }).slice(0, 10);
  } catch {
    return localMatches;
  }
}

function getLocalMatches(query: string): GeocodedPlace[] {
  const q = query.toLowerCase();
  const destMatches: GeocodedPlace[] = ALL_DESTINATIONS.filter(
    (d) =>
      d.destinationName.toLowerCase().includes(q) ||
      d.city.toLowerCase().includes(q) ||
      d.state.toLowerCase().includes(q)
  ).map((d) => ({
    id: `dest_${d.destinationId}`,
    title: d.destinationName,
    subtitle: getDestinationCityState(d),
    coordinates: { latitude: d.latitude, longitude: d.longitude },
    provenance: 'LOCAL_DEMO',
    linkedDestinationId: d.destinationId,
  }));

  const cityMatches: GeocodedPlace[] = MANUAL_CITIES.filter(
    (c) => c.cityName.toLowerCase().includes(q) || c.state.toLowerCase().includes(q)
  ).map((c) => ({
    id: c.id,
    title: c.cityName,
    subtitle: c.state,
    coordinates: { latitude: c.latitude, longitude: c.longitude },
    provenance: 'LOCAL_DEMO',
  }));

  return [...destMatches, ...cityMatches].slice(0, 8);
}

export async function reverseGeocode(
  point: GeoPoint
): Promise<{ displayName: string; subtitle: string }> {
  try {
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 5000);
    const res = await fetch(
      `https://nominatim.openstreetmap.org/reverse?format=json&lat=${point.latitude.toFixed(6)}&lon=${point.longitude.toFixed(6)}&zoom=16&addressdetails=1`,
      { signal: controller.signal, headers: { Accept: 'application/json' } }
    );
    clearTimeout(timeout);
    if (!res.ok) throw new Error('reverse failed');
    const json = await res.json();
    const addr = json?.address ?? {};
    const title =
      addr.amenity ||
      addr.tourism ||
      addr.road ||
      addr.suburb ||
      addr.neighbourhood ||
      addr.city ||
      addr.town ||
      addr.village ||
      String(json?.name ?? '').trim() ||
      'Selected Location';
    const subParts = [addr.suburb, addr.city || addr.town || addr.village, addr.state]
      .filter((s: string | undefined) => s && s !== title);
    return {
      displayName: title,
      subtitle: subParts.join(', ') || `${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)}`,
    };
  } catch {
    return {
      displayName: `Pinned (${point.latitude.toFixed(4)}, ${point.longitude.toFixed(4)})`,
      subtitle: 'Map selection',
    };
  }
}

export async function searchNearbyCategoryPois(
  center: GeoPoint,
  category: NearbyFacilityCategory
): Promise<GeocodedPlace[]> {
  const local = NEARBY_PLACES.filter(
    (p) => category === 'ALL' || p.category === category
  )
    .map((p) => {
      const dist = distanceInKm(center.latitude, center.longitude, p.latitude, p.longitude);
      return {
        dist,
        place: {
          id: p.placeId,
          title: p.name,
          subtitle: `${dist.toFixed(1)} km away • ${p.address}, ${p.city}`,
          coordinates: { latitude: p.latitude, longitude: p.longitude },
          provenance: 'LOCAL_DEMO' as const,
          linkedDestinationId: p.linkedDestinationId,
        },
      };
    })
    .sort((a, b) => a.dist - b.dist)
    .slice(0, 12)
    .map((x) => x.place);

  const filterMap: Partial<Record<NearbyFacilityCategory, string>> = {
    HOSPITALS: '"amenity"="hospital"',
    RESTAURANTS_FOOD: '"amenity"~"restaurant|cafe|fast_food"',
    HOTELS: '"tourism"~"hotel|guest_house|lodging"',
    FUEL_STATIONS: '"amenity"="fuel"',
    PARKING: '"amenity"="parking"',
    ATMS: '"amenity"~"atm|bank"',
    PHARMACIES: '"amenity"="pharmacy"',
    TEMPLES: '"amenity"="place_of_worship"',
    TOURIST_ATTRACTIONS: '"tourism"="attraction"',
    RAILWAY_STATIONS: '"railway"="station"',
    BUS_STATIONS: '"amenity"~"bus_station|bus_stop"',
  };
  const osmFilter = filterMap[category];
  if (!osmFilter) return local;

  try {
    const query = `[out:json][timeout:8];(node[${osmFilter}](around:5000,${center.latitude.toFixed(5)},${center.longitude.toFixed(5)});way[${osmFilter}](around:5000,${center.latitude.toFixed(5)},${center.longitude.toFixed(5)}););out center 15;`;
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 6000);
    const res = await fetch('https://overpass-api.de/api/interpreter', {
      method: 'POST',
      body: new URLSearchParams({ data: query }),
      signal: controller.signal,
    });
    clearTimeout(timeout);
    if (!res.ok) return local;
    const json = await res.json();
    const elems: Array<{
      id?: number;
      type?: string;
      lat?: number;
      lon?: number;
      center?: { lat: number; lon: number };
      tags?: Record<string, string>;
    }> = json?.elements ?? [];
    const results: GeocodedPlace[] = elems
      .map((e, i) => {
        const lat = e.lat ?? e.center?.lat;
        const lon = e.lon ?? e.center?.lon;
        if (lat == null || lon == null) return null;
        const tags = e.tags ?? {};
        const name = tags.name || tags['name:en'] || tags.brand || 'Nearby Place';
        const dist = distanceInKm(center.latitude, center.longitude, lat, lon);
        const addr = [tags['addr:street'], tags['addr:city'] || tags['addr:suburb']].filter(Boolean).join(', ');
        return {
          id: `overpass_${e.type ?? 'node'}_${e.id ?? i}`,
          title: name,
          subtitle: `${dist.toFixed(1)} km away • ${addr || tags.amenity || tags.tourism || 'OpenStreetMap'}`,
          coordinates: { latitude: lat, longitude: lon },
          provenance: 'ACTUAL_PROVIDER' as const,
          dist,
        };
      })
      .filter((x): x is NonNullable<typeof x> => x !== null)
      .sort((a, b) => a.dist - b.dist)
      .slice(0, 15)
      .map(({ dist: _d, ...place }) => place);

    return results.length > 0 ? results : local;
  } catch {
    return local;
  }
}

function isHighwayCode(ref: string): boolean {
  const u = ref.toUpperCase();
  return u.includes('NH') || u.includes('SH') || u.includes('NE') || u.includes('AH');
}

function formatStepInstruction(type: string, modifier: string, road: string): string {
  const cleanMod = modifier.replace(/_/g, ' ').trim();
  switch (type) {
    case 'depart':
      return `Start along ${road}`;
    case 'arrive':
      return 'Arrive at destination';
    case 'turn':
      return cleanMod ? `Turn ${cleanMod} onto ${road}` : `Turn onto ${road}`;
    case 'merge':
      return `Merge onto ${road}`;
    case 'roundabout':
    case 'rotary':
      return `Enter roundabout toward ${road}`;
    case 'fork':
      return cleanMod ? `Keep ${cleanMod} at fork onto ${road}` : `Take fork onto ${road}`;
    case 'continue':
    case 'new name':
      return `Continue on ${road}`;
    default:
      return `Proceed along ${road}`;
  }
}

function buildReasonsAndCaveats(
  index: number,
  distanceKm: number,
  durationMinutes: number,
  highwayRefs: string[],
  roadNames: string[],
  nearbyHazards: HazardReport[],
  preferences: TravelPreferencesState
): { suitabilityReasons: string[]; preferenceCaveats: string[] } {
  const reasons: string[] = [];
  if (index === 0) {
    reasons.push(`Shortest estimated provider travel time (${formatEtaMinutes(durationMinutes)})`);
  } else {
    reasons.push(
      `Alternative corridor covering ${formatEtaMinutes(durationMinutes)} over ${distanceKm.toFixed(1)} km`
    );
  }
  if (highwayRefs.length === 0 && preferences.routePreferences.includes('avoid_highways')) {
    reasons.push('Fewer major highway codes listed in provider steps');
  } else if (highwayRefs.length > 0) {
    reasons.push(`Highway corridor via ${highwayRefs.slice(0, 2).join(', ')}`);
  } else if (roadNames.length > 0) {
    reasons.push(`Uses ${roadNames.slice(0, 2).join(' & ')}`);
  }
  if (nearbyHazards.length === 0) {
    reasons.push('No locally saved community road hazards detected along this path');
  } else {
    reasons.push(`${nearbyHazards.length} locally reported hazard(s) nearby — review Route Details`);
  }
  if (preferences.selectedVehicle) {
    reasons.push(
      preferences.selectedVehicle === 'walking'
        ? 'Requested using walking profile'
        : `Context set for ${preferences.selectedVehicle.replace('_', '-')} travel`
    );
  }
  if (preferences.selectedPurpose) {
    reasons.push(`Tailored for ${preferences.selectedPurpose.replace('_', ' ')} context`);
  }

  const caveats: string[] = [];
  if (preferences.routePreferences.includes('avoid_tolls')) {
    caveats.push('Public OSRM routing does not guarantee toll-free road exclusion.');
  }
  if (preferences.routePreferences.includes('avoid_highways') && highwayRefs.length > 0) {
    caveats.push(`Contains highway segment(s): ${highwayRefs.slice(0, 2).join(', ')}.`);
  }
  if (preferences.routePreferences.includes('better_road_quality')) {
    caveats.push('Live surface quality ratings are unavailable from OSRM; check local community reports.');
  }
  if (
    preferences.routePreferences.includes('accessibility_support') ||
    preferences.assistanceRequirements.length > 0
  ) {
    caveats.push('Step-free sidewalk and curb-ramp audits are not provided by OSRM.');
  }
  if (
    preferences.selectedVehicle === 'two_wheeler' ||
    preferences.selectedVehicle === 'auto' ||
    preferences.selectedVehicle === 'bus'
  ) {
    caveats.push('Public OSRM uses a standard driving profile; verify vehicle-specific restrictions locally.');
  }
  return { suitabilityReasons: reasons, preferenceCaveats: caveats };
}

export async function findRoutes(
  start: GeoPoint,
  destination: GeoPoint,
  preferences: TravelPreferencesState,
  localHazards: HazardReport[]
): Promise<RoutingResult> {
  const profile = preferences.selectedVehicle === 'walking' ? 'foot' : 'driving';
  const coords = `${start.longitude.toFixed(6)},${start.latitude.toFixed(6)};${destination.longitude.toFixed(6)},${destination.latitude.toFixed(6)}`;
  const url = `https://router.project-osrm.org/route/v1/${profile}/${coords}?alternatives=true&steps=true&geometries=geojson&overview=full`;

  try {
    const controller = new AbortController();
    const timeout = setTimeout(() => controller.abort(), 10000);
    const res = await fetch(url, { signal: controller.signal });
    clearTimeout(timeout);
    if (!res.ok) throw new Error(`HTTP ${res.status}`);
    const data = await res.json();
    if (data?.code !== 'Ok' || !Array.isArray(data?.routes) || data.routes.length === 0) {
      return {
        status: 'unavailable',
        title: 'No routes available',
        reason: data?.message || 'No drivable or walkable path returned between these points.',
      };
    }

    const parsed: RouteAlternative[] = data.routes.slice(0, 3).map(
      (
        routeObj: {
          distance: number;
          duration: number;
          geometry?: { coordinates?: [number, number][] };
          legs?: {
            steps?: {
              name?: string;
              ref?: string;
              distance?: number;
              duration?: number;
              maneuver?: { type?: string; modifier?: string; location?: [number, number] };
            }[];
          }[];
        },
        i: number
      ) => {
        const distanceKm = (routeObj.distance ?? 0) / 1000;
        const durationMinutes = Math.max(1, Math.round((routeObj.duration ?? 0) / 60));
        const geometry: GeoPoint[] = (routeObj.geometry?.coordinates ?? []).map(([lon, lat]) => ({
          latitude: lat,
          longitude: lon,
        }));

        const steps: RouteStep[] = [];
        const roadNames = new Set<string>();
        const highwayRefs = new Set<string>();

        (routeObj.legs ?? []).forEach((leg) => {
          (leg.steps ?? []).forEach((s) => {
            const name = (s.name ?? '').trim();
            const ref = (s.ref ?? '').trim();
            if (name) roadNames.add(name);
            if (ref && isHighwayCode(ref)) highwayRefs.add(ref);
            const displayRoad =
              name && ref ? `${name} (${ref})` : name || ref || 'Unnamed stretch';
            const loc = s.maneuver?.location;
            steps.push({
              instruction: formatStepInstruction(
                s.maneuver?.type ?? '',
                s.maneuver?.modifier ?? '',
                displayRoad
              ),
              roadName: displayRoad,
              distanceMeters: s.distance ?? 0,
              durationSeconds: s.duration ?? 0,
              maneuverLocation: loc ? { latitude: loc[1], longitude: loc[0] } : null,
            });
          });
        });

        const nearbyHazards = localHazards.filter(
          (h) =>
            h.latitude != null &&
            h.longitude != null &&
            isPointNearPolyline(h.latitude, h.longitude, geometry, 2.0)
        );
        const refsArr = Array.from(highwayRefs);
        const roadsArr = Array.from(roadNames);

        const characteristics: string[] = [
          i === 0 ? 'Primary provider route' : `Alternative ${i + 1}`,
        ];
        if (refsArr.length > 0) characteristics.push(`Uses ${refsArr.slice(0, 2).join(', ')}`);
        else if (roadsArr.length > 0) characteristics.push(`Via ${roadsArr.slice(0, 2).join(', ')}`);
        if (nearbyHazards.length > 0) {
          characteristics.push(`${nearbyHazards.length} community hazard(s) nearby`);
        }

        const { suitabilityReasons, preferenceCaveats } = buildReasonsAndCaveats(
          i,
          distanceKm,
          durationMinutes,
          refsArr,
          roadsArr,
          nearbyHazards,
          preferences
        );

        const tollNote = refsArr.some((r) => r.startsWith('NH') || r.startsWith('NE'))
          ? `Includes national highway/expressway segments (${refsArr.slice(0, 2).join(', ')}); toll amounts are not provided by OSRM.`
          : 'Toll data is not provided by the public OSRM routing server.';

        return {
          routeId: `osrm_route_${i + 1}`,
          routeLabel: `Route ${i + 1}`,
          geometry,
          distanceKm,
          durationMinutes,
          characteristics,
          highwayNames: refsArr,
          tollNote,
          roadConditionNote:
            nearbyHazards.length === 0
              ? 'Live road-surface quality data is unavailable from OSRM; 0 local community hazards reported near this route.'
              : `${nearbyHazards.length} community-reported local hazard(s) within 2 km of this route.`,
          suitabilityReasons,
          preferenceCaveats,
          nearbyHazards,
          steps,
          provenance: 'ACTUAL_PROVIDER',
          trafficSegments: [],
        };
      }
    );

    return {
      status: 'success',
      routes: parsed,
      providerName: 'OpenStreetMap / OSRM',
      profileUsed: profile,
    };
  } catch {
    // Graceful offline/sandbox fallback route using geodesic arc
    const distKm = Math.max(0.5, distanceInKm(start.latitude, start.longitude, destination.latitude, destination.longitude) * 1.24);
    const speedKmh = profile === 'foot' ? 4.8 : 48;
    const durationMinutes = Math.max(2, Math.round((distKm / speedKmh) * 60));

    const makeCurve = (offsetScale: number): GeoPoint[] => {
      const pts: GeoPoint[] = [];
      const steps = 28;
      const dLat = destination.latitude - start.latitude;
      const dLon = destination.longitude - start.longitude;
      for (let i = 0; i <= steps; i++) {
        const t = i / steps;
        const bend = Math.sin(Math.PI * t) * offsetScale;
        pts.push({
          latitude: start.latitude + dLat * t - dLon * bend,
          longitude: start.longitude + dLon * t + dLat * bend,
        });
      }
      return pts;
    };

    const g1 = makeCurve(0.06);
    const g2 = makeCurve(-0.1);
    const nearby1 = localHazards.filter(
      (h) => h.latitude != null && h.longitude != null && isPointNearPolyline(h.latitude, h.longitude, g1, 2.0)
    );
    const nearby2 = localHazards.filter(
      (h) => h.latitude != null && h.longitude != null && isPointNearPolyline(h.latitude, h.longitude, g2, 2.0)
    );
    const r1Info = buildReasonsAndCaveats(0, distKm, durationMinutes, [], ['Primary Corridor'], nearby1, preferences);
    const r2Info = buildReasonsAndCaveats(1, distKm * 1.12, Math.round(durationMinutes * 1.16), [], ['Bypass Corridor'], nearby2, preferences);

    const routes: RouteAlternative[] = [
      {
        routeId: 'fallback_route_1',
        routeLabel: 'Route 1',
        geometry: g1,
        distanceKm: distKm,
        durationMinutes,
        characteristics: ['Estimated offline corridor', 'Direct path'],
        highwayNames: [],
        tollNote: 'Live toll information unavailable in offline mode.',
        roadConditionNote: `${nearby1.length} community-reported local hazard(s) within 2 km of this route.`,
        suitabilityReasons: r1Info.suitabilityReasons,
        preferenceCaveats: [
          'Estimated offline corridor shown because live OSRM routing could not be reached.',
          ...r1Info.preferenceCaveats,
        ],
        nearbyHazards: nearby1,
        steps: [
          { instruction: 'Depart from starting location', roadName: 'Starting road', distanceMeters: 300, durationSeconds: 45, maneuverLocation: start },
          { instruction: 'Continue along primary corridor', roadName: 'Estimated corridor', distanceMeters: distKm * 800, durationSeconds: durationMinutes * 45, maneuverLocation: g1[Math.floor(g1.length / 2)] },
          { instruction: 'Arrive at destination', roadName: 'Destination approach', distanceMeters: 200, durationSeconds: 30, maneuverLocation: destination },
        ],
        provenance: 'LOCAL_DEMO',
        trafficSegments: [],
      },
      {
        routeId: 'fallback_route_2',
        routeLabel: 'Route 2',
        geometry: g2,
        distanceKm: distKm * 1.12,
        durationMinutes: Math.round(durationMinutes * 1.16),
        characteristics: ['Alternative corridor', 'Lower-density estimate'],
        highwayNames: [],
        tollNote: 'Live toll information unavailable in offline mode.',
        roadConditionNote: `${nearby2.length} community-reported local hazard(s) within 2 km of this route.`,
        suitabilityReasons: r2Info.suitabilityReasons,
        preferenceCaveats: [
          'Estimated offline corridor shown because live OSRM routing could not be reached.',
          ...r2Info.preferenceCaveats,
        ],
        nearbyHazards: nearby2,
        steps: [
          { instruction: 'Depart from starting location', roadName: 'Starting road', distanceMeters: 300, durationSeconds: 45, maneuverLocation: start },
          { instruction: 'Take alternate bypass corridor', roadName: 'Alternate corridor', distanceMeters: distKm * 900, durationSeconds: durationMinutes * 52, maneuverLocation: g2[Math.floor(g2.length / 2)] },
          { instruction: 'Arrive at destination', roadName: 'Destination approach', distanceMeters: 200, durationSeconds: 30, maneuverLocation: destination },
        ],
        provenance: 'LOCAL_DEMO',
        trafficSegments: [],
      },
    ];

    return {
      status: 'success',
      routes,
      providerName: 'Offline Estimate (OSRM unreachable)',
      profileUsed: profile,
    };
  }
}
