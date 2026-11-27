# ContextRoute AI — Provider Capability and Operating Limits

**Reviewed:** 2026-11-27  
**Purpose:** Prevent the application from presenting public OSM-based services as guaranteed production infrastructure.

## Current provider matrix

| Capability | Current provider / implementation | Evidence available | Current status / limitation |
|---|---|---|---|
| Road network routing | Valhalla through the authenticated backend-to-engine endpoint | Actual provider-returned route geometry, distance, duration and maneuvers | Exclusive provider; not operational until a real endpoint and graph tiles are provisioned |
| Alternative routes | Valhalla requests up to two alternatives in addition to the primary route | Only valid provider-returned trips are kept; duplicate geometry is removed | Implemented in the adapter; actual count depends on the deployed graph and request |
| Live traffic | None | Backend response sets `traffic_aware=false` | Blocked |
| Toll preference | Backend Valhalla costing sends `use_tolls=0` for auto, bus, truck and motor-scooter profiles; taxi and pedestrian profiles do not receive this option | Valhalla maneuver toll flags plus OSM toll tags | Soft preference only; not a hard toll exclusion; tags may be incomplete |
| Highway preference | Backend Valhalla costing sends `use_highways=0` for auto, bus, truck and motor-scooter profiles; taxi and pedestrian profiles do not receive this option | Valhalla route costing plus maneuver highway flags | Soft preference only; not a hard exclusion |
| Night walking context | Valhalla pedestrian costing sends `use_lit=1` when journey purpose is night travel | OSM lighting tags on route graph | Soft preference only; does not guarantee lighting or personal safety |
| Senior/pregnancy/mobility walking context | Valhalla pedestrian costing sends `use_hills=0` and a mapped-step penalty; wheelchair option changes pedestrian defaults | OSM elevation and step tags | Soft preference only; incomplete tags and no gradient/accessibility guarantee |
| Road surface quality | Valhalla can return per-maneuver `rough` flags; Android surfaces these as OSM graph evidence | OSM rough/unpaved tags; no verified surface-quality dataset | Annotation only; not a verified pavement-quality rating or safety score |
| Lighting / night safety | Valhalla pedestrian `use_lit` costing is used for night-walking purpose | OSM lighting tags; maneuver data does not prove a road is lit | Partially supported as a soft pedestrian preference; no safety guarantee |
| Ghat gradients / steepness | No verified route-grade dataset in active provider | No validated gradient evidence | Blocked |
| Vehicle restrictions | Active Valhalla maps car/SUV to auto, auto-rickshaw to generic auto, taxi to taxi, bus to bus, heavy vehicle to truck, two-wheeler to motor_scooter and walking to pedestrian | Valhalla costing profiles and OSM access tags; truck dimensions use server defaults because app collects no actual dimensions | Partially supported; not a legal access guarantee for every vehicle |
| Geocoding | Backend Nominatim proxy with cache and 1 request/second process-level throttle | Nominatim search/reverse response | Implemented for explicit user searches; autocomplete disabled |
| Place discovery | Existing provider/local repositories | Provider metadata or local-demo provenance | Partially implemented; do not label local/demo entries as live verified businesses |
| Map tiles | MapLibre Native + OpenFreeMap vector style `https://tiles.openfreemap.org/styles/positron` | Vector style is used by Home, Route Alternatives, Route Preview and Active Navigation; MapLibre attribution control is enabled and HTTP cache is configured | Public OpenFreeMap service is provided as-is without an SLA. Re-check its terms and attribution requirements before release. |
| Offline maps | No approved offline tile provider or self-hosted tile stack | Only normal viewport tile caching and local route cache | Offline map download/prefetch is blocked; standard OSM raster tiles must not be bulk-downloaded |

## Public service policies

### OSRM status

OSRM is not registered, selected, or used as a fallback by the current routing API. The legacy OSRM module/tests may remain in the repository for historical compatibility, but no OSRM endpoint or public demo server is configured or called by ContextRoute route planning.

### Nominatim

The backend uses the public Nominatim endpoint only through a proxy, with a stable application User-Agent, response caching (including empty search results), and a one-request-per-second process-level throttle. The Android search UI now performs local suggestions while typing and calls online geocoding only after an explicit Search action. The `/geocoding/suggestions` endpoint is cache-only and never initiates a new Nominatim request.

**Release limitation:** Nominatim's public service is intended for moderate, end-user-triggered use; its one-request-per-second limit applies to the application-wide sum of requests, not each device. A process-level throttle is not a global multi-instance limiter. If deployment scales beyond one instance or usage grows, use a controlled geocoding provider or self-host Nominatim.

### OpenStreetMap raster tiles

The primary Home, Route Alternatives, Route Preview and Active Navigation maps use MapLibre Native with the public OpenFreeMap Positron vector style. The app configures an identifying User-Agent for OpenFreeMap requests, a bounded HTTP cache, and MapLibre attribution controls. The legacy `InteractiveVectorMap` canvas still contains standard OSM raster-tile loading, but it is no longer used by the primary route-selection/preview/active-navigation flow.

OpenFreeMap provides public vector tiles without an API key, but its public service is provided as-is and has no SLA. Its terms include attribution and limits on offline tile downloads; review the current terms before shipping. The separate OSM standard raster tile policy still applies to any legacy raster requests.

**Release limitation:** Do not add unrestricted “download area for offline use” or background tile prefetch. The current offline experience is limited to previously cached route data and whatever vector tiles remain in the normal HTTP cache; this is not a guaranteed offline map package. True offline maps require a provider whose terms explicitly allow the intended download model or a self-hosted tile stack, which requires infrastructure approval.

### Valhalla-only routing

The active Android route request sends validated travel preferences to the ContextRoute backend. Valhalla is the only registered routing provider. The backend requires a reachable authenticated `CONTEXTROUTE_VALHALLA_BASE_URL`; if it is absent or unavailable, route requests return a recoverable 503. No OSRM or public-demo fallback is attempted.

Valhalla uses provider costing profiles (auto, taxi, bus, truck, motor-scooter, pedestrian), sends soft highway/toll settings only for profiles supported by the adapter, and preserves provider-returned alternative order. For pedestrian routes it can use wheelchair costing, hill/step preferences for senior/mobility/pregnancy context, and lighting preference for night travel. Valhalla route maneuvers also expose toll/highway/rough OSM flags, which are passed through and shown as unverified OSM graph evidence. The adapter explicitly reports unsupported purpose/traveler preferences and unknown graph-data freshness. It does not use experimental hard exclusions because those require server configuration and are not enabled by default.

The public FOSSGIS Valhalla demo is not configured or used. A self-hosted endpoint needs regional OSM graph/tile data, an authenticated TLS reverse proxy and sufficient always-on compute; this repository contains reproducible deployment assets but does not provision a host or graph.

## Explore and emergency catalogue status\n\nThe bundled Explore catalogue contains a small number of known Indian destinations and is visibly marked as local demo content (`isDemoData=true`). It is not a live nearby-business feed. Nearby businesses and emergency facilities are currently returned as empty/unavailable on Android until a real provider-backed catalogue is populated and connected.\n\n## Community hazard coverage limitation

The Android route planner currently requests community hazards around the origin and destination (10 km around each endpoint). Intermediate route segments are not exhaustively queried. Fresh platform-verified physical obstruction reports are therefore displayed as route annotations only; they do not change route ordering. Stale or freshness-unknown reports remain visible with explicit caveats and are not treated as current route evidence. A route-wide spatial query is required before verified obstruction data can be used for candidate ranking.

## Attribution and evidence rules

- Display `© OpenStreetMap contributors` visibly on the map.
- Keep OSRM/Nominatim/Valhalla source names in route/place provenance.
- Distinguish provider estimates, community reports, local-demo data and unavailable data.
- Do not infer safety from route rank, missing hazard reports, empty OSM tags or a lack of road references.
- Do not expose API keys or service credentials in Android source or public repository files.

## References

- OpenStreetMap Tile Usage Policy: https://operations.osmfoundation.org/policies/tiles/
- Nominatim Usage Policy: https://operations.osmfoundation.org/policies/nominatim/
- OSRM Demo Server policy and limits: https://github.com/Project-OSRM/osrm-backend/wiki/Demo-server
- OpenStreetMap Vector Tile Usage Policy: https://operations.osmfoundation.org/policies/vector/
