# Valhalla deployment, graph coverage and capacity decision

**Decision date:** 2026-11-28. **Policy:** Valhalla is the exclusive route provider; no OSRM fallback, public demo routing server, synthetic route or simulated traffic.

## Runtime topology

```text
Native Android --HTTPS--> Render FastAPI backend --HTTPS + bearer token--> Codespaces forwarded HTTPS URL
                                                                                 |
                                                                  TLS terminates at GitHub edge
                                                                                 |
                                                                     HTTP to loopback :8080
                                                                                 v
                                                                       Caddy bearer-token gate
                                                                                 |
                                                                   private Compose bridge network
                                                                                 v
                                                                        Valhalla :8002
Render FastAPI backend --TLS--> Supabase PostgreSQL/PostGIS (guest data, saved places, hazards, cache)
```

Android calls only `POST /api/v1/routing/routes`; it must never contain the Valhalla URL or token. Compose does not publish Valhalla port 8002 to the Codespace host. Caddy and Valhalla share a private Compose bridge network; only Caddy binds loopback port 8080. Forward only 8080 through Codespaces. GitHub's public forwarded URL is open to anyone who knows it, so Caddy validates the backend bearer token. Supabase stores application records and route-cache metadata, not graph tiles.

## Graph strategy and coverage

Full India is not viable on the available free infrastructure. The initial phased graph strategy is a Southern Zone regional pilot. Check `southern-zone.geojson` against all supported origin/destination corridors before claiming coverage. For every graph build, pin an exact dated PBF, record its version and checksum, Valhalla image/version, graph build time and coverage polygon. Do not claim nationwide coverage or join disconnected regional graphs without validating cross-region routes.

Geofabrik currently reports approximately **535 MB compressed** for Southern Zone and **1.6 GB compressed** for India. These are source PBF sizes, not generated graph sizes; generated tiles and build scratch require additional storage. Sources: [Southern Zone](https://download.geofabrik.de/asia/india/southern-zone/) and [India](https://download.geofabrik.de/asia/india/).

**Repository status:** no graph has been built or deployed. Southern Zone is a planned first region, not active coverage.

## Resource feasibility

Render Free web services provide 0.1 CPU / 512 MB RAM and do not support persistent disks. They may restart and spin down. This is unsuitable for Valhalla graph build or reliable graph serving. Sources: [Render Free](https://render.com/docs/free), [compute plans](https://render.com/docs/compute-plans), [persistent disks](https://render.com/docs/disks).

Render lists 4 CPU / 16 GB as a paid web-service tier; persistent storage costs extra. No paid plan is activated. See [Render pricing](https://render.com/pricing). The existing compose resource profile is a regional starting point only, not a measured guarantee. Full-India memory, tile-size, build-time and serving requirements have not been measured.

GitHub Codespaces is a temporary evaluation path, not an always-on service. Its default idle timeout is 30 minutes and its maximum lifetime is 12 hours; a four-core Codespace consumes four core-hours for each active wall-clock hour. Personal included quotas are plan-specific, and usage beyond them is blocked only when no payment method is available. See [GitHub Codespaces billing](https://docs.github.com/en/billing/concepts/product-billing/github-codespaces). Do not add a payment method or enable paid overage under the $0 constraint.

Do not build the graph on the user's Windows laptop or Render Free. The reported 19 GB of free Codespaces disk is not a measured peak-space requirement for the PBF, graph tiles and build scratch. Persistent production serving still requires a dedicated Linux host/VM with adequate storage, DNS and TLS.

## Deployment security and reproducibility

- The pinned Valhalla image, persistent tile volume, restart policy, health probe and route smoke-test script are under `backend/valhalla/`.
- Keep Valhalla port 8002 off the host; Caddy and Valhalla communicate over their private Compose bridge.
- Publish only Caddy's loopback HTTP port 8080, then forward 8080 through Codespaces. GitHub terminates external HTTPS; Caddy does not request a certificate for a placeholder hostname.
- Keep the random 32+ character bearer token in the Codespace environment and backend secret manager; never commit it.
- Set `CONTEXTROUTE_VALHALLA_BASE_URL` to the current Codespaces HTTPS URL.
- Set a unique `CONTEXTROUTE_VALHALLA_GRAPH_VERSION` for each exact graph snapshot.
- Keep source PBF and generated tiles on persistent storage; do not rebuild on each backend restart.
- Build a new graph release separately, smoke-test it, then switch the proxy.

The persistent cache key includes coordinates, Valhalla costing request, alternatives, normalized context preferences, endpoint, engine version and graph version. TTL expiry and `force_refresh=true` are supported. Change graph version whenever graph tiles change.

## API behavior

- `GET /api/v1/routing/provider-health` reports configured/healthy state and graph version.
- `POST /api/v1/routing/routes` requests a primary route and up to two alternatives. Fewer are accepted; zero valid routes is an error.
- Provider outage, unconfigured URL, timeout or no route returns a recoverable error. There is no fallback.
- ETA is a road-network estimate without live traffic adjustment.
- Toll/highway settings are soft preferences. Hazard reports are provenance-labelled annotations, not verified closures or safety scores.

## Manual blockers

No graph has been built or deployed, and no live Valhalla endpoint is active. Codespaces still requires manual public forwarding for port 8080 and backend URL/token wiring. A persistent production host and storage remain unprovisioned; real graph generation and route smoke tests require a deliberate, quota-aware deployment.
