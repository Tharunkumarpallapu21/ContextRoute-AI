#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ROOT}/.env"
COMPOSE_FILE="${ROOT}/docker-compose.yml"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Copy .env.example to .env and set VALHALLA_OSM_PBF_URL." >&2
  exit 2
fi
set -a
# shellcheck disable=SC1090
source "${ENV_FILE}"
set +a

: "${VALHALLA_OSM_PBF_URL:?Set a regional HTTPS .osm.pbf URL in backend/valhalla/.env}"
if [[ "${VALHALLA_OSM_PBF_URL}" != https://*.osm.pbf ]]; then
  echo "VALHALLA_OSM_PBF_URL must be an HTTPS URL ending in .osm.pbf" >&2
  exit 2
fi
command -v docker >/dev/null || { echo "Docker is required." >&2; exit 2; }
docker compose version >/dev/null

echo "Starting Valhalla. First boot downloads the OSM extract and builds graph tiles; it can take a long time."
docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" up -d

PORT="${VALHALLA_PORT:-8002}"
python3 - "${PORT}" <<'PY'
import json
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

port = int(sys.argv[1])
base = f"http://127.0.0.1:{port}"
status_url = f"{base}/status"
deadline = time.monotonic() + 1800
last_error = "not started"
status_body = None

while time.monotonic() < deadline:
    try:
        with urllib.request.urlopen(status_url, timeout=5) as response:
            status_body = json.loads(response.read().decode("utf-8"))
        if status_body.get("has_tiles") is False:
            raise RuntimeError("Valhalla responds but reports has_tiles=false; graph build is incomplete")
        break
    except (OSError, ValueError, RuntimeError, urllib.error.URLError) as exc:
        last_error = str(exc)
        time.sleep(5)
else:
    print(f"Valhalla did not become ready within 30 minutes: {last_error}", file=sys.stderr)
    raise SystemExit(1)

print("Valhalla /status is reachable:")
print(json.dumps(status_body, indent=2))

# All smoke-test endpoints are within the Geofabrik Southern Zone pilot area.
# These are live requests against the just-started graph, not canned responses.
routes = [
    ("Bengaluru-Chennai", (12.9716, 77.5946), (13.0827, 80.2707)),
    ("Hyderabad-Bengaluru", (17.3850, 78.4867), (12.9716, 77.5946)),
    ("Kochi-Chennai", (9.9312, 76.2673), (13.0827, 80.2707)),
]

for name, origin, destination in routes:
    payload = {
        "locations": [
            {"lat": origin[0], "lon": origin[1], "type": "break"},
            {"lat": destination[0], "lon": destination[1], "type": "break"},
        ],
        "costing": "auto",
        "directions_type": "instructions",
        "units": "kilometers",
        "alternates": 2,
    }
    url = f"{base}/route?" + urllib.parse.urlencode(
        {"json": json.dumps(payload, separators=(",", ":"))}
    )
    with urllib.request.urlopen(url, timeout=90) as response:
        route_body = json.loads(response.read().decode("utf-8"))

    trip = route_body.get("trip")
    summary = trip.get("summary") if isinstance(trip, dict) else None
    legs = trip.get("legs") if isinstance(trip, dict) else None
    if not isinstance(summary, dict) or not isinstance(legs, list) or not legs:
        detail = route_body.get("status_message") or route_body.get("error") or "missing trip summary/legs"
        raise RuntimeError(f"{name} smoke test failed: {detail}")
    if not any(isinstance(leg, dict) and isinstance(leg.get("shape"), str) and leg["shape"] for leg in legs):
        raise RuntimeError(f"{name} smoke test failed: route geometry is missing")
    distance_km = float(summary.get("length", 0))
    duration_seconds = float(summary.get("time", 0))
    if distance_km <= 0 or duration_seconds <= 0:
        raise RuntimeError(f"{name} smoke test failed: invalid distance or duration")
    alternate_count = sum(
        1 for item in route_body.get("alternates") or []
        if isinstance(item, dict) and isinstance(item.get("trip"), dict)
    )
    print(
        f"PASS {name}: {distance_km:.1f} km, {duration_seconds / 60:.1f} min, "
        f"{alternate_count} provider-returned alternative(s)"
    )

print("All three live Valhalla route smoke tests passed.")
PY
