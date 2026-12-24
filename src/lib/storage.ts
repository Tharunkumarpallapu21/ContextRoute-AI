import {
  AppSettingsState,
  HazardReport,
  RecentSearchEntry,
  TravelPreferencesState,
  UserProfile,
} from '../types/models';

const KEYS = {
  PROFILE: 'cr_user_profile',
  SETTINGS: 'cr_app_settings',
  SAVED_DEST_IDS: 'cr_saved_destinations',
  RECENT_SEARCHES: 'cr_recent_searches',
  HAZARD_REPORTS: 'cr_hazard_reports',
  TRAVEL_PREFS: 'cr_travel_prefs',
} as const;

function readJson<T>(key: string, fallback: T): T {
  try {
    const raw = localStorage.getItem(key);
    if (!raw) return fallback;
    return JSON.parse(raw) as T;
  } catch {
    return fallback;
  }
}

function writeJson<T>(key: string, value: T): void {
  try {
    localStorage.setItem(key, JSON.stringify(value));
  } catch {
    // Ignore storage quota errors
  }
}

export const defaultProfile: UserProfile = {
  displayName: '',
  avatarColorIndex: 0,
  emergencyContactName: '',
  emergencyContactPhone: '',
};

export const defaultSettings: AppSettingsState = {
  appearanceMode: 'system',
  showOsmTiles: true,
  showMapZoomControls: true,
};

export const defaultTravelPrefs: TravelPreferencesState = {
  selectedPurpose: null,
  travellingWith: [],
  assistanceRequirements: [],
  selectedVehicle: null,
  routePreferences: [],
};

export const storage = {
  getProfile: (): UserProfile => ({ ...defaultProfile, ...readJson<Partial<UserProfile>>(KEYS.PROFILE, {}) }),
  setProfile: (p: UserProfile) => writeJson(KEYS.PROFILE, p),

  getSettings: (): AppSettingsState => ({ ...defaultSettings, ...readJson<Partial<AppSettingsState>>(KEYS.SETTINGS, {}) }),
  setSettings: (s: AppSettingsState) => writeJson(KEYS.SETTINGS, s),

  getSavedIds: (): string[] => readJson<string[]>(KEYS.SAVED_DEST_IDS, []),
  setSavedIds: (ids: string[]) => writeJson(KEYS.SAVED_DEST_IDS, ids),

  getRecentSearches: (): RecentSearchEntry[] => readJson<RecentSearchEntry[]>(KEYS.RECENT_SEARCHES, []),
  setRecentSearches: (items: RecentSearchEntry[]) => writeJson(KEYS.RECENT_SEARCHES, items.slice(0, 30)),

  getHazards: (): HazardReport[] => readJson<HazardReport[]>(KEYS.HAZARD_REPORTS, []),
  setHazards: (items: HazardReport[]) => writeJson(KEYS.HAZARD_REPORTS, items),

  getTravelPrefs: (): TravelPreferencesState => ({
    ...defaultTravelPrefs,
    ...readJson<Partial<TravelPreferencesState>>(KEYS.TRAVEL_PREFS, {}),
  }),
  setTravelPrefs: (p: TravelPreferencesState) => writeJson(KEYS.TRAVEL_PREFS, p),

  estimateStorageBytes(): number {
    let total = 0;
    Object.values(KEYS).forEach((k) => {
      const val = localStorage.getItem(k);
      if (val) total += val.length * 2;
    });
    return total;
  },
};
