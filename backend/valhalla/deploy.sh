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
python3 "${ROOT}/smoke_test.py" \
  --base-url "http://127.0.0.1:${PORT}" \
  --startup-timeout-seconds "${VALHALLA_STARTUP_TIMEOUT_SECONDS:-1800}"
