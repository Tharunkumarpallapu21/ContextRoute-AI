# ContextRoute AI — Current system architecture

```text
Native Android (Kotlin / Compose / MapLibre)
       | HTTPS; no provider secret in APK
       v
Render FastAPI backend
       |---------------- Supabase PostgreSQL + PostGIS
       |                  guest data, preferences, saved places,
       |                  hazards, spatial evidence, route cache
       |
       | HTTPS + backend-only bearer token
       v
Caddy TLS/auth reverse proxy
       | private/loopback only
       v
Valhalla + pinned regional OSM graph tiles
```

## Layers

1. **Android UI:** Jetpack Compose + Material 3; Home / Explore / Report; MapLibre; local DataStore/Room persistence.
2. **Android route adapter:** `BackendRoutingProvider` calls only `POST /api/v1/routing/routes`; it maps actual returned geometry, distance, duration and maneuvers. `CachedRouteRepository` propagates force refresh.
3. **Backend API:** Pydantic validation, bounded request parameters, structured errors and provider-health endpoint.
4. **Valhalla provider service:** `app/services/valhalla.py` constructs costing requests, calls the protected endpoint, parses actual routes/alternatives and applies graph-versioned persistent caching.
5. **Recommendation layer:** Android `RouteRankingEngine` ranks only provider-returned candidates using supported context. Candidate generation and ranking are separate responsibilities.
6. **Persistence:** SQLAlchemy/PostGIS repositories store guest data, saved places, hazard reports, spatial evidence and provider cache.
7. **Provenance:** provider estimates, local/demo catalogue data and community reports remain separately labelled.

## Operational boundaries

- Valhalla is the only route provider; outage returns 503 and never switches providers.
- Current graph coverage is unprovisioned. Planned first graph is Southern Zone only.
- ETA is road-network-based and not traffic-adjusted.
- Toll/highway preferences are soft controls, not hard guarantees.
- Accessibility/road-quality tags are not verified accessibility or pavement audits.
- Render Free hosts only the API; Valhalla requires a separate persistent Linux host.
