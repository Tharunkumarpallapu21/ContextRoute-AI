# ContextRoute AI — Provider capability and operating limits

**Reviewed:** 2026-11-28

| Capability | Current behavior | Limitation |
|---|---|---|
| Route calculation | Valhalla only, called by backend | No live Valhalla host/graph is configured; API returns recoverable 503 until provisioned |
| Alternatives | Primary plus up to two alternatives requested | Valhalla may return fewer; no synthetic alternatives |
| Geometry / maneuvers | Actual Valhalla polyline6 and instructions | No fabricated geometry or instructions |
| ETA | Static road-network estimate | No live traffic, simulated congestion or traffic multipliers |
| Toll / highway | Valhalla costing options where supported | Soft preferences, not hard exclusions; OSM tags may be incomplete |
| Vehicle profiles | auto, taxi, bus, truck, motor_scooter, pedestrian mappings | Generic mappings and default dimensions; not a legal access guarantee |
| Senior / mobility / pregnancy | Pedestrian hill/step preferences; wheelchair costing option | Not medical advice or verified step-free/curb-ramp/facility audit |
| Night walking | Pedestrian `use_lit` preference | Depends on OSM lighting tags; no personal-safety guarantee |
| Road quality / clearance | No verified quality or clearance dataset | Preferences disclosed as unsupported; no safety score |
| Community hazards | Geometry-linked annotations where spatial data is available | Community reports are not official verification or road closures |
| Route cache | Persistent provider cache + bounded in-process cache | Identity includes request/context, endpoint, engine and graph version; TTL/force-refresh apply |

## Provider and deployment security

- Only Valhalla is allowed as a route calculation provider.
- OSRM implementation/default/fallback has been removed from the active backend and Android route path.
- Android calls only the ContextRoute API; provider endpoint and bearer token remain server-side.
- Valhalla binds to loopback behind an authenticated TLS reverse proxy.
- Planned first coverage is Southern Zone; no graph is deployed.
- See [Valhalla deployment and capacity](VALHALLA_DEPLOYMENT_AND_CAPACITY.md).

Geocoding remains a separate Nominatim adapter subject to its usage policy. MapLibre vector tile providers and OSM attribution are independent of route calculation.
