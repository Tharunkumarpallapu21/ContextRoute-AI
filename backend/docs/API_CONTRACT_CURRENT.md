# ContextRoute API Contract — Current Routing Endpoint

**Status:** Current route-generation contract as implemented in the backend source. This document supersedes the legacy route-calculate section in `ANDROID_API_CONTRACT.md`.

## Endpoint

`POST /api/v1/routing/routes`

Implemented by:
- `backend/app/api/v1/endpoints/routing.py`
- `backend/app/schemas/routing.py`
- `backend/app/services/osrm.py`

The API is mounted under the `/api/v1` router. Route requests are currently public/guest-accessible and do not require a guest token header.

## Request

```json
{
  "origin": {
    "latitude": 13.0827,
    "longitude": 80.2707
  },
  "destination": {
    "latitude": 13.6288,
    "longitude": 79.4192
  },
  "alternatives": true,
  "max_alternatives": 2
}
```

Contract rules:
- `origin` and `destination` are required coordinate objects.
- Coordinates must be finite and within latitude/longitude bounds.
- `alternatives` defaults to `true`.
- `max_alternatives` defaults to 2 and is constrained to 0–2 (up to three total routes including the primary route).
- Extra request fields are forbidden by the Pydantic schema.
- The backend does not accept travel-context or route-preference fields. Context-aware ordering is currently performed in Android after receiving provider candidates.

## Successful response

The response uses the shared `ApiResponse` envelope. The route payload is in `data`; source metadata is in `meta`.

```json
{
  "data": {
    "routes": [
      {
        "distance_meters": 12345.0,
        "duration_seconds": 900.0,
        "geometry": {
          "type": "LineString",
          "coordinates": [
            [80.2707, 13.0827],
            [80.3000, 13.1000]
          ]
        },
        "steps": [
          {
            "instruction": "Continue",
            "name": "Road name",
            "ref": "NH16",
            "distance_meters": 500.0,
            "duration_seconds": 60.0,
            "maneuver": {
              "type": "continue"
            }
          }
        ]
      }
    ],
    "provider": "OSRM",
    "estimate_type": "static_route_estimate",
    "traffic_aware": false
  },
  "meta": {
    "source": "OSRM",
    "freshness": "recently_refreshed",
    "is_cached": false,
    "attribution": "Route estimates are not traffic-aware."
  }
}
```

Geometry uses GeoJSON coordinate order: `[longitude, latitude]`. The backend returns only the routes supplied by OSRM; it does not fabricate alternatives. Each maneuver step may include an optional road `ref` from OSRM. Missing road references are unknown, not proof that a segment is not a highway.

## Errors

- `400`: no drivable route found or invalid route request.
- `422`: request validation failure.
- `503`: OSRM provider unavailable or route calculation failed.

Android must surface these as routing errors. A failed backend request must not be reported as a successful direct-provider fallback unless a genuinely independent provider is configured and its source is shown.

## Provider limitations

The current OSRM integration returns static route estimates:
- `traffic_aware` is `false`.
- It does not supply live traffic speed, verified toll costs, verified road-surface condition, lighting, accessibility audits, ghat gradients or vehicle-specific restriction evidence.
- The backend currently uses its configured OSRM driving endpoint; it does not expose a walking profile or vehicle profile selector.
- Route alternatives are limited by what OSRM actually returns.

These limitations must be preserved in Android route caveats. Do not claim traffic avoidance, toll-free routing, road-quality ranking, or safety certification based solely on this endpoint.

## Android implementation

The active Android route provider is `app/src/main/java/com/example/data/provider/RoutingProvider.kt` (`OsrmRoutingProvider`). It posts the current request shape, parses the `data.routes` envelope, preserves backend-provided instruction text, road references and maneuver locations, maps GeoJSON coordinates to `GeoPoint`, and applies the deterministic client-side `RouteRankingEngine`.

The older `ContextRouteApiService.calculateRoute` / `BackendRoutingProvider` request DTO is a legacy contract and is not the active route path. Do not wire it back without first aligning it with this document and the backend Pydantic schema.


## Geocoding endpoints

The geocoding router is registered under `/api/v1/geocoding`:

- `GET /search?query=...`: explicit user-submitted India location search. Calls backend Nominatim proxy when no cached response exists.
- `GET /reverse?lat=...&lon=...`: reverse geocoding through the backend proxy.
- `GET /suggestions?query=...`: cache-only suggestions. It must not issue a new Nominatim request and returns an empty list when there is no cached explicit-search result.

The Android search UI updates local directory results while the user types. It calls `/search` only when the user presses the Search icon/button or the keyboard Search action. The public Nominatim service does not permit client-side autocomplete.

The backend Nominatim client uses `CONTEXTROUTE_NOMINATIM_BASE_URL`, `CONTEXTROUTE_EXTERNAL_PROVIDER_TIMEOUT_SECONDS`, `CONTEXTROUTE_EXTERNAL_PROVIDER_USER_AGENT` and `CONTEXTROUTE_PROVIDER_CACHE_TTL_SECONDS`. Its one-request-per-second throttle is process-local; it is not a distributed limiter across multiple backend instances.
