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
| Map tiles | `https://tile.openstreetmap.org/{z}/{x}/{y}.png` | OSM raster tiles with visible attribution and application User-Agent | Best-effort service; no SLA; tile cache honours HTTP headers |
| Offline maps | No approved offline tile provider or self-hosted tile stack | Only normal viewport tile caching and local route cache | Offline map download/prefetch is blocked; standard OSM raster tiles must not be bulk-downloaded |

## Public service policies

### OSRM demo server

The Render configuration currently uses `router.project-osrm.org`. Project OSRM documents its hosted demo server as reasonable, non-commercial use, with a maximum of one request per second and no uptime, latency or data-update guarantees. The backend now identifies itself with a stable User-Agent and applies a one-request-per-second process-level throttle for the known public demo hosts. This throttle is not a distributed/global limiter across multiple backend instances.

**Release limitation:** This is suitable only for low-volume academic demonstration/testing. Do not promise production availability or use it for frequent navigation recalculation. A self-hosted OSRM/Valhalla deployment or an explicitly approved hosted provider is required for a dependable production service.

### Nominatim

The backend uses the public Nominatim endpoint only through a proxy, with a stable application User-Agent, response caching (including empty search results), and a one-request-per-second process-level throttle. The Android search UI now performs local suggestions while typing and calls online geocoding only after an explicit Search action. The `/geocoding/suggestions` endpoint is cache-only and never initiates a new Nominatim request.

**Release limitation:** Nominatim's public service is intended for moderate, end-user-triggered use; its one-request-per-second limit applies to the application-wide sum of requests, not each device. A process-level throttle is not a global multi-instance limiter. If deployment scales beyond one instance or usage grows, use a controlled geocoding provider or self-host Nominatim.

### OpenStreetMap raster tiles

The app uses the standard HTTPS OSM raster tile URL, displays map attribution, identifies its HTTP User-Agent, and uses an OkHttp cache for tiles requested during active map viewing.

The OSM tile policy requires visible attribution, an identifiable application User-Agent and cache compliance. It prohibits bulk tile downloads and offline-area prefetching; the public tile service has no SLA.

**Release limitation:** Do not add “download area for offline use” or background tile prefetch while using `tile.openstreetmap.org`. The current offline experience is limited to previously cached route data and whatever viewport tiles remain available in the normal HTTP cache. True offline maps require a provider whose terms allow offline use or a self-hosted tile stack, which requires infrastructure approval.

### Optional Valhalla provider

The Android Valhalla adapter is now opt-in and returns an explicit unavailable state unless a Valhalla endpoint is supplied through `valhallaUrlOverride`. It no longer reuses the ContextRoute backend URL. When configured, it selects provider costing profiles (auto, taxi, bus, truck, motor-scooter, pedestrian), sends highway/toll preferences where supported, and reports their best-effort nature. It no longer sends the car-only surface-quality heuristic or claims verified pavement quality.

The public FOSSGIS Valhalla demo follows fair-use rules and requests client identification/maintainer contact. It is not configured as the active provider and must not be enabled for release without reviewing its current usage terms and obtaining the required approval.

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
