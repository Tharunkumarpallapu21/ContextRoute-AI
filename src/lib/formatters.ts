import { GeoPoint } from '../types/models';

export function formatIndiaDateTime(millis: number): string {
  const d = new Date(millis);
  const dd = String(d.getDate()).padStart(2, '0');
  const mm = String(d.getMonth() + 1).padStart(2, '0');
  const yyyy = d.getFullYear();
  let hh = d.getHours();
  const ampm = hh >= 12 ? 'PM' : 'AM';
  hh = hh % 12 || 12;
  const min = String(d.getMinutes()).padStart(2, '0');
  return `${dd}/${mm}/${yyyy} ${String(hh).padStart(2, '0')}:${min} ${ampm}`;
}

export function computePlusCode(lat: number, lon: number, locality?: string): string {
  const alpha = '23456789CFGHJMPQRVWX';
  const clamp = (v: number, lo: number, hi: number) => Math.min(hi, Math.max(lo, v));
  const adjLat = clamp(lat + 90, 0, 179.99999);
  const adjLon = clamp(lon + 180, 0, 359.99999);

  const c1 = alpha[clamp(Math.floor(adjLat / 8), 0, 19)];
  const c2 = alpha[clamp(Math.floor(adjLon / 18), 0, 19)];
  const latR1 = ((adjLat % 8) * 20) / 8;
  const lonR1 = ((adjLon % 18) * 20) / 18;
  const c3 = alpha[clamp(Math.floor(latR1), 0, 19)];
  const c4 = alpha[clamp(Math.floor(lonR1), 0, 19)];
  const latR2 = (latR1 % 1) * 20;
  const lonR2 = (lonR1 % 1) * 20;
  const c5 = alpha[clamp(Math.floor(latR2), 0, 19)];
  const c6 = alpha[clamp(Math.floor(lonR2), 0, 19)];
  const latR3 = (latR2 % 1) * 20;
  const lonR3 = (lonR2 % 1) * 20;
  const c7 = alpha[clamp(Math.floor(latR3), 0, 19)];
  const c8 = alpha[clamp(Math.floor(lonR3), 0, 19)];

  const shortCode = `${c1}${c2}${c3}${c4}+${c5}${c6}${c7}${c8}`.slice(2);
  return locality ? `${shortCode} ${locality}`.trim() : shortCode;
}

export function formatRelativeAge(createdMillis: number, nowMillis = Date.now()): string {
  const diffMs = Math.max(0, nowMillis - createdMillis);
  const minutes = Math.floor(diffMs / 60_000);
  const hours = Math.floor(diffMs / 3_600_000);
  if (minutes < 1) return 'Just now';
  if (minutes < 60) return `${minutes} min ago`;
  if (hours < 24) return `${hours} hr ago`;
  return formatIndiaDateTime(createdMillis);
}

export function formatEtaMinutes(minutes: number): string {
  if (minutes < 1) return '< 1 min';
  const hrs = Math.floor(minutes / 60);
  const rem = minutes % 60;
  if (hrs === 0) return `${minutes} min`;
  if (rem === 0) return `${hrs} hr`;
  return `${hrs} hr ${rem} min`;
}

export function formatDistanceKm(km: number): string {
  if (km < 1) return `${Math.round(km * 1000)} m`;
  if (km < 10) return `${km.toFixed(1)} km`;
  return `${Math.round(km)} km`;
}

export function formatBytes(bytes: number): string {
  if (bytes <= 0) return '0 B';
  if (bytes < 1024) return `${bytes} B`;
  const kb = bytes / 1024;
  if (kb < 1024) return `${kb.toFixed(1)} KB`;
  return `${(kb / 1024).toFixed(2)} MB`;
}

export function distanceInKm(lat1: number, lon1: number, lat2: number, lon2: number): number {
  const R = 6371.0;
  const toRad = (deg: number) => (deg * Math.PI) / 180;
  const dLat = toRad(lat2 - lat1);
  const dLon = toRad(lon2 - lon1);
  const a =
    Math.sin(dLat / 2) ** 2 +
    Math.cos(toRad(lat1)) * Math.cos(toRad(lat2)) * Math.sin(dLon / 2) ** 2;
  return R * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
}

function pointToSegmentDistanceKm(
  pLat: number,
  pLon: number,
  a: GeoPoint,
  b: GeoPoint
): number {
  const dLat = b.latitude - a.latitude;
  const dLon = b.longitude - a.longitude;
  const lenSq = dLat * dLat + dLon * dLon;
  if (lenSq === 0) return distanceInKm(pLat, pLon, a.latitude, a.longitude);
  const t = Math.min(
    1,
    Math.max(0, ((pLat - a.latitude) * dLat + (pLon - a.longitude) * dLon) / lenSq)
  );
  return distanceInKm(pLat, pLon, a.latitude + t * dLat, a.longitude + t * dLon);
}

export function isPointNearPolyline(
  latitude: number,
  longitude: number,
  polyline: GeoPoint[],
  thresholdKm = 2.0
): boolean {
  if (polyline.length === 0) return false;
  if (polyline.length === 1) {
    return distanceInKm(latitude, longitude, polyline[0].latitude, polyline[0].longitude) <= thresholdKm;
  }
  for (let i = 0; i < polyline.length - 1; i++) {
    const a = polyline[i];
    const b = polyline[i + 1];
    const minLat = Math.min(a.latitude, b.latitude) - 0.1;
    const maxLat = Math.max(a.latitude, b.latitude) + 0.1;
    const minLon = Math.min(a.longitude, b.longitude) - 0.1;
    const maxLon = Math.max(a.longitude, b.longitude) + 0.1;
    if (latitude < minLat || latitude > maxLat || longitude < minLon || longitude > maxLon) continue;
    if (pointToSegmentDistanceKm(latitude, longitude, a, b) <= thresholdKm) return true;
  }
  return false;
}

export function defaultAvatarGenderForName(fullName: string): 'MALE' | 'FEMALE' {
  const clean = fullName.trim().toLowerCase();
  if (!clean) return 'FEMALE';
  const tokens = clean.split(/[^a-z0-9]+/).filter(Boolean);
  if (!tokens.length) return 'FEMALE';
  const first = tokens[0];
  const malePrefixes = new Set(['mr', 'mister', 'sri', 'shri', 'master', 'sir', 'lord']);
  const femalePrefixes = new Set(['ms', 'mrs', 'miss', 'smt', 'shrimati', 'lady', 'madam']);
  if (malePrefixes.has(first)) return 'MALE';
  if (femalePrefixes.has(first)) return 'FEMALE';
  const candidate = tokens.length > 1 && first.length <= 3 ? tokens[1] : first;
  const maleNames = new Set([
    'tharun', 'tarun', 'arjun', 'rahul', 'karthik', 'sai', 'rohan', 'vikram', 'anil', 'suresh',
    'ramesh', 'krishna', 'mahesh', 'naresh', 'praveen', 'rajesh', 'venkat', 'ravi', 'kiran', 'ajay',
    'vijay', 'nikhil', 'varun', 'aditya', 'siddharth', 'pranav', 'abhishek', 'harsha', 'teja', 'charan',
    'surya', 'srikanth', 'srinivas', 'balaji', 'senthil', 'ganesh', 'sanjay', 'ashok', 'deepak', 'dinesh',
    'gowtham', 'gautam', 'hemanth', 'jagadeesh', 'karan', 'manish', 'naveen', 'pavan', 'pawan', 'raghav',
    'raja', 'ram', 'rishi', 'sachin', 'satish', 'shiva', 'sumanth', 'vamsi', 'vasu', 'vignesh',
    'vishnu', 'yash', 'alex', 'john', 'david', 'michael', 'robert', 'james', 'william', 'daniel',
    'matthew', 'joseph', 'andrew', 'mohammad', 'mohammed', 'ali', 'ahmed', 'hassan', 'hussein', 'omar',
    'ibrahim', 'youssef', 'mustafa', 'paul', 'peter', 'mark', 'steve', 'steven', 'chris', 'brian',
    'kevin', 'eric', 'adam', 'ryan', 'jason', 'justin', 'brandon', 'sam', 'samuel', 'tom', 'thomas',
  ]);
  return maleNames.has(candidate) ? 'MALE' : 'FEMALE';
}
