# ContextRoute AI — Icon & 3D Illustration Integration Report

**Audit Date:** 2026-12-24  
**Runtime Stack:** React + TypeScript + Vite Web Application (`src/`, `public/assets/ic_3d/`)  
**Centralized Registry:** `src/data/iconRegistry.ts` (`CONTEXT_ROUTE_ICON_REGISTRY` + `<Iso3DAsset />`)  
**Companion Manifest:** `ICON_ASSET_MANIFEST.json`

> **Platform Note:** This workspace contains the React/Vite app (no Kotlin/Compose `app/src/main/res/drawable-nodpi/` directory is present). All 24 approved illustrations were converted to transparent `srgba` WebPs in `public/assets/ic_3d/` using outer-border floodfill (preserving dark tires, windows, helmets, and asphalt).

---

## 1. Inventory Summary (95 Placements)

| Metric | Count | Notes |
|---|---|---|
| **Total Placements Audited** | **95** | Categories 01–09 (59 placements) + Categories 10–11 (36 placements) |
| **Custom 3D WebP Assets (`3d_webp`)** | **24** | 24/24 converted, registered in `src/data/iconRegistry.ts`, 1.4 MB total |
| — Actively Integrated On-Screen | 19 | Rendered via `<Iso3DAsset />` with `object-contain`, zero tint/filter |
| — Registered & Ready for Future Slot | 5 | `pilgrimage_family`, `weekend_trip`, `college_commute`, `eco_travel`, `saved_home` |
| **Intentional Reuse Mappings (`reused`)** | **4** | `smooth_paved`, `safest`, `heavy_vehicle` hero fallback, `eco_travel` alias |
| **Vector / Photo Fallbacks & Controls (`vector`)** | **62** | 29 in Categories 01–09 (incl. 12 real Explore photos & hazard SVGs) + 33 UI controls in Categories 10–11 |
| **Omitted / Non-Applicable (`na`)** | **5** | Walking mode, Quick Favourite, Microphone, Login, Logout |

---

## 2. All 24 Custom 3D WebP Assets & Reuse Mappings

| # | Asset (`public/assets/ic_3d/`) | Dimensions / Size | Master (`public/assets/aistudio/`) | Active Placement(s) & Reuse |
|---|---|---|---|---|
| 01 | `ic_3d_emergency_help.webp` | 512×471 · 51 KB | `WhatsApp_Image_2026-12-24_at_10.16.32_PM_bf30ccd9.jpeg` | `EmergencyScreens.tsx` top alert card |
| 02 | `ic_3d_road_preferences_hero.webp` | 512×507 · 71 KB | `WhatsApp_Image_2026-12-24_at_10.16.33_PM_6f4ab028.jpeg` | `LocationSearchScreen.tsx` Step 4 hero + **reused** for `smooth_paved` |
| 03 | `ic_3d_route_alternatives.webp` | 512×476 · 80 KB | `WhatsApp_Image_2026-12-24_at_10.16.34_PM_eabbfeb6.jpeg` | `LocationSearchScreen.tsx` Step 5 hero + **reused** for `safest` & `RouteScreens.tsx` header |
| 04 | `ic_3d_location_select.webp` | 512×508 · 66 KB | `WhatsApp_Image_2026-12-24_at_10.16.35_PM_1a4b331e.jpeg` | `LocationSearchScreen.tsx` Step 1 hero |
| 05 | `ic_3d_family_trip.webp` | 512×500 · 73 KB | `WhatsApp_Image_2026-12-24_at_10.16.36_PM_1d2ed2a7.jpeg` | `LocationSearchScreen.tsx` Step 2 `family_trip` card + hero |
| 06 | `ic_3d_vehicles_hero.webp` | 512×505 · 59 KB | `WhatsApp_Image_2026-12-24_at_10.16.36_PM__1__40e0e90c.jpeg` | `LocationSearchScreen.tsx` Step 3 hero fallback (`suv` / `heavy_vehicle`) |
| 07 | `ic_3d_recent_searches.webp` | 512×496 · 60 KB | `WhatsApp_Image_2026-12-24_at_10.16.36_PM__2__e8ea1908.jpeg` | `ProfileScreens.tsx` `RecentSearchesScreen` empty state |
| 08 | `ic_3d_saved_office.webp` | 512×502 · 49 KB | `WhatsApp_Image_2026-12-24_at_10.16.36_PM__3__a1659226.jpeg` | `ProfileScreens.tsx` `SavedPlacesScreen` empty state |
| 09 | `ic_3d_plan_journey.webp` | 512×498 · 65 KB | `WhatsApp_Image_2026-12-24_at_10.16.37_PM_cfb5d7b3.jpeg` | `RouteScreens.tsx` `Finding your routes` loading card |
| 10 | `ic_3d_current_location.webp` | 512×494 · 68 KB | `WhatsApp_Image_2026-12-24_at_10.16.37_PM__1__fabf40a9.jpeg` | `EmergencyScreens.tsx` `Your location` card |
| 11 | `ic_3d_starting_point.webp` | 512×490 · 60 KB | `WhatsApp_Image_2026-12-24_at_10.16.37_PM__2__379c3d39.jpeg` | `LocationSearchScreen.tsx` Step 1 origin button |
| 12 | `ic_3d_saved_home.webp` | 512×489 · 58 KB | `WhatsApp_Image_2026-12-24_at_10.16.38_PM_a70f86ee.jpeg` | Registered in `iconRegistry.ts` (Home shortcut) |
| 13 | `ic_3d_eco_travel.webp` | 512×490 · 66 KB | `WhatsApp_Image_2026-12-24_at_10.16.38_PM__1__0c6503d5.jpeg` | Registered in `iconRegistry.ts` (**reusable** for eco route/context) |
| 14 | `ic_3d_weekend_trip.webp` | 512×437 · 61 KB | `WhatsApp_Image_2026-12-24_at_10.16.38_PM__2__b297683e.jpeg` | Registered in `iconRegistry.ts` (Weekend trip slot) |
| 15 | `ic_3d_pilgrimage_family.webp` | 512×472 · 66 KB | `WhatsApp_Image_2026-12-24_at_10.16.38_PM__3__ba362c71.jpeg` | Registered in `iconRegistry.ts` (Pilgrimage purpose slot) |
| 16 | `ic_3d_college_commute.webp` | 512×497 · 65 KB | `WhatsApp_Image_2026-12-24_at_10.16.39_PM_715f4a95.jpeg` | Registered in `iconRegistry.ts` (College commute slot) |
| 17 | `ic_3d_emergency_urgent.webp` | 512×480 · 56 KB | `WhatsApp_Image_2026-12-24_at_10.16.39_PM__1__a83b7fe3.jpeg` | `LocationSearchScreen.tsx` Step 2 `emergency_urgent` card + hero |
| 18 | `ic_3d_daily_commute.webp` | 512×496 · 64 KB | `WhatsApp_Image_2026-12-24_at_10.16.39_PM__2__179a4418.jpeg` | `LocationSearchScreen.tsx` Step 2 `daily_commute` card + hero |
| 19 | `ic_3d_fuel_efficient.webp` | 512×464 · 52 KB | `WhatsApp_Image_2026-12-24_at_10.16.40_PM_5644db05.jpeg` | `LocationSearchScreen.tsx` Step 5 `fuel_efficient` branch wired |
| 20 | `ic_3d_fuel_ev_station.webp` | 512×376 · 44 KB | `WhatsApp_Image_2026-12-24_at_10.16.40_PM__1__e70a56d0.jpeg` | `ExploreScreens.tsx` `NearbyPlacesScreen` `FUEL_STATIONS` rows |
| 21 | `ic_3d_vehicle_two_wheeler.webp` | 512×463 · 50 KB | `WhatsApp_Image_2026-12-24_at_10.16.40_PM__2__a6452d7b.jpeg` | `LocationSearchScreen.tsx` Step 3 `two_wheeler` card + hero |
| 22 | `ic_3d_vehicle_bus.webp` | 512×352 · 44 KB | `WhatsApp_Image_2026-12-24_at_10.16.41_PM_3fb2c9a7.jpeg` | `LocationSearchScreen.tsx` Step 3 `bus` card + hero |
| 23 | `ic_3d_vehicle_car.webp` | 512×419 · 55 KB | `WhatsApp_Image_2026-12-24_at_10.16.41_PM__1__b4671f24.jpeg` | `LocationSearchScreen.tsx` Step 3 `car` card + hero |
| 24 | `ic_3d_vehicle_auto.webp` | 512×463 · 43 KB | `WhatsApp_Image_2026-12-24_at_10.16.41_PM__2__af6b0d64.jpeg` | `LocationSearchScreen.tsx` Step 3 `auto_cab` card + hero |

---

## 3. Functional Vector Controls (Categories 10–11)

- **Map & Navigation (IDs `60`–`77`):** `lucide-react` lightweight vector icons (`ArrowLeft`, `LocateFixed`, `MapPin`, `Navigation`, `ArrowUpDown`, `Compass`, `Map`, `Route`), Leaflet zoom controls, bottom nav pill isometric icons (`IsoNavHome`, `IsoNavExplore`, `IsoNavReport`), `IsoTrafficMini`, and `IsoStepperIcon(1–5)`.
- **General Interface (IDs `78`–`92`):** `lucide-react` icons (`Search`, `X`, `Check`, `Bookmark`, `BookmarkCheck`, `Share2`, `RefreshCw`, `Phone`, `Copy`, `Settings`, `Trash2`, `Camera`, `History`, `ChevronRight`, `AlertTriangle`).
- **Omitted Controls (IDs `93`–`95`):** Voice microphone, Login/Sign In, Logout/Sign Out are intentionally omitted because the app uses a local-first profile with no authentication backend or voice search flow.

---

## 4. Missing or Non-Applicable Placements

| ID(s) | Placement | Reason |
|---|---|---|
| `25` | Walking / Pedestrian mode | Excluded from Step 3 `DISPLAY_VEHICLE_IDS` |
| `40` | Quick Saved Place: Favourite | Dedicated quick-places drawer not in current UI |
| `93` | Voice Search Microphone | Voice input not implemented |
| `94`–`95` | Login / Logout | Local-first profile; no authentication flow |
| `08`, `16`–`18`, `23`, `27`–`30`, `34`–`36`, `42`–`46`, `51`–`59` | Remaining wizard/hazard/emergency cards | Retained crisp inline SVG fallbacks (`IsometricIllustrations.tsx`, `BrandAndIcons.tsx`) — no forced unrelated 3D image matches |
| `48` | Explore Discover by Category (12 cards) | Uses real photography (`/assets/img_cat_*.jpg`, `/assets/img_dest_taj_mahal.jpg`) per explicit user requirement |

---

## 5. Updated Screens & Modified Files

- `src/data/iconRegistry.ts` *(created)* — Centralized registry + `<Iso3DAsset />` helper (`React.createElement('img', ...)`).
- `src/screens/LocationSearchScreen.tsx` — Step 1–5 hero illustrations, Step 1 origin button, Step 2 (`daily_commute`, `family_trip`, `emergency_urgent`), Step 3 dynamic hero + cards (`two_wheeler`, `car`, `auto_cab`, `bus`), Step 4 `smooth_paved`, Step 5 `safest` & `fuel_efficient`.
- `src/screens/RouteScreens.tsx` — Header `route_alternatives` accent + `Finding your routes` `plan_journey` illustration.
- `src/screens/EmergencyScreens.tsx` — Top alert card `emergency_help` + `Your location` `current_location`.
- `src/screens/ProfileScreens.tsx` — `SavedPlacesScreen` (`saved_office`) & `RecentSearchesScreen` (`recent_searches`) empty states.
- `src/screens/ExploreScreens.tsx` — `NearbyPlacesScreen` `FUEL_STATIONS` rows (`fuel_ev_station`) + 12 real photographic Discover by Category cards.
- `src/index.css` — Seamless Explore header blend into `#F5F7FA`.

---

## 6. Visual & Code QA Checklist

| # | Check | Result | Evidence / Notes |
|---|---|---|---|
| 1 | Zero broken image paths, missing imports, or TS/build errors | **PASS** | Automated scan of every `/assets/...` reference in `src/` found 0 missing files; `vite build` & `tsc --noEmit` both succeeded |
| 2 | All 24 `ic_3d/*.webp` render with `object-contain` and genuine transparency | **PASS** | All 24 files verified `srgba` with `corner=srgba(0,0,0,0)`; `<Iso3DAsset />` uses `object-contain`, zero `filter`/tint/border/box |
| 3 | Step 3 dynamically swaps hero for `two_wheeler`, `car`, `auto_cab`, `bus` with `vehicles_hero` fallback | **PASS** | Verified in `LocationSearchScreen.tsx` lines 538–548 |
| 4 | `ExploreScreens.tsx` `FUEL_STATIONS` rows render `ic_3d_fuel_ev_station.webp` cleanly on mobile | **PASS** | `size={48}` with `shrink-0`, `flex items-center gap-3`, `min-w-0 flex-1`, and `truncate` on text prevent clipping or overlap |
| 5 | 5-step progress indicator evenly spaced with active/completed/pending states | **PASS** | `w-[50px] h-[50px]` circular nodes with `flex-1` connectors, `#2E7D32` checkmarks, and `text-[11px]` labels (`LocationSearchScreen.tsx` lines 470–520) |
| 6 | Emergency actions immediately accessible with clear labels & touch targets | **PASS (minor note)** | Clear crimson `Call 112` (`h-[46px]`) and `Share location` (`h-[40px]`) actions right at the top; optionally bump `Share location` to `h-[48px]` in a future polish pass for strict 48 px compliance |
| 7 | Original masters in `public/assets/aistudio/` documented separately for bundle exclusion | **PASS** | `public/assets/aistudio/` holds **31 files / 6.9 MB** (24 original JPEG masters + 7 reference screenshots); exclude from production `dist/` via build filter if desired |

---

## 7. Production Build & TypeScript Results

- **`compile_applet` (`vite build --minify false --sourcemap false`):** **PASSED** — Build succeeded with zero errors.
- **`lint_applet` (`tsc --noEmit`):** **PASSED** — Exit code `0`, zero TypeScript errors.
- **Runtime WebP Asset Footprint (`public/assets/ic_3d/`):** **1.4 MB** across 24 transparent WebP files (43–80 KB each).
- **Master / Reference Directory (`public/assets/aistudio/`):** **6.9 MB** across 31 files (not referenced at runtime by `src/`).
