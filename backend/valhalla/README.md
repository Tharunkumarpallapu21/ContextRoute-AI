# Self-hosted Valhalla for ContextRoute AI

Valhalla is the **exclusive route-generation provider** for ContextRoute AI. This repository supplies a regional pilot deployment path, not a hosted endpoint. The Valhalla listener stays bound to loopback; put an authenticated HTTPS reverse proxy in front of it and configure the backend with that externally reachable HTTPS URL.

## Why Valhalla is not operational today

The backend is configured for Valhalla only, but the repository has no deployed Valhalla host, no generated regional graph tiles, and no live health-checked endpoint. Until `CONTEXTROUTE_VALHALLA_BASE_URL` points to a reachable authenticated deployment with graph tiles, route requests return a recoverable HTTP 503. No OSRM or public-demo fallback is attempted.

## Prerequisites and sizing

- Linux host or VM with Docker Engine and Docker Compose v2.
- Persistent disk for the PBF extract, generated graph tiles, and tile archive. Size the volume from the selected extract and measure the actual generated footprint before production.
- Regional OSM extracts are preferable to the entire India extract for a first launch. The live Geofabrik Southern Zone listing was checked on 2026-11-27: `southern-zone-latest.osm.pbf` was available at approximately 535 MB. The current India extract was approximately 1.6 GB. These are compressed PBF download sizes, not graph-tile disk requirements; the generated graph, tile archive and build scratch require additional storage. Check the region's published `.geojson` extent before selecting any test or launch coordinates.
- Start regional evaluation with at least 4 vCPU and 12 GiB RAM allocated to the container as a **capacity-planning starting point**, not a guarantee. Tile-build peak memory depends on the selected geography, data density, Valhalla version and build settings. Increase resources or reduce the extract if the build is killed.
- Use a pinned, tested Valhalla image tag or digest in production; do not rely on `latest` for a controlled release.

## First deployment

1. Copy `.env.example` to `.env`.
2. Set `VALHALLA_OSM_PBF_URL` to an HTTPS Geofabrik regional `.osm.pbf` extract that covers the intended service area. The corrected Southern Zone sample URL is `https://download.geofabrik.de/asia/india/southern-zone/southern-zone-latest.osm.pbf`. Geofabrik publishes a region extent file at `https://download.geofabrik.de/asia/india/southern-zone/southern-zone.geojson`; validate the full route corridors against that polygon before launch. A regional graph is not full-India coverage.
3. The example pins the upstream `valhalla-scripted` 3.9.3 multi-architecture manifest digest (`sha256:d438…`). Confirm the exact architecture digest and pass the live route smoke tests before production; update the pin deliberately rather than using `latest`. Tune CPU/RAM limits to the host. Set `VALHALLA_API_TOKEN` for the Caddy reverse proxy and the same value as `CONTEXTROUTE_VALHALLA_API_TOKEN` in the backend.
4. Run `bash deploy.sh`. The official scripted image downloads the PBF, generates graph tiles, then starts the service. First boot may take substantial time.
5. The script polls `GET /status` for up to 30 minutes, then executes three real `auto` route requests against the local graph: Bengaluru–Chennai, Hyderabad–Bengaluru and Kochi–Chennai. Each must return a non-empty trip, positive distance/ETA and route geometry. It prints the actual distance, ETA and number of provider-returned alternatives; it does not require Valhalla to return three routes. Startup fails if readiness or any route smoke test fails. These checks validate the graph for these corridors only, not every road or vehicle profile in the region.
6. Configure a TLS reverse proxy (Caddy, nginx or equivalent) with authentication/rate limits as appropriate. Do not expose port 8002 directly to the public internet.
7. `VALHALLA_STARTUP_TIMEOUT_SECONDS` defaults to 1800 seconds and can be increased for slower first-time regional graph builds. Set the backend environment:
   - `CONTEXTROUTE_ROUTING_PROVIDER=valhalla`
   - `CONTEXTROUTE_VALHALLA_BASE_URL=https://<your-real-host>`
   - `CONTEXTROUTE_ROUTING_FALLBACK_TO_OSRM=true` (optional; enabled by default)
8. Restart the backend and test a known route for each enabled costing profile. Also verify the response's `provider`, `profile_used`, `provider_applied_preferences` and `provider_notes`.

The Android app must continue to call the ContextRoute backend only. Never place the Valhalla host or bearer token in Android configuration. Use `backend/valhalla/Caddyfile` for the authenticated TLS reverse-proxy pattern.

## Updating map data

Geofabrik extracts are refreshed regularly. Geofabrik attributes the data to OpenStreetMap contributors and publishes it under ODbL 1.0. Preserve visible OpenStreetMap attribution and satisfy ODbL obligations for any redistributed database/derivative. See [Southern Zone extract and extent](https://download.geofabrik.de/asia/india/southern-zone/) and [ODbL 1.0](https://opendatacommons.org/licenses/odbl/1-0/). Schedule a controlled update process: download a new PBF, validate its checksum, build new tiles in a separate volume/release, run smoke routes, then switch traffic. Do not overwrite the only working graph during a build. Record the extract URL, retrieval timestamp, checksum, image digest and tile build version for every release. OSM data is licensed under ODbL; retain required attribution.

## Health and operations

- Valhalla `GET /status` returns version and `tileset_last_modified`; verbose status can additionally report `has_tiles`, but verbose checks may be expensive. The deployment script checks the normal status response and any reported `has_tiles=false`.
- Monitor HTTP availability, request latency, 4xx/5xx rates, CPU, memory, disk, restart count and tile age.
- Keep the service behind TLS and the backend network boundary. Apply request limits at the reverse proxy.
- A healthy process does not prove regional coverage or route quality. Run smoke routes near the geographic edges and across all supported profiles after every graph update.

## Provider readiness API

The backend exposes `GET /api/v1/routing/provider-health`. With Valhalla selected it performs a bounded request to the configured Valhalla `/status` endpoint and returns provider readiness and version/tile timestamp when supplied. No fallback provider is registered. The root `/health` endpoint only indicates that the API process is alive; it is not a routing-provider readiness check.

## Capability and provider-failure behavior

Valhalla costing controls are provider-specific and generally soft preferences. Highway/toll settings reduce preference; they do not guarantee exclusion. Pedestrian wheelchair costing does not certify curb ramps, lifts or step-free access. Lighting/hill/step behavior depends on mapped attributes. No live traffic feed is created by this deployment.

Valhalla is the exclusive route calculation provider. If it is unconfigured, unavailable, times out, or returns no route, the API returns a recoverable error and never switches to another provider. The backend-to-Valhalla endpoint is protected by an Authorization bearer token at the TLS reverse proxy; the Android client calls only the ContextRoute API. No public demo routing server is configured.

## Teardown

`docker compose --env-file .env -f docker-compose.yml down` stops the service but preserves the graph volume. Add `-v` only when intentionally deleting the downloaded extract and generated tiles.
