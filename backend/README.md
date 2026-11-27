# ContextRoute AI Backend

FastAPI REST API for ContextRoute AI, backed by the existing PostgreSQL/PostGIS schema. The backend uses trusted server-side database credentials; Android clients must never receive a database URL or Supabase service-role key. No local PostgreSQL installation or container runtime is required.

## Run locally

Use Python 3.12 or newer and a managed PostgreSQL database with PostGIS enabled (the configured Supabase project is suitable).

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
python -m pip install -e ".[dev]"
cp .env.example .env
```

Set `CONTEXTROUTE_DATABASE_URL` in `.env` to the backend-only database connection string. The example is a placeholder, not a credential. Use TLS and URL-encode special characters in the username/password. Never commit `.env`.

The verified Supabase database is currently at `0001_initial`. Before applying pending revisions, confirm the revision and schema state against the target database. Do not stamp, downgrade, or rerun `0001_initial`.

```bash
alembic current
alembic history
alembic upgrade 0001_initial:head --sql
uvicorn app.main:app --reload --host 0.0.0.0
```

The offline command renders SQL only; it does not connect to or change a database. The API listens on port 8000. For the Android emulator, set the root `.env` value `CONTEXTROUTE_BACKEND_BASE_URL=http://10.0.2.2:8000`; `10.0.2.2` routes from the emulator to the development host. For a physical device using Codespaces, forward port 8000 in VS Code, set its visibility to Public so the native app can reach the HTTPS forwarded URL without GitHub browser cookies, and set that URL as `CONTEXTROUTE_BACKEND_BASE_URL` in the root `.env`. Public forwarding exposes the API to the internet; retain authentication for writes and use HTTPS. Debug builds allow local cleartext HTTP, but release builds require an HTTPS backend URL. For a physical device using a local computer, use the computer's reachable LAN address and ensure the firewall allows the API port.
The optional container image starts only the API and does not apply migrations during startup. Run reviewed migrations as a separate deployment step.

## Environment

| Variable | Purpose |
| --- | --- |
| `CONTEXTROUTE_DATABASE_URL` | Trusted backend PostgreSQL URL using `postgresql+psycopg://`; required for database endpoints. |
| `CONTEXTROUTE_ENVIRONMENT` | Deployment environment label. |
| `CONTEXTROUTE_API_V1_PREFIX` | Versioned API prefix; defaults to `/api/v1`. |
| `CONTEXTROUTE_CORS_ORIGINS` | Explicit browser origins, as a JSON list. |
| `CONTEXTROUTE_ROUTING_PROVIDER` | `osrm` (default) or `valhalla`. Valhalla is never auto-enabled. |
| `CONTEXTROUTE_OSRM_BASE_URL` | Optional trusted OSRM endpoint, without a trailing slash. If absent or unavailable, route requests return HTTP 503. |
| `CONTEXTROUTE_VALHALLA_BASE_URL` | Optional self-hosted/approved Valhalla base URL, without `/route`. Required when `CONTEXTROUTE_ROUTING_PROVIDER=valhalla`. |
| `CONTEXTROUTE_OSRM_TIMEOUT_SECONDS` | OSRM request timeout. |
| `CONTEXTROUTE_MAX_NEARBY_RADIUS_M` | Maximum spatial query radius; defaults to 50,000m. |
| `CONTEXTROUTE_PROVIDER_STALE_AFTER_SECONDS` | Age after which observations are classified as stale. |
| `CONTEXTROUTE_GUEST_TOKEN_LIFETIME_DAYS` | Guest bearer-token lifetime; defaults to 90 days. |
| `CONTEXTROUTE_ADMIN_API_TOKEN` | Optional high-entropy secret for privileged hazard-status updates. Status updates fail closed with HTTP 503 when unset. |

`CONTEXTROUTE_DATABASE_URL` and `CONTEXTROUTE_ADMIN_API_TOKEN` are secrets. Keep them in the hosting provider's secret manager or an untracked local `.env`, never in the Android app or source control. The database role must be restricted to trusted backend use and have the table privileges required by the API. This change does not modify RLS policies or grants; check the target project's existing policies and role privileges before deployment.
When `CONTEXTROUTE_ENVIRONMENT` is `production` (or `prod`), startup rejects the development database fallback, non-PostgreSQL URLs, and loopback database hosts. If configured, the administrative token must be at least 32 characters.

## Render Deployment & Infrastructure Setup

To deploy the FastAPI backend on Render:

1. **Service Type**: Create a new **Web Service** connected to your repository (selecting the `backend` directory).
2. **Runtime**: Python 3.12 or Docker (using `backend/Dockerfile`).
3. **Build Command**: `pip install .`
4. **Start Command**: `uvicorn app.main:app --host 0.0.0.0 --port $PORT`
5. **Health Check Path**: `/health` (or `/api/v1/health/live`).
6. **Required Environment Variables**:
   - `CONTEXTROUTE_ENVIRONMENT`: `production`
   - `CONTEXTROUTE_DATABASE_URL`: Your Supabase connection string using `postgresql+psycopg://` with `?sslmode=require`.
   - `CONTEXTROUTE_ROUTING_PROVIDER`: `osrm` by default; set `valhalla` only after deploying and validating your own endpoint.
   - `CONTEXTROUTE_OSRM_BASE_URL`: Trusted OSRM instance URL (e.g., `https://router.project-osrm.org` or your deployed OSRM instance).
   - `CONTEXTROUTE_VALHALLA_BASE_URL`: Required only when Valhalla is selected; use a self-hosted or explicitly approved endpoint.
   - `CONTEXTROUTE_ADMIN_API_TOKEN`: Random secret token at least 32 characters long.
7. **Android Client Configuration**:
   - **Emulator**: `CONTEXTROUTE_BACKEND_BASE_URL=http://10.0.2.2:8000`
   - **Local Physical Device**: `CONTEXTROUTE_BACKEND_BASE_URL=http://<YOUR_LOCAL_LAN_IP>:8000`
   - **Production App**: `CONTEXTROUTE_BACKEND_BASE_URL=https://<your-render-service>.onrender.com` (Release builds strictly enforce HTTPS).

## Routing provider comparison and deployment decision

| Provider | Context/costing capability | Cost / operational constraint | Decision |
|---|---|---|---|
| OSRM | Static Lua profile, route alternatives and turn instructions; no runtime traveler/purpose or toll/highway costing in the active configuration | Open source to self-host; public demo is shared fair-use infrastructure with no SLA | Retained as current default/fallback |
| Valhalla | Runtime costing profiles for auto, bus, taxi, truck, motor scooter and pedestrian; pedestrian options include wheelchair, hill, step and lighting preferences; route maneuvers can expose toll/highway/rough flags | Open source and no API key, but requires an approved host, memory and regional OSM graph/tile data; public demos are not assumed to be production infrastructure | Selected optional provider; backend adapter is implemented but not activated without a configured endpoint |
| openrouteservice | Rich profiles and avoid-feature controls, plus alternatives and POI/elevation endpoints | Hosted API requires a server-side API key and has per-minute/daily quotas; free quota is not an always-on SLA; self-hosting also requires graph infrastructure | Not selected because no API key/hosted quota dependency was approved |
| GraphHopper | Custom models can adjust road-class priority/speed and create custom profiles | Hosted API requires an API key and its Free plan is non-commercial with limited credits/no guarantees; self-hosting still requires graph infrastructure | Not selected for the intended production app |

OSRM remains the default because the project has no approved Valhalla deployment. OSRM returns actual geometry, route estimates and maneuvers, but the active profile is generic driving and does not apply trip-purpose, traveler, accessibility, toll or vehicle-specific costing inputs.

Valhalla is the preferred upgrade path for *supported* contextual routing. Its API accepts costing profiles such as `auto`, `bus`, `taxi`, `truck`, `motor_scooter` and `pedestrian`, plus soft `use_highways` / `use_tolls` preferences. These are willingness settings, not hard guarantees. They are sent only for auto, bus, truck and motor-scooter profiles; the taxi profile does not receive these settings. Truck restrictions depend on mapped OSM attributes and configured/default dimensions; this app does not collect the actual vehicle's height, width, length or weight. Pedestrian `type=wheelchair` changes costing defaults but is not an accessibility audit or step-free guarantee. For walking routes, senior/mobility/pregnancy context can request softer hill and mapped-step costing (`use_hills=0`, `step_penalty=300`), and night-travel purpose can request `use_lit=1`; these depend on OSM elevation, step and lighting tags and do not guarantee gradients, step-free access or lighting. Family/group/children context, most trip purposes, live traffic and real-time closures are not used by this adapter. Valhalla's toll/highway maneuver flags are OSM graph evidence and may be incomplete. Hard exclusions are experimental and disabled by default on Valhalla servers, so the adapter does not claim guaranteed toll/highway exclusion.

The backend adapter validates Valhalla geometry, maneuvers and route summaries, caps output at three actual provider-returned routes, and keys its short-lived cache by canonical request preferences. It is activated only when `CONTEXTROUTE_ROUTING_PROVIDER=valhalla` and a reachable `CONTEXTROUTE_VALHALLA_BASE_URL` are configured. The FOSSGIS public demo is fair-use infrastructure and asks end-user app publishers to contact maintainers and identify the client; it is not selected as a production dependency. Self-hosting requires compute, memory and regional OSM graph/tile data; no free always-on Valhalla deployment is included here.

## API

Interactive OpenAPI documentation is available at `/docs`; the machine-readable document is `/openapi.json`. All application endpoints are under `/api/v1`.
Requests are limited to 1 MiB, nearby radii to the configured cap (50 km by default), page sizes to 100, sync batches to 100 events, and each event payload to 64 KiB. Add IP-based throttling for public device registration at the API gateway or hosting edge before exposing the service publicly.

### Health

- `GET /api/v1/health/live`
- `GET /api/v1/health/ready` (checks database connectivity and PostGIS)

### Places and Explore

- `GET /api/v1/places/categories`
- `GET /api/v1/places/category/{slug}?page=1&page_size=20`
- `GET /api/v1/places/{place_id}`
- `GET /api/v1/places/search?q=clinic&page=1&page_size=20`
- `GET /api/v1/places/nearby?latitude=12.9&longitude=77.6&radius_m=5000&category=healthcare&page=1&page_size=20`

Place responses include source and update timestamps; category, address, image URL and verification data are returned when present in the imported catalog. Pagination is bounded to 100 entries per page.

### Emergency facilities

- `GET /api/v1/emergency/hospitals/nearby?latitude=...&longitude=...&radius_m=...`
- `GET /api/v1/emergency/police/nearby?latitude=...&longitude=...&radius_m=...`
- `GET /api/v1/emergency/fire/nearby?latitude=...&longitude=...&radius_m=...`
- `GET /api/v1/emergency/facilities/nearby?facility_type=...&latitude=...&longitude=...`
- `GET /api/v1/emergency/facilities/{facility_id}`

Facility results include provenance, freshness and verification state. They are directory information only and do not connect to an emergency control room or guarantee response.

### Hazards

- `POST /api/v1/hazards` (requires a registered device bearer token and `Idempotency-Key` UUID)
- `GET /api/v1/hazards/nearby?latitude=...&longitude=...&radius_m=...`
- `GET /api/v1/hazards/{hazard_id}`
- `PATCH /api/v1/hazards/{hazard_id}/status` (requires `X-Admin-Token`)

New community reports are stored as `pending_review`; they are not automatically verified. Status changes are constrained and recorded in `hazard_status_history`. A status update also queues a pending sync event for the originating guest device when available.
Each registered device may submit at most 20 hazard reports per hour; idempotent retries of an existing report do not consume additional quota.

Example report:

```json
{
  "hazard_type": "pothole",
  "coordinates": {"latitude": 12.9, "longitude": 77.6},
  "description": "Large pothole in the left lane",
  "severity": "high"
}
```

### Traffic and road context

- `GET /api/v1/traffic/nearby?latitude=...&longitude=...&radius_m=...&page=1&page_size=50`
- `GET /api/v1/road-conditions/nearby?latitude=...&longitude=...&radius_m=...&condition_type=construction`
- `GET /api/v1/providers`

These endpoints return stored observations and their source, age, status and freshness. No traffic provider is configured by default. Empty data is reported as unavailable; stale data remains marked stale. Community reports, provider observations and imported reference data are identified separately. The API does not fabricate congestion or safety scores.

### Routing

- `POST /api/v1/routing/routes`

Provide origin and destination `{ "latitude": ..., "longitude": ... }` objects and optional `alternatives` / `max_alternatives`. Routes use OSRM driving geometry and steps when `CONTEXTROUTE_OSRM_BASE_URL` is configured. The successful response uses the common `{ "data": ..., "meta": ... }` envelope. The returned estimate is a static road-network estimate, not live traffic-aware.

### Guest synchronization

- `POST /api/v1/devices` registers a client-generated installation UUID and returns a random bearer token once. The request must include a client-generated recovery token with at least 32 bytes of randomness, base64url-encoded without padding; store it securely on the device. Repeating registration does not reveal an existing access token.
- `POST /api/v1/devices/{device_id}/token/rotate` replaces the authenticated device's token and can enroll or replace its recovery token. `POST /api/v1/devices/{device_id}/token/recover` uses the client-held recovery token to issue a fresh access token even after expiry. `POST /api/v1/devices/revoke` revokes the authenticated device and removes its recovery hash.
- `POST /api/v1/sync` accepts up to 100 guest preference, saved-place or hazard events. Each event needs a unique `event_id`; identical replays are acknowledged without reapplying mutations, while reusing an ID with different content returns a conflict. Events recorded before payload hashes were added cannot be verified as identical; submit those retries with new event IDs.
- `GET /api/v1/sync/state?page_size=100&saved_places_offset=0&hazard_reports_offset=0` retrieves paginated guest state. Follow the returned `saved_places_next_offset` and `hazard_reports_next_offset` values independently until each is `null`.
- `GET /api/v1/sync/pending` retrieves queued server-to-device changes.
- `POST /api/v1/sync/ack` acknowledges up to 500 pending event IDs.

Authenticated guest requests must include both `Authorization: Bearer <device-token>` and `X-Device-ID: <installation-uuid>`. Access and recovery credentials are high-entropy; only their SHA-256 hashes are stored by the backend. Access tokens have a database-enforced expiry timestamp. Keep the recovery credential in platform-protected storage and treat it as a long-lived bearer secret; loss of both credentials requires a new installation identity. Device IDs alone do not authorize access. No account, OTP or login is required.
Devices registered before revision `0005` have no recovery hash. While their current access token is still valid, rotate it and provide a newly generated recovery token; once the access token expires, an unenrolled device cannot use the recovery endpoint.

## Database and migration notes

The ORM mappings correspond to the existing 13 application tables; they do not create parallel tables. A read-only catalog query against the currently configured workspace database returned the same three physical check names and equivalent definitions as ORM metadata; no renaming migration or metadata correction is indicated by that inspection. `saved_places_check` remains explicitly named because `0004_device_token_lifecycle` addresses it by exact name. `0002_guest_sync` adds a device token hash, saved-place version, community hazard provenance/idempotency key and client sync-event idempotency key. `0003_preference_tombstones` adds a nullable `user_preferences.deleted_at` column; the original schema already contains `saved_places.deleted_at`. `0004_device_token_lifecycle` adds guest-token expiry metadata, assigns existing token hashes a 90-day expiry from migration time, permits soft-deleted saved-place tombstones without a catalog/custom location (after validating the expected existing check constraint), and adds indexes for the three foreign-key columns not covered by indexes created in `0002`. `0005_device_recovery_hash` adds nullable recovery-token and event-request hash columns. Existing events cannot be safely backfilled because their original payloads were not retained; a retry of one of those events returns a conflict rather than being treated as an identical replay. During rollout, drain old sync handlers before enabling the new handlers: old code does not compare request hashes and can still accept mismatched replays. `0004` and `0005` are forward-only. These revisions do not modify RLS or grants.

Do not run `alembic downgrade base`, downgrade production, reset the Supabase database, or edit applied migrations. The verified Supabase project has RLS enabled on all 14 public tables, no public-schema policies, and no direct `anon`/`authenticated` table access. RLS and grants are managed separately from these application-schema revisions. Before production rollout, verify required privileges for the backend and migration roles. A service role with elevated RLS bypass must never be embedded in the Android client.

## Development checks

From `backend/`:

```bash
python -m pytest
mypy app
alembic history
alembic upgrade 0001_initial:head --sql
python -c 'from app.main import app; app.openapi()'
```

Tests use fake database sessions and mocked OSRM responses; they do not claim a live Supabase, PostGIS server or OSRM service was exercised. The health readiness endpoint must be checked against the configured database before deployment.


### Provider reliability and cache correctness

Both OSRM and Valhalla calls use the configured per-request timeout and at most three attempts with bounded exponential backoff for transient network, rate-limit and gateway/server failures. Non-transient provider responses are not retried. OSRM's short-lived process-local cache keys include the normalized provider endpoint, six-decimal coordinates and alternatives settings. Valhalla's short-lived process-local cache keys include the normalized endpoint, canonical request payload and the complete canonical preference set, including context that is recorded but not supported by the active costing profile. Cache hits are reported in response metadata. These in-memory caches are per backend process; they are not a distributed cache or cross-instance invalidation mechanism.

## Current integration limits

- The Android application routes end-to-end via the FastAPI backend endpoint `/api/v1/routing/routes`, which proxies and validates calls to OSRM. Release builds enforce HTTPS.
- No live traffic-data provider or OSM import job is configured; provider metadata and observation tables are read-only through this API.
- OSRM routing requires `CONTEXTROUTE_OSRM_BASE_URL` to be set to a reachable OSRM server instance.
- Context-aware route reranking and personalized safety scoring are not implemented. OSRM alternatives are returned in provider order, with no fabricated score.
- Administrative hazard status changes require `CONTEXTROUTE_ADMIN_API_TOKEN`.
- The existing database's actual RLS policies and grants must be verified in the target Supabase project before deployment; this implementation does not alter them.
