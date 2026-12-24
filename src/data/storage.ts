import type {
  AppSettingsState,
  HazardReport,
  RecentSearchEntry,
  TravelPreferencesState,
  UserProfile,
} from '../types';

const KEYS = {
  SAVED_PLACES: 'contextroute_saved_places',
  RECENT_SEARCHES: 'contextroute_recent_searches',
  HAZARD_REPORTS: 'contextroute_hazard_reports',
  TRAVEL_PREFS: 'contextroute_travel_prefs',
  USER_PROFILE: 'contextroute_user_profile',
  SETTINGS: 'contextroute_settings',
  ROUTE_CACHE: 'contextroute_route_cache',
} as const;

export const DEFAULT_USER_PROFILE: UserProfile = {
  displayName: '',
  avatarColorIndex: 0,
  emergencyContactName: '',
  emergencyContactPhone: '',
  photoDataUrl: '',
};

export const DEFAULT_SETTINGS: AppSettingsState = {
  appearanceMode: 'light',
  showOsmTiles: true,
  showMapZoomControls: true,
};

export const DEFAULT_TRAVEL_PREFS: TravelPreferencesState = {
  selectedPurpose: 'daily_commute',
  travellingWith: [],
  assistanceRequirements: [],
  selectedVehicle: 'car',
  routePreferences: ['better_road_quality'],
};

function readJson<T>(key: string, fallback: T): T {
  try {
    const raw = window.localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeJson<T>(key: string, value: T): void {
  try {
    window.localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors safely
  }
}

export const storage = {
  getSavedIds: (): string[] => readJson<string[]>(KEYS.SAVED_PLACES, []),
  setSavedIds: (ids: string[]) => writeJson(KEYS.SAVED_PLACES, ids),

  getRecentSearches: (): RecentSearchEntry[] =>
    readJson<RecentSearchEntry[]>(KEYS.RECENT_SEARCHES, []),
  setRecentSearches: (entries: RecentSearchEntry[]) =>
    writeJson(KEYS.RECENT_SEARCHES, entries.slice(0, 30)),

  getHazardReports: (): HazardReport[] =>
    readJson<HazardReport[]>(KEYS.HAZARD_REPORTS, []),
  setHazardReports: (reports: HazardReport[]) =>
    writeJson(KEYS.HAZARD_REPORTS, reports),

  getTravelPrefs: (): TravelPreferencesState =>
    readJson<TravelPreferencesState>(KEYS.TRAVEL_PREFS, DEFAULT_TRAVEL_PREFS),
  setTravelPrefs: (prefs: TravelPreferencesState) =>
    writeJson(KEYS.TRAVEL_PREFS, prefs),

  getUserProfile: (): UserProfile =>
    readJson<UserProfile>(KEYS.USER_PROFILE, DEFAULT_USER_PROFILE),
  setUserProfile: (profile: UserProfile) =>
    writeJson(KEYS.USER_PROFILE, profile),

  getSettings: (): AppSettingsState =>
    readJson<AppSettingsState>(KEYS.SETTINGS, DEFAULT_SETTINGS),
  setSettings: (settings: AppSettingsState) =>
    writeJson(KEYS.SETTINGS, settings),

  getRouteCacheSize: (): number => {
    try {
      const raw = window.localStorage.getItem(KEYS.ROUTE_CACHE);
      return raw ? new Blob([raw]).size : 0;
    } catch {
      return 0;
    }
  },
  clearRouteCache: () => {
    try {
      window.localStorage.removeItem(KEYS.ROUTE_CACHE);
    } catch {
      // ignore
    }
  },

  getStorageStats: () => {
    const sizeOf = (key: string) => {
      try {
        const raw = window.localStorage.getItem(key);
        return raw ? new Blob([raw]).size : 0;
      } catch {
        return 0;
      }
    };
    return {
      savedBytes: sizeOf(KEYS.SAVED_PLACES),
      recentBytes: sizeOf(KEYS.RECENT_SEARCHES),
      hazardBytes: sizeOf(KEYS.HAZARD_REPORTS),
      routeCacheBytes: sizeOf(KEYS.ROUTE_CACHE),
      totalBytes:
        sizeOf(KEYS.SAVED_PLACES) +
        sizeOf(KEYS.RECENT_SEARCHES) +
        sizeOf(KEYS.HAZARD_REPORTS) +
        sizeOf(KEYS.TRAVEL_PREFS) +
        sizeOf(KEYS.USER_PROFILE) +
        sizeOf(KEYS.SETTINGS) +
        sizeOf(KEYS.ROUTE_CACHE),
    };
  },
};
