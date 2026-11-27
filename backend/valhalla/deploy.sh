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
import urllib.request

port = int(sys.argv[1])
url = f"http://127.0.0.1:{port}/status"
deadline = time.monotonic() + 1800
last_error = "not started"
while time.monotonic() < deadline:
    try:
        with urllib.request.urlopen(url, timeout=5) as response:
            body = json.loads(response.read().decode("utf-8"))
        if body.get("has_tiles") is False:
            last_error = "Valhalla responds but reports has_tiles=false; graph build is incomplete"
        else:
            print(json.dumps(body, indent=2))
            print("Valhalla HTTP status endpoint is reachable.")
            raise SystemExit(0)
    except (OSError, ValueError, urllib.error.URLError) as exc:
        last_error = str(exc)
    time.sleep(5)
print(f"Valhalla did not become ready within 30 minutes: {last_error}", file=sys.stderr)
raise SystemExit(1)
PY
