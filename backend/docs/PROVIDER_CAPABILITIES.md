# ContextRoute AI — Provider Capability and Operating Limits

**Reviewed:** 2026-11-27  
**Purpose:** Prevent the application from presenting public OSM-based services as guaranteed production infrastructure.

## Current provider matrix

| Capability | Current provider / implementation | Evidence available | Current status / limitation |
|---|---|---|---|
| Road network routing | OSRM through `CONTEXTROUTE_OSRM_BASE_URL`; Render currently points to `https://router.project-osrm.org` | Actual OSRM route geometry, distance, duration and steps | Implemented; public demo only, not production SLA |
| Alternative routes | OSRM `alternatives=true`, max two alternatives in addition to primary | Only returned routes are kept; duplicate geometry is removed | Implemented where provider returns distinct candidates; never synthesizes routes |
| Live traffic | None | Backend response sets `traffic_aware=false` | Blocked |
| Toll preference | Optional Valhalla costing can send `use_tolls=0`; current active OSRM endpoint has no toll contract | OSM toll tags can be incomplete; no toll cost returned | Partially supported only when optional Valhalla is explicitly configured; never guaranteed |
| Highway preference | OSRM client ranking uses identified road references; Valhalla can send `use_highways=0` | OSM road references and Valhalla costing preferences | Best-effort preference only; not a hard exclusion |
| Road surface quality | No verified source in active OSRM response | OSM surface tags may be incomplete; no validated road-quality pipeline | Blocked as a safety/ranking signal |
| Lighting / night safety | No provider | No verified lighting feed | Blocked |
| Ghat gradients / steepness | No verified route-grade dataset in active provider | No validated gradient evidence | Blocked |
| Vehicle restrictions | Active OSRM endpoint uses generic driving profile; optional Valhalla maps car/SUV, taxi, bus, truck, motor-scooter and pedestrian costing profiles | Provider costing profile only; truck dimensions are defaults | Partially supported only with explicit Valhalla configuration |
| Geocoding | Backend Nominatim proxy with cache and 1 request/second process-level throttle | Nominatim search/reverse response | Implemented for explicit user searches; autocomplete disabled |
| Place discovery | Existing provider/local repositories | Provider metadata or local-demo provenance | Partially implemented; do not label local/demo entries as live verified businesses |
| Map tiles | MapLibre Native + OpenFreeMap vector style `https://tiles.openfreemap.org/styles/positron` | Vector style is used by Home, Route Alternatives, Route Preview and Active Navigation; MapLibre attribution control is enabled and HTTP cache is configured | Public OpenFreeMap service is provided as-is without an SLA. Re-check its terms and attribution requirements before release. |
| Offline maps | No approved offline tile provider or self-hosted tile stack | Only normal viewport tile caching and local route cache | Offline map download/prefetch is blocked; standard OSM raster tiles must not be bulk-downloaded |

## Public service policies

### OSRM demo server

The Render configuration currently uses `router.project-osrm.org`. Project OSRM documents its hosted demo server as reasonable, non-commercial use, with a maximum of one request per second and no uptime, latency or data-update guarantees. The backend now identifies itself with a stable User-Agent and applies a one-request-per-second process-level throttle for the known public demo hosts. This throttle is not a distributed/global limiter across multiple backend instances.

**Release limitation:** This is suitable only for low-volume academic demonstration/testing. Do not promise production availability or use it for frequent navigation recalculation. A self-hosted OSRM/Valhalla deployment or an explicitly approved hosted provider is required for a dependable production service.

### Nominatim

The backend uses the public Nominatim endpoint only through a proxy, with a stable application User-Agent, response caching (including empty search results), and a one-request-per-second process-level throttle. The Android search UI now performs local suggestions while typing and calls online geocoding only after an explicit Search action. The `/geocoding/suggestions` endpoint is cache-only and never initiates a new Nominatim request.

**Release limitation:** Nominatim's public service is intended for moderate, end-user-triggered use; its one-request-per-second limit applies to the application-wide sum of requests, not each device. A process-level throttle is not a global multi-instance limiter. If deployment scales beyond one instance or usage grows, use a controlled geocoding provider or self-host Nominatim.

### OpenStreetMap raster tiles

The primary Home, Route Alternatives, Route Preview and Active Navigation maps use MapLibre Native with the public OpenFreeMap Positron vector style. The app configures an identifying User-Agent for OpenFreeMap requests, a bounded HTTP cache, and MapLibre attribution controls. The legacy `InteractiveVectorMap` canvas still contains standard OSM raster-tile loading, but it is no longer used by the primary route-selection/preview/active-navigation flow.

OpenFreeMap provides public vector tiles without an API key, but its public service is provided as-is and has no SLA. Its terms include attribution and limits on offline tile downloads; review the current terms before shipping. The separate OSM standard raster tile policy still applies to any legacy raster requests.

**Release limitation:** Do not add unrestricted “download area for offline use” or background tile prefetch. The current offline experience is limited to previously cached route data and whatever vector tiles remain in the normal HTTP cache; this is not a guaranteed offline map package. True offline maps require a provider whose terms explicitly allow the intended download model or a self-hosted tile stack, which requires infrastructure approval.

### Optional Valhalla provider

The Android Valhalla adapter is now opt-in and returns an explicit unavailable state unless a Valhalla endpoint is supplied through `valhallaUrlOverride`. It no longer reuses the ContextRoute backend URL. When configured, it selects provider costing profiles (auto, taxi, bus, truck, motor-scooter, pedestrian), sends highway/toll preferences where supported, and reports their best-effort nature. It no longer sends the car-only surface-quality heuristic or claims verified pavement quality.

The public FOSSGIS Valhalla demo follows fair-use rules and requests client identification/maintainer contact. It is not configured as the active provider and must not be enabled for release without reviewing its current usage terms and obtaining the required approval.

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
