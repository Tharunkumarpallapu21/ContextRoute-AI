# ContextRoute AI

Context-aware intelligent route recommendation and India travel discovery web application built with **React**, **TypeScript**, **Vite**, **Tailwind CSS v4**, and **Leaflet**.

Rewritten from the original Android/Kotlin/Jetpack Compose `Tharunkumarpallapu21/ContextRoute-AI` repository while preserving its branding, visual design tokens, India-first travel datasets, and core workflows.

## Features

- **Home Map & Quick Planning**: Interactive OpenStreetMap view via Leaflet with light/dark mode tile adaptation, zoom/recenter controls, GPS location, traffic legend, quick destination search, and direct links to Emergency and Profile.
- **5-Step Route Planner Wizard**: Origin and destination selection (Photon geocoding with local fallback, Nominatim reverse geocoding, interactive map crosshair picker, Overpass nearby POI search, manual city picker, and recent searches), travel context, vehicle preferences, and route optimization.
- **Route Alternatives, Details & Preview**: Public OSRM routing with graceful geodesic corridor fallback, suitability reasons and caveats, stop/segment breakdowns, and interactive polyline selection.
- **Live Navigation Simulation**: Step-by-step turn guidance with Web Speech API voice prompts (TTS toggle), progress tracking, and quick in-navigation hazard reporting.
- **Explore India Discovery**: 12 curated travel categories and 27 destinations using the original bundled imagery, category filtering, destination details, nearby places discovery, and save/bookmark support.
- **Community Hazard Reporting**: Submit hazard reports with category badges, GPS or map-pinned coordinates, optional photo attachment (stored as Data URL), and edit/delete report history.
- **Emergency Assistance**: India emergency contacts (`112`, `100`, `108`, `101`, etc.) and nearby emergency facilities directory.
- **Profile, Saved Places, Preferences & Settings**: Persistent local profile with name-based/selectable gender avatar, saved destinations, recent searches, travel/vehicle preferences, offline data cache summary, dark mode, and help/about screens.

## Scripts

- `npm run dev` — Start Vite dev server on `0.0.0.0:3000`
- `npm run build` — Build production bundle to `dist/`
- `npm run lint` — Run TypeScript type check (`tsc --noEmit`)

## Architecture & Persistence Notes

- **Map & Tiles**: Leaflet + OpenStreetMap (no API key required).
- **Search & Routing**: Uses public Photon geocoding, Nominatim reverse geocoding, Overpass API, and OSRM (`router.project-osrm.org`), each with automatic local/offline fallback so the app remains usable without network access.
- **Local Persistence**: Android Room/DataStore storage is replaced with browser `localStorage` for user profile, settings, saved destinations, recent searches, travel preferences, and submitted hazard reports.
- **Static Assets**: Original destination/category photographs, app logo, and `Plus Jakarta Sans` / `Inter` fonts are served from `public/assets/`.

*Made by Team ATS*
