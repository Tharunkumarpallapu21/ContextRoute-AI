import type { AvatarGender, GeoPoint } from '../types';

export function distanceInKm(
  fromLat: number,
  fromLon: number,
  toLat: number,
  toLon: number
): number {
  const earthRadiusKm = 6371.0;
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(toLat - fromLat);
  const dLon = toRad(toLon - fromLon);
  const a =
    Math.sin(dLat / 2) * Math.sin(dLat / 2) +
    Math.cos(toRad(fromLat)) *
      Math.cos(toRad(toLat)) *
      Math.sin(dLon / 2) *
      Math.sin(dLon / 2);
  const c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
  return earthRadiusKm * c;
}

export function formatDistanceKm(km: number): string {
  if (km < 10.0) {
    return `${km.toFixed(1)} km`;
  }
  return `${Math.round(km)} km`;
}

export function formatMeters(meters: number): string {
  if (meters < 1000) {
    return `${Math.max(10, Math.round(meters / 10) * 10)} m`;
  }
  return formatDistanceKm(meters / 1000);
}

export function formatEtaMinutes(minutes: number): string {
  if (minutes < 1) return '< 1 min';
  const hrs = Math.floor(minutes / 60);
  const rem = minutes % 60;
  if (hrs === 0) return `${minutes} min`;
  if (rem === 0) return `${hrs} hr`;
  return `${hrs} hr ${rem} min`;
}

export function formatIndiaDateTime(millis: number, nowMillis = Date.now()): string {
  const now = new Date(nowMillis);
  const date = new Date(millis);
  const sameDay = (a: Date, b: Date) =>
    a.getFullYear() === b.getFullYear() &&
    a.getMonth() === b.getMonth() &&
    a.getDate() === b.getDate();

  const tomorrow = new Date(now);
  tomorrow.setDate(now.getDate() + 1);
  const yesterday = new Date(now);
  yesterday.setDate(now.getDate() - 1);

  const clock = date.toLocaleTimeString('en-IN', {
    hour: 'numeric',
    minute: '2-digit',
    hour12: true,
  });

  if (sameDay(date, now)) return `Today, ${clock}`;
  if (sameDay(date, tomorrow)) return `Tomorrow, ${clock}`;
  if (sameDay(date, yesterday)) return `Yesterday, ${clock}`;
  return date.toLocaleDateString('en-IN', {
    weekday: 'short',
    day: 'numeric',
    month: 'short',
    year: 'numeric',
  }) + `, ${clock}`;
}

export function formatRelativeAge(createdMillis: number, nowMillis = Date.now()): string {
  const diffMs = Math.max(0, nowMillis - createdMillis);
  const minutes = Math.floor(diffMs / 60_000);
  const hours = Math.floor(diffMs / 3_600_000);
  if (minutes < 1) return 'Just now';
  if (minutes < 60) return `${minutes} min ago`;
  if (hours < 24) return `${hours} hr ago`;
  return formatIndiaDateTime(createdMillis, nowMillis);
}

export function formatBytes(bytes: number): string {
  if (bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  const kb = bytes / 1024;
  if (kb < 1024) return `${kb.toFixed(1)} KB`;
  const mb = kb / 1024;
  return `${mb.toFixed(2)} MB`;
}

export function computePlusCode(lat: number, lon: number, locality?: string): string {
  const alphabet = '23456789CFGHJMPQRVWX';
  const clamp = (v: number, lo: number, hi: number) => Math.max(lo, Math.min(hi, v));
  const adjLat = clamp(lat + 90.0, 0, 179.99999);
  const adjLon = clamp(lon + 180.0, 0, 359.99999);

  const c1 = alphabet[clamp(Math.floor(adjLat / 8.0), 0, 19)];
  const c2 = alphabet[clamp(Math.floor(adjLon / 18.0), 0, 19)];
  const latRem1 = ((adjLat % 8.0) * 20.0) / 8.0;
  const lonRem1 = ((adjLon % 18.0) * 20.0) / 18.0;
  const c3 = alphabet[clamp(Math.floor(latRem1), 0, 19)];
  const c4 = alphabet[clamp(Math.floor(lonRem1), 0, 19)];
  const latRem2 = (latRem1 % 1.0) * 20.0;
  const lonRem2 = (lonRem1 % 1.0) * 20.0;
  const c5 = alphabet[clamp(Math.floor(latRem2), 0, 19)];
  const c6 = alphabet[clamp(Math.floor(lonRem2), 0, 19)];
  const latRem3 = (latRem2 % 1.0) * 20.0;
  const lonRem3 = (lonRem2 % 1.0) * 20.0;
  const c7 = alphabet[clamp(Math.floor(latRem3), 0, 19)];
  const c8 = alphabet[clamp(Math.floor(lonRem3), 0, 19)];

  const shortCode = `${c3}${c4}${c5}${c6}+${c7}${c8}`;
  return locality && locality.trim() ? `${shortCode} ${locality.trim()}` : shortCode;
}

function pointToSegmentDistanceKm(
  pLat: number,
  pLon: number,
  a: GeoPoint,
  b: GeoPoint
): number {
  const dABLat = b.latitude - a.latitude;
  const dABLon = b.longitude - a.longitude;
  const lenSq = dABLat * dABLat + dABLon * dABLon;
  if (lenSq === 0) {
    return distanceInKm(pLat, pLon, a.latitude, a.longitude);
  }
  const t = Math.max(
    0,
    Math.min(1, ((pLat - a.latitude) * dABLat + (pLon - a.longitude) * dABLon) / lenSq)
  );
  const projLat = a.latitude + t * dABLat;
  const projLon = a.longitude + t * dABLon;
  return distanceInKm(pLat, pLon, projLat, projLon);
}

export function isPointNearPolyline(
  latitude: number,
  longitude: number,
  polyline: GeoPoint[],
  thresholdKm = 2.0
): boolean {
  if (polyline.length === 0) return false;
  if (polyline.length === 1) {
    return (
      distanceInKm(latitude, longitude, polyline[0].latitude, polyline[0].longitude) <=
      thresholdKm
    );
  }
  for (let i = 0; i < polyline.length - 1; i++) {
    const a = polyline[i];
    const b = polyline[i + 1];
    const minLat = Math.min(a.latitude, b.latitude) - 0.1;
    const maxLat = Math.max(a.latitude, b.latitude) + 0.1;
    const minLon = Math.min(a.longitude, b.longitude) - 0.1;
    const maxLon = Math.max(a.longitude, b.longitude) + 0.1;
    if (latitude < minLat || latitude > maxLat || longitude < minLon || longitude > maxLon) {
      continue;
    }
    if (pointToSegmentDistanceKm(latitude, longitude, a, b) <= thresholdKm) {
      return true;
    }
  }
  return false;
}

export function decodePolyline5(encoded: string): GeoPoint[] {
  const poly: GeoPoint[] = [];
  let index = 0;
  let lat = 0;
  let lng = 0;

  while (index < encoded.length) {
    let b: number;
    let shift = 0;
    let result = 0;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20 && index < encoded.length);
    const dlat = (result & 1) !== 0 ? ~(result >> 1) : result >> 1;
    lat += dlat;

    shift = 0;
    result = 0;
    do {
      b = encoded.charCodeAt(index++) - 63;
      result |= (b & 0x1f) << shift;
      shift += 5;
    } while (b >= 0x20 && index < encoded.length);
    const dlng = (result & 1) !== 0 ? ~(result >> 1) : result >> 1;
    lng += dlng;

    poly.push({ latitude: lat / 1e5, longitude: lng / 1e5 });
  }
  return poly;
}

export function defaultAvatarGenderForName(fullName: string): AvatarGender {
  const cleanName = fullName.trim().toLowerCase();
  if (!cleanName) return 'FEMALE';
  const tokens = cleanName.split(/[^a-z0-9]+/).filter(Boolean);
  if (tokens.length === 0) return 'FEMALE';

  const first = tokens[0];
  const malePrefixes = new Set(['mr', 'mister', 'sri', 'shri', 'master', 'sir', 'lord']);
  const femalePrefixes = new Set(['ms', 'mrs', 'miss', 'smt', 'shrimati', 'lady', 'madam']);
  if (malePrefixes.has(first)) return 'MALE';
  if (femalePrefixes.has(first)) return 'FEMALE';

  const candidate =
    tokens.length > 1 && first.length <= 3 ? tokens[1] : first;

  const maleNames = new Set([
    'tharun', 'tarun', 'arjun', 'rahul', 'karthik', 'sai', 'rohan', 'vikram', 'anil', 'suresh',
    'ramesh', 'krishna', 'mahesh', 'naresh', 'praveen', 'rajesh', 'venkat', 'ravi', 'kiran', 'ajay',
    'vijay', 'nikhil', 'varun', 'aditya', 'siddharth', 'pranav', 'abhishek', 'harsha', 'teja', 'charan',
    'surya', 'srikanth', 'srinivas', 'balaji', 'senthil', 'ganesh', 'sanjay', 'ashok', 'deepak', 'dinesh',
    'gowtham', 'gautam', 'hemanth', 'jagadeesh', 'karan', 'manish', 'naveen', 'pavan', 'pawan', 'raghav',
    'raja', 'ram', 'rishi', 'sachin', 'satish', 'shiva', 'sumanth', 'vamsi', 'vasu', 'vignesh',
    'vishnu', 'yash', 'alex', 'john', 'david', 'michael', 'robert', 'james', 'william', 'daniel',
    'matthew', 'joseph', 'andrew', 'mohammad', 'mohammed', 'ali', 'ahmed', 'hassan', 'hussein', 'omar',
    'ibrahim', 'mustafa', 'paul', 'peter', 'mark', 'steve', 'steven', 'chris', 'brian', 'kevin',
    'eric', 'adam', 'ryan', 'jason', 'justin', 'brandon', 'sam', 'samuel', 'tom', 'thomas',
  ]);
  return maleNames.has(candidate) ? 'MALE' : 'FEMALE';
}
