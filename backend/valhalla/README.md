# Self-hosted Valhalla for ContextRoute AI

Valhalla is the **exclusive route-generation provider**. This repository includes a reproducible regional deployment path; it does not contain a live hosted endpoint or graph tiles. Until the backend points to a healthy authenticated Valhalla deployment, route requests return HTTP 503. There is no OSRM or public-demo fallback.

## Prerequisites

- Dedicated Linux host/VM with Docker Engine and Docker Compose v2.
- Persistent disk for the source PBF, generated tiles and tile archive.
- A pinned regional Geofabrik PBF; Southern Zone is the first pilot strategy.
- 4 vCPU / 12 GiB RAM is only an initial regional build allocation, not a measured guarantee. Full-India requirements are not measured.
- HTTPS reverse proxy (Caddy example in `Caddyfile`) with a random 32+ character bearer token.
- Do not build graph tiles on the user's Windows laptop or Render Free.

Geofabrik's current source sizes are approximately 535 MB compressed for Southern Zone and 1.6 GB for India. These are PBF download sizes, not generated graph sizes. Verify the extract polygon against every launch route corridor. Sources: [Southern Zone](https://download.geofabrik.de/asia/india/southern-zone/) and [India](https://download.geofabrik.de/asia/india/).

## Build and deploy

1. Copy `.env.example` to `.env`.
2. Keep the dated source PBF URL and `VALHALLA_SOURCE_PBF_VERSION` pinned. Change `VALHALLA_GRAPH_VERSION` whenever the PBF or graph build changes.
3. Set `VALHALLA_API_TOKEN` to a random 32+ character secret. Set the same value in Caddy's environment and as `CONTEXTROUTE_VALHALLA_API_TOKEN` in the backend secret manager. Never commit the real value.
4. Set region and coverage description accurately. The sample is Southern Zone only, not full India.
5. Run `bash deploy.sh`. First boot downloads the extract, builds tiles into the persistent `valhalla_tiles` volume, waits for status, and executes real route smoke tests (Bengaluru–Chennai, Hyderabad–Bengaluru, Kochi–Chennai).
6. After the smoke tests pass, the script writes `deployment-metadata.json` beside the deployment files with PBF URL/version/checksum field, region/coverage, graph version, image, Valhalla version, tile timestamp and build timestamps. The checksum is recorded only if supplied in the env file; it is not independently verified by this script.
7. Put Caddy in front of the loopback listener and expose only its HTTPS hostname.
8. Set `CONTEXTROUTE_VALHALLA_BASE_URL`, `CONTEXTROUTE_VALHALLA_API_TOKEN`, `CONTEXTROUTE_VALHALLA_GRAPH_VERSION`, and `CONTEXTROUTE_VALHALLA_ENGINE_VERSION` on the backend.

The Android app calls the ContextRoute backend only. Never embed the Valhalla host or token in the APK. Render Free is API-only and cannot host the graph: 512 MB RAM and no persistent disk. A paid Render compute/disk plan is not activated.

## Updates and operations

Build graph updates in a new volume/release, validate the coverage polygon and real route smoke tests, then switch the proxy. Do not overwrite the only working graph while building. Monitor status, request latency, errors, CPU, memory, disk, restarts and graph freshness. A healthy status endpoint does not prove all roads or profiles are covered.

Valhalla highway/toll preferences are soft controls. Pedestrian wheelchair/hill/step/lighting options are based on mapped attributes and are not verified accessibility or safety guarantees. No live traffic is provided.

See [full capacity and coverage decision](../docs/VALHALLA_DEPLOYMENT_AND_CAPACITY.md).
