# ContextRoute API contract — Valhalla-only route endpoint

**Status:** Current contract as implemented in source.

## Endpoint

`POST /api/v1/routing/routes`

Implementation:
- `app/api/v1/endpoints/routing.py`
- `app/schemas/routing.py`
- `app/services/valhalla.py`

The route endpoint is guest-accessible. Android calls this API only; the Valhalla endpoint and bearer token are server-side secrets.

## Request

```json
{
  "origin": {"latitude": 13.0827, "longitude": 80.2707},
  "destination": {"latitude": 13.6288, "longitude": 79.4192},
  "alternatives": true,
  "max_alternatives": 2,
  "force_refresh": false,
  "preferences": {
    "selected_vehicle": "car",
    "selected_purpose": "family_trip",
    "route_preferences": ["avoid_tolls", "avoid_highways"],
    "travelling_with": ["family"],
    "assistance_requirements": []
  }
}
```

Coordinates must be finite and within WGS84 bounds. `max_alternatives` is 0–2; total route count is at most three. Extra fields are rejected. `force_refresh=true` bypasses persistent and in-process route caches.

## Response

Shared `ApiResponse` envelope: `data` contains `routes`, `provider=Valhalla`, `profile_used`, applied preferences, provider notes, cache metadata, `estimate_type=static_route_estimate`, and `traffic_aware=false`. Each route contains actual distance meters, duration seconds, GeoJSON LineString coordinates in [longitude, latitude] order, and provider maneuver steps.

Only valid routes actually returned by Valhalla are included. A request for two alternatives may yield zero, one, two or three total routes. No route is fabricated.

## Errors and health

- `400`: Valhalla completed a valid request but found no route.
- `422`: input validation failure.
- `503`: Valhalla unconfigured, unreachable, timed out or returned an unusable response. No fallback is attempted.
- `GET /api/v1/routing/provider-health`: reports configured state, Valhalla health, engine version and configured graph version.

## Traffic and contextual caveats

ETA is a road-network estimate without live traffic adjustment. No traffic status or congestion multiplier is generated. Toll/highway options are soft costing preferences. Traveler/purpose/accessibility factors are only applied where Valhalla exposes a supported costing input; otherwise the response explains the limitation. No numerical safety score is emitted.

Community reports are annotations with status/freshness/provenance; they are not official closures or proof that roads are clear.
