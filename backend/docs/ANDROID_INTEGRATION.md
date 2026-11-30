# ContextRoute AI — Android integration

**Current routing contract:** the native Android app calls only the ContextRoute FastAPI backend at `POST /api/v1/routing/routes`. It must not contain a Valhalla URL, bearer token, database URL or Supabase service-role key. Valhalla is the exclusive backend provider; there is no OSRM fallback.

The active Android route adapter is `BackendRoutingProvider`. It sends origin/destination and travel context to the backend, receives provider-returned alternatives, maps geometry/maneuvers and passes explicit force-refresh requests through the API. `CachedRouteRepository` retains local route-cache behavior.

## Error handling

- HTTP 503 / timeout / offline: show a recoverable route-unavailable state and retry action; do not switch provider or fabricate a route.
- HTTP 400: display the no-route result.
- HTTP 422: surface request validation.
- No live traffic status or traffic-adjusted ETA is displayed.
- A cached route is labelled cached and keyed by route-affecting inputs; graph version is enforced by backend cache identity.

## Local configuration

Use `CONTEXTROUTE_BACKEND_BASE_URL=http://10.0.2.2:8000` for the Android emulator and an HTTPS backend URL for release. Release builds enforce HTTPS. Never configure a direct Valhalla endpoint in Gradle or BuildConfig.

## Guest-first and offline behavior

Local preferences, saved destinations and reports remain available without compulsory login. Offline route calculation is not fabricated: without a valid matching cached route or reachable backend, the app shows a clear unavailable state. Explore/report local persistence remains separate from routing availability.
