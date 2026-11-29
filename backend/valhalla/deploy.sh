#!/usr/bin/env bash
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
ENV_FILE="${ROOT}/.env"
COMPOSE_FILE="${ROOT}/docker-compose.yml"
METADATA_FILE="${ROOT}/deployment-metadata.json"

if [[ ! -f "${ENV_FILE}" ]]; then
  echo "Missing ${ENV_FILE}. Copy .env.example to .env and set a pinned regional PBF." >&2
  exit 2
fi
set -a
# shellcheck disable=SC1090
source "${ENV_FILE}"
set +a

: "${VALHALLA_OSM_PBF_URL:?Set a regional HTTPS .osm.pbf URL}"
: "${VALHALLA_REGION:?Set VALHALLA_REGION}"
: "${VALHALLA_SOURCE_PBF_VERSION:?Set the dated source PBF version}"
: "${VALHALLA_GRAPH_VERSION:?Set a unique graph version}"
: "${VALHALLA_COVERAGE_DESCRIPTION:?Describe the graph coverage}"
: "${VALHALLA_API_TOKEN:?Set a backend/proxy shared token}"
if [[ "${VALHALLA_OSM_PBF_URL}" != https://*.osm.pbf ]]; then
  echo "VALHALLA_OSM_PBF_URL must be an HTTPS URL ending in .osm.pbf" >&2
  exit 2
fi
if [[ "${VALHALLA_API_TOKEN}" == "replace-with-random-32-plus-character-secret" ]]; then
  echo "Replace the example VALHALLA_API_TOKEN before deployment." >&2
  exit 2
fi
if (( ${#VALHALLA_API_TOKEN} < 32 )); then
  echo "VALHALLA_API_TOKEN must be at least 32 characters." >&2
  exit 2
fi
command -v docker >/dev/null || { echo "Docker is required." >&2; exit 2; }
command -v python3 >/dev/null || { echo "Python 3 is required." >&2; exit 2; }
docker compose version >/dev/null

PROXY_URL="http://127.0.0.1:8080"
BUILD_STARTED_AT="$(date -u +%Y-%m-%dT%H:%M:%SZ)"
echo "Starting Valhalla. First boot downloads the pinned regional PBF and builds graph tiles."
docker compose --env-file "${ENV_FILE}" -f "${COMPOSE_FILE}" up -d

python3 "${ROOT}/smoke_test.py" \
  --base-url "${PROXY_URL}" \
  --startup-timeout-seconds "${VALHALLA_STARTUP_TIMEOUT_SECONDS:-1800}"

# Persist build provenance beside the deployment files after the real route smoke tests pass.
PROXY_URL="${PROXY_URL}" BUILD_STARTED_AT="${BUILD_STARTED_AT}" python3 - "${METADATA_FILE}" <<'PY'
import json
import os
import sys
import urllib.request
from datetime import datetime, timezone
from pathlib import Path

status_url = f"{os.environ['PROXY_URL'].rstrip('/')}/status"
status_request = urllib.request.Request(
    status_url,
    headers={"Authorization": f"Bearer {os.environ['VALHALLA_API_TOKEN']}"},
)
with urllib.request.urlopen(status_request, timeout=10) as response:
    status = json.load(response)
metadata = {
    "region": os.environ["VALHALLA_REGION"],
    "coverage_description": os.environ["VALHALLA_COVERAGE_DESCRIPTION"],
    "source_pbf_url": os.environ["VALHALLA_OSM_PBF_URL"],
    "source_pbf_version": os.environ["VALHALLA_SOURCE_PBF_VERSION"],
    "source_pbf_checksum": os.getenv("VALHALLA_SOURCE_PBF_CHECKSUM") or None,
    "graph_version": os.environ["VALHALLA_GRAPH_VERSION"],
    "valhalla_image": os.getenv("VALHALLA_IMAGE", "unreported"),
    "valhalla_version": status.get("version"),
    "tileset_last_modified": status.get("tileset_last_modified"),
    "graph_build_started_at": os.environ["BUILD_STARTED_AT"],
    "graph_build_completed_at": datetime.now(timezone.utc).isoformat(),
    "smoke_test": "passed",
}
Path(sys.argv[1]).write_text(json.dumps(metadata, indent=2) + "\n", encoding="utf-8")
print(f"Graph provenance recorded at {sys.argv[1]}")
PY
