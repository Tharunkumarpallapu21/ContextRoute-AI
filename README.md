# ContextRoute AI

Context-aware intelligent route recommendation and India travel discovery application, rewritten as a responsive React + TypeScript + Vite web app.

## Features

- **Interactive Map (Home)**: Full-bleed OpenStreetMap map powered by Leaflet with zoom/recenter controls, GPS geolocation, transparent blue brand scrim, floating search bar, traffic legend, hazard markers, and quick Emergency access.
- **Route Planner & 5-Step Journey Wizard**: Real-time Photon OpenStreetMap autocomplete, Nominatim reverse-geocoding map picker, Overpass nearby POI quick filters, and a 5-step context-aware wizard (Locations, Context, Vehicle, Road Preferences, Route Priorities).
- **Routing & Live Navigation**: Live OSRM route calculation with alternative corridors, turn-by-turn steps, hazard proximity evaluation (2 km corridor), offline estimate fallback, route preview, and active navigation HUD with quick hazard reporting.
- **Explore India**: Featured destinations, 12 curated travel categories with 4:3 photography, region/family-friendly filtering, destination details with save/share/plan route, and Nearby Places with live Overpass lookup.
- **Road Hazard Reporting**: 13 layered isometric SVG hazard categories, optional photo attachment, location tagging, local persistence, and hazard history management.
- **Emergency Assistance**: Direct `112` national emergency dialing, personal emergency contact storage, and filterable India emergency facilities directory with one-tap routing.
- **Profile & Settings**: Editable display name, auto/male/female SVG avatar or custom photo, saved places, recent searches, travel preferences, Light/Dark/System theme toggle, OSM tile toggle, and offline storage management.

## Development

```bash
npm install
npm run dev
```

Build for production:

```bash
npm run build
```

Type-check:

```bash
npm run lint
```

Made by Team ATS.
