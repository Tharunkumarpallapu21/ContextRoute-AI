> **Historical baseline:** This audit predates the Valhalla-only migration. Its OSRM/default-provider and direct-Android-routing descriptions are superseded by the current implementation and [Valhalla deployment/capacity decision](VALHALLA_DEPLOYMENT_AND_CAPACITY.md). Do not use its historical OSRM status as the current route architecture.

# ContextRoute AI — Complete Project Audit

**Audit date:** 2026-11-25
**Phase:** 1 — Repository audit
**Branch inspected:** `feature/backend-foundation`
**Scope:** Current repository source, existing worktree state, backend/migrations/tests, Android architecture/networking/tests, and safe local validation.

> Sections 1–9 record the Phase 1 baseline before backend corrections. Section 10 records the approved Phase 2 implementation and latest local validation; nothing here represents production database verification.

## 1. Executive summary

ContextRoute AI has a substantial Android Compose application and a locally implemented FastAPI backend. **The Android app is not integrated with that backend.** The app currently routes directly to public OSRM, geocodes with public Nominatim, reads public OpenStreetMap tiles, uses local/demo repositories for Explore and emergency facilities, and persists preferences/saved places/hazard reports in Android DataStore.

The backend exposes health, places, emergency, hazards, context, routing, guest-device, and synchronization endpoints. Its local migration chain is linear through `0004_device_token_lifecycle`; however, production schema/RLS/role state was not queried in this audit. **No production readiness claim is made.**

Local checks found:

- Backend: **39 pytest tests passed**, Python compilation passed for 36 files, `pip check` passed, OpenAPI generated **27 paths / 48 schemas**, and Alembic history/offline SQL rendering passed.
- Android: debug unit tests and debug APK build passed; test reports show **23 unit tests passed**. Android lint completed with **74 warnings and no errors**.
- Static typing: mypy reports **12 errors** in four backend endpoint modules. Ruff is not installed and neither Ruff nor mypy is configured in `pyproject.toml`.
- Production database, PostGIS query execution, migration execution, RLS, grants, OSRM reachability, and on-device/instrumentation flows remain unverified.

**Phase 1 recommendation:** Do not start production migration or describe the app as backend-connected. Resolve the specific high-priority design and consistency questions below, then proceed to Phase 2 backend corrections after approval. Keep the Supabase audit SELECT-only; any production changes require separate explicit approval.

## 2. Repository and worktree baseline

### Project shape

- One Android application module (`:app`) using Kotlin, Jetpack Compose, Navigation Compose, MapLibre, OkHttp, Moshi, and DataStore.
- A `backend/` Python package using FastAPI, SQLAlchemy 2.0, psycopg 3, Pydantic Settings, and Alembic.
- No root `README.md`; backend instructions are in `backend/README.md`.
- No existing `backend/docs/COMPLETE_PROJECT_AUDIT.md` was present at audit start.
- Inventory: 28 backend application Python files, 3 backend test files, 63 Android main Kotlin files, 5 Android unit test files, and 1 instrumentation test file.

### Worktree

The branch was `feature/backend-foundation`, but the worktree was already substantially modified before this audit: multiple Android files, backend files, and Gradle configuration were modified; many backend implementation files and migrations `0002`–`0004` were untracked. These are existing work and were preserved. Do not treat untracked migrations or current worktree changes as committed/released branch state.

The tracked `0001_initial_postgis_schema.py` has a worktree-only RLS block added to its upgrade function. **Do not edit an applied migration to change production.** If the live database is already recorded at `0001_initial`, changing this source file cannot retroactively enable RLS there. Any separately approved RLS correction must be a new forward migration with verified API/migration-role behavior.

An ignored `backend/.env` file exists locally. Its contents were not inspected, printed, or copied. `backend/.env` is ignored and not tracked by Git. Local-only Android settings/keystore files were also not inspected for contents.

## 3. Backend implementation audit

### Implemented locally

| Area | Current implementation | Limits / verification status |
|---|---|---|
| Startup/API | FastAPI app factory, versioned router, CORS configured by explicit origins, request-size middleware, validation/HTTP/database error envelopes | No deployment/runtime environment validation or live server check in this audit |
| Health | Liveness route and readiness check invoking PostGIS | Readiness was not run against a database |
| Places | Category, search, nearby, category results, details; parameterized SQL, pagination, PostGIS distance/radius filtering | Depends on populated catalog tables; no import/ETL job inspected |
| Emergency | Nearby hospitals/police/fire/facilities and details | Database-backed endpoint exists; production content and verification status not checked |
| Hazards | Guest-authenticated creation, nearby/detail reads, admin-token status transition/history, per-device rate limit and idempotency key | Admin token is shared static secret; external rate limiting and real DB concurrency are not tested |
| Route calculation | OSRM API endpoint, route geometry/steps/metrics, explicit 503 when provider is unavailable | Static OSRM estimates only; no traffic-aware/contextual reranking; actual provider not reached |
| Context | Nearby traffic and road-condition queries plus provider metadata | No live provider ingestion is configured; empty or stale data is represented as unavailable/stale |
| Guest identity | One-time token return, SHA-256 token hash at rest, expiry, rotation, revocation, per-device checks | Expired-token recovery is absent; registration is unauthenticated and has no built-in IP throttle |
| Sync | Preference/saved-place/hazard events, optimistic versions, tombstones, pending event acknowledgement/state, database unique IDs | Reused event ID with a changed payload is reported as a duplicate without payload comparison |
| Data provenance | Shared response metadata and provider/source/freshness fields on data endpoints | Completeness and freshness semantics differ between endpoint families; no production provider data verified |
| ORM | 13 application tables, FK/index/constraint metadata, PostGIS geography mapping | API implementation predominantly issues SQL text rather than using ORM relationships; runtime schema not compared to live database |

### API inventory

OpenAPI generated 27 paths / 48 schemas. Application endpoints include:

- Health: `/api/v1/health/live`, `/api/v1/health/ready`
- Places: `/api/v1/places/categories`, `/search`, `/nearby`, `/category/{slug}`, `/{place_id}`
- Emergency: nearby hospitals/police/fire/facilities and facility details
- Hazards: create, nearby, detail, admin status transition
- Context: nearby traffic, nearby road conditions, providers
- Routing: `POST /api/v1/routing/routes`
- Guest/sync: device register/rotate/revoke, sync submit, pending, ack, and state

Preferences are represented through generic sync events rather than dedicated preference endpoints. There is no dedicated route-context scoring endpoint or data-ingestion endpoint.

### Backend configuration and operations

- Settings have bounds for timeouts, nearby radius, and guest token lifetime. Admin secret uses `SecretStr`.
- The default database URL is a local-development placeholder. Missing deployment configuration may therefore fall back to a localhost URL rather than fail early; production configuration should be explicitly validated before release.
- Alembic `env.py` imports `Base.metadata` and uses settings for offline/online URLs. The migration configuration includes a placeholder localhost URL; it is not a production credential.
- Dockerfile runs Uvicorn as an unprivileged user and does not auto-run migrations.
- Optional compose setup includes PostgreSQL/PostGIS for local development.
- No structured request logging, retry/queueing layer, or production deployment manifest was verified in this source audit.

## 4. Database and migration audit

### Local revision chain

`0001_initial` → `0002_guest_sync` → `0003_preference_tombstones` → `0004_device_token_lifecycle`

Local `alembic heads` reports a single head, `0004_device_token_lifecycle`. `0002` adds guest token hash, saved-place version, hazard provenance/idempotency and sync-event idempotency fields/indexes. `0003` adds preference tombstone time. `0004` adds token expiry and backfills existing token hashes to expire 90 days after migration, relaxes the saved-place check for tombstones, and adds three FK indexes.

### Production prerequisite status

| Prerequisite | Status | Reason |
|---|---|---|
| Current production Alembic revision | **UNKNOWN** | No Supabase connection or query was made. Do not infer this from repository state or earlier summaries. |
| Production tables/columns/constraints/indexes match migrations | **UNKNOWN** | Requires read-only catalog output from the target project. |
| `0004` finds exact `public.saved_places_check` with supported definition | **UNKNOWN** | Its guard raises if the constraint is missing, differently named, or has another definition. |
| Three `0004` index names are unused / equivalent existing indexes absent | **UNKNOWN** | Index creation is unconditional; inspect names, definitions, and validity. |
| PostGIS installed/available | **UNKNOWN** | A SELECT-only PostGIS catalog check is included in `backend/scripts/supabase_pre_migration_audit.sql`; it was not run. |
| Production RLS/policies/owners/grants/API and migration role behavior | **UNKNOWN** | The audit script collects these facts but has not been run. |
| Production migration execution/rollback behavior | **UNKNOWN** | No live or staging database was available/used. |

### Migration safety observations

- Reviewed upgrade operations do not explicitly delete application rows.
- Downgrading `0002` drops fields that can contain post-deployment data; downgrading `0003` drops tombstones. `0004` intentionally raises on downgrade.
- `0004` uses normal (not concurrent) index creation, a row backfill, and check-constraint replacement; assess lock duration and WAL on actual table sizes.
- The new `saved_places` tombstone insert requires the relaxed check from `0004`; do not deploy app behavior requiring locationless tombstones before migration.
- Local `0001` creates inline unnamed checks for emergency verification status, hazard status, and import-run status; ORM metadata gives those checks explicit, likely different names. Compare actual catalog names before autogenerate or name-based operations.
- The worktree-only change to `0001` adds RLS enablement on the 13 application tables, but no policies. Do not rely on editing a stamped migration for existing databases. RLS with no applicable policy blocks non-owner, non-`BYPASSRLS` access; ownership and bypass behavior must be validated for each role.
- Migration files `0002`–`0004` are currently untracked in this worktree. They must be reviewed and intentionally added to source control before a deployment workflow can consume them.

The companion [pre-migration checklist](supabase_pre_migration_checklist.md) and [SELECT-only Supabase catalog script](../scripts/supabase_pre_migration_audit.sql) are preparation artifacts only. Neither has been executed against Supabase.

## 5. Security, correctness, and reliability findings

| Priority | Finding | Evidence / impact | Recommended resolution |
|---|---|---|---|
| **High** | Expired guest token has no recovery path | Auth rejects expired tokens; rotation also requires an unexpired token; re-registering an existing device does not return a token. A device missing its expiry window can lose access to server-side sync state. | Define a secure recovery/continuity flow without trusting the device UUID alone. Test normal rotation, missed expiry, lost rotation response, and revoked-device behavior before enabling production expiry. |
| **High** | Sync event ID is not bound to immutable payload | `_apply_event` returns `duplicate` by `(device_id, client_event_id)` without comparing entity, operation, version, or payload. Client bug/reuse can be silently acknowledged and make a changed event appear accepted. | Persist a canonical request hash or equivalent immutable request fields and return conflict on mismatch; add a forward migration and regression tests. |
| **High / release blocker** | Production DB/RLS/privilege state unverified | API relies on a trusted database role. Local RLS block creates enabled/no-policy tables; owner, `BYPASSRLS`, FORCE RLS, and role grants affect actual access. | Run and review the SELECT-only catalog audit; confirm actual API and migration roles, table ownership, grants, and RLS semantics. Do not broaden grants or add policies without a separate approved design. |
| **High** | Device registration is unauthenticated and not IP-rate-limited | `/devices` accepts a caller-selected installation UUID and claims an unused ID; an attacker who learns an ID first can preclaim it. Re-registration does not recover the one-time token. | Add gateway/edge throttling and decide whether registration challenge/attestation or another ownership proof is needed. Avoid UUID-only recovery. |
| **Medium** | Migration 0004 operational/compatibility preconditions | Exact named check is mandatory; indexes are created unconditionally and non-concurrently; rollback is deliberately unsupported. | Verify catalog first, estimate table sizes and lock impact, test with equivalent PostgreSQL/PostGIS and roles, and use only a reviewed forward correction if drift is found. |
| **Medium** | ORM and migration physical check-constraint names may diverge | Unnamed checks in `0001` likely receive PostgreSQL-generated names; ORM metadata names checks explicitly. This can cause noisy/incorrect Alembic autogenerate or name-based migrations. | Compare actual names/definitions and reconcile through reviewed forward migration or model metadata; never rewrite applied `0001`. |
| **Medium** | mypy reports 12 errors | Errors are in `sync.py`, `places.py`, `hazards.py`, and `context.py`, involving optional row access, result typing, and response-model construction. | Fix with typed row/result handling and explicit response models; configure mypy in the project and run it in CI. |
| **Medium** | Default DB URL is a development fallback | If deployment omits the DB URL, application code can try localhost instead of failing configuration validation at startup. | Require an explicit database URL in production environment mode, without including credentials in errors/logs. |
| **Medium** | Android does not use backend guest auth or sync | Local hazard store explicitly labels reports as saved locally/no backend sync; saved places/preferences are device-local. | Implement a centralized API client and sync/token storage only after backend contract and recovery semantics are settled. |
| **Low / operational** | Public OSM/OSRM service dependency | Android directly calls public Nominatim, OSRM demo routing, and OSM tile servers; Android local network errors are caught, but usage/rate/availability are outside the project. | Use a production-approved provider/service plan, comply with provider usage policies, and surface unavailable states. Do not treat public demo service as an SLA-backed production backend. |

### Guest-device lifecycle detail

- Initial registration stores only a hash and reveals the random bearer once.
- Rotation requires the old bearer, atomically replaces the stored hash, and returns a new token once with `Cache-Control: no-store`.
- Revocation clears token hash and sets expiry to now; the installation ID cannot register again through this endpoint.
- Concurrency, recovery, rate-limit, and actual persistence behavior have only fake-session/unit coverage; no real PostgreSQL concurrency test was performed.

## 6. Android audit and backend integration readiness

### Current architecture

- Entry point is `MainActivity`; Compose navigation uses separate Home and Explore nav controllers with top-level Home/Explore/Report tabs.
- UI and state are organized into `data/local`, `data/model`, `data/provider`, `data/repository`, `ui/*`, and DataStore-backed stores.
- Routing and geocoding are independent direct network providers using OkHttp/Moshi. Routing calls `router.project-osrm.org`; geocoding calls `nominatim.openstreetmap.org`. Map tiles use `tile.openstreetmap.org`; MapLibre style also references an imagery tile service.
- Explore, nearby, and emergency data use `LocalExploreRepository`, `LocalNearbyRepository`, and `LocalEmergencyRepository` containing local/demo entries. Their data is not fetched from backend endpoints.
- Saved destinations, travel preferences, profile/settings, recent searches, and hazard reports are persisted locally. Hazard reports state that no backend sync is configured.
- The Android manifest requests internet, network state, coarse location, and fine location. Microphone permission/functionality was not found in the inspected manifest/integration search.

### Integration gaps

- No centralized API base URL, Retrofit service, backend repository, API DTO layer, guest-token repository, or API error adapter was found.
- No Android screen currently calls the `/api/v1` FastAPI routes.
- Home and routing use Android-side OSRM provider, not backend `/routing/routes`.
- Explore/nearby/emergency content remains local/demo rather than backend-backed.
- Report submission is saved locally, with no upload queue/retry/acknowledgement.
- Saved places and travel preferences do not sync to backend; offline local persistence exists but no remote conflict handling is connected.
- No Android-to-backend authentication, token rotation, expiry recovery, sync status, or response provenance adaptation exists.
- Android permissions/device behavior and route navigation were not manually exercised on a device in this audit.

## 7. Tests and validation

| Command/check | Result |
|---|---|
| `cd backend && python -m pytest` | **39 passed**, 1 Starlette/httpx deprecation warning |
| Python compile of app/migrations/tests | **36 files passed** |
| `cd backend && python -m pip check` | Passed; no broken requirements |
| `cd backend && alembic heads && alembic history` | Passed; single head at `0004_device_token_lifecycle` |
| `cd backend && alembic upgrade 0001_initial:head --sql` | Passed offline; generated 92 lines through `0004`; no DB connection |
| OpenAPI generation | **27 paths / 48 schemas** |
| `git diff --check` | Passed |
| `ruff check app migrations tests` | Not run: Ruff is not installed |
| `mypy app` | **Failed: 12 type errors** across four modules |
| `gradle --no-daemon testDebugUnitTest assembleDebug` | **BUILD SUCCESSFUL**; test XML: **23 tests, 0 failures, 0 errors, 0 skipped**; debug APK assembled |
| `gradle --no-daemon lintDebug` | **BUILD SUCCESSFUL**, **74 warnings**, no errors |
| Android instrumentation tests/device smoke test | Not run |
| Production/staging PostgreSQL/PostGIS/API verification | Not run |
| Dependency vulnerability scan | Not run; `pip check` only checks dependency consistency |

Android lint warnings are primarily dependency/new-version notices, icon/resource lint, and four `LocationManager.FUSED_PROVIDER` `InlinedApi` warnings relative to min SDK 24. Gradle also emitted an Android SDK XML compatibility warning and Gradle deprecation warning. The lint report is generated under ignored build output and was not committed.

## 8. Exact implementation sequence recommended

### Phase 1 — Audit (current)

- Completed this static repository audit.
- Preserved existing worktree state.
- Prepared the read-only migration SQL and checklist.
- Production catalog state remains UNKNOWN; no live query was run.

### Phase 2 — Backend corrections (approval required before implementation)

1. Define safe guest-token recovery and registration ownership/rate-limit behavior.
2. Bind sync event IDs to payloads and reject mismatched replay; add tests and a reviewed forward migration.
3. Resolve SQLAlchemy typing errors; add mypy configuration/checks and address issues.
4. Validate production configuration fails closed when required secrets/DB URL are missing.
5. Add real PostgreSQL/PostGIS integration tests for migration execution, transaction behavior, sync conflicts, and concurrency.
6. Confirm whether the ORM/migration constraint-name mismatch should be corrected in metadata or a forward migration.

### Phase 3 — Database readiness (read-only until separately approved)

1. Run `backend/scripts/supabase_pre_migration_audit.sql` in the intended Supabase SQL Editor after replacing only role-name placeholders.
2. Review every PASS/FAIL/UNKNOWN against `backend/docs/supabase_pre_migration_checklist.md`.
3. Do not stamp, rerun, or rewrite applied migrations. Prepare a reviewed forward reconciliation only if catalog state proves it necessary.
4. Assess locks/table sizes and backup/restore before any separately approved migration.

### Phase 4 — Backend completion

1. Complete prioritized backend corrections and APIs.
2. Configure CI for pytest, type checking, and lint/dependency scanning.
3. Add provider ingestion only with real source/attribution, or keep unavailable data explicit.
4. Document API contracts, deployment, operational rate limits, and migration rollback limitations.
5. Prepare `backend/docs/BACKEND_COMPLETION_REPORT.md` after implementation and testing.

### Phase 5 — Staging verification

1. Use a disposable/staging PostgreSQL/PostGIS database and least-privilege/production-equivalent roles.
2. Apply/reconcile reviewed migrations only after explicit approval for that target.
3. Validate API, RLS, guest token lifecycle, PostGIS queries, hazard/idempotency races, and sync behavior.
4. Keep production credentials and data out of tests/reports.

### Phase 6 — Android integration

1. Confirm backend base URL/environment strategy with no embedded credentials.
2. Build typed API/client/repository layer using current architecture and stable error states.
3. Wire routing, search, Explore, emergency, reports, preferences, saved places, and guest sync incrementally.
4. Preserve local offline data and add safe retry/conflict status without silently losing reports.
5. Build and test Android; verify location permissions, navigation, and server flows on an emulator/device.
6. Prepare `docs/ANDROID_BACKEND_INTEGRATION_REPORT.md`.

### Phase 7 — Final verification

Run backend pytest, Ruff/mypy, dependency checks, Alembic heads/history and offline generation, OpenAPI, staging integration tests, Android lint/build/unit/instrumentation checks, and produce final reports that explicitly distinguish local, staging, and production verification. Production changes/deployment require separate approval.

## 9. Phase 1 completion and approval gate

**Changed for this phase:** created `backend/docs/COMPLETE_PROJECT_AUDIT.md`; extended the existing read-only SQL audit with a PostGIS extension/version query and documented that prerequisite in the checklist. No application source or migration implementation was changed. No Supabase connection, SQL execution, migration, deployment, commit, or push was performed.

**Unresolved blockers:** production schema/role/RLS status is UNKNOWN; no token recovery flow; no payload-bound sync event deduplication; unauthenticated registration has no built-in rate limiting/ownership challenge; 12 mypy errors; Android is not connected to the backend; migration files remain untracked in the current worktree.

**Next phase:** Phase 2 backend corrections. Stop here for review and explicit approval before implementing corrections, performing any database write, or integrating Android with the backend.

## 10. Approved Phase 2 implementation update

Phase 2 was approved for local backend corrections only. The following updates are implemented in source:

- Added a client-generated recovery credential for device registration and token rotation. The backend stores only its SHA-256 hash; `POST /api/v1/devices/{device_id}/token/recover` issues a new access token after expiry, is retryable with the persistent client credential, rejects revoked/invalid devices, and sends `Cache-Control: no-store`.
- Added forward-only migration `0005_device_recovery_hash` after `0004`. It adds nullable recovery-hash and sync-request-hash columns. Existing devices remain unenrolled until they rotate with a recovery credential. Existing sync events cannot be backfilled because the original payloads were never stored; their NULL hash is treated as unverifiable and returns a conflict rather than duplicate.
- Sync event IDs are now bound to a deterministic hash of entity type, operation, client version, and canonical JSON payload. Identical retries do not reapply mutations; changed payloads with the same event ID return a conflict.
- Production settings now fail during configuration if the DB URL is missing/placeholder, non-PostgreSQL, or points to a loopback host. A configured production admin token must be at least 32 characters.
- Corrected mypy typing issues and added mypy development configuration. Regression tests cover check expressions and the migration-sensitive `saved_places_check` name. Phase 3's read-only catalog query found the three generated check names and expressions match ORM metadata; no ORM or migration correction is indicated.

### Phase 2 validation

- Backend pytest: **52 passed**, one Starlette/httpx deprecation warning.
- `mypy app`: passed, no issues in 28 source files.
- `pip check`: passed.
- Python compile check: passed.
- Alembic: single head `0005_device_recovery_hash`; offline SQL generation from `0001_initial` through head passed. This rendered SQL only; it did not connect to a database.
- OpenAPI: **28 paths / 50 schemas**, including device token recovery and rotation.
- `git diff --check`: passed.

### Phase 2 limitations and safety boundary

- No Supabase connection, catalog query, migration, SQL DDL/DML, or production/staging write was performed. `0005` is not applied anywhere by this work.
- Tests use fake sessions and FastAPI `TestClient`; no real PostgreSQL/PostGIS integration database was exercised.
- Clients must generate and securely store the recovery credential. Devices created before `0005` must enroll one while the current access token remains valid. Android integration is not part of this phase.
- The unauthenticated device-ID preclaim risk remains for separate review. Recovery credentials do not establish ownership of an installation UUID at initial registration; public device registration still needs gateway rate limiting and an explicit enrollment/attestation decision.
- Coordinate the rollout so older sync handlers are not still accepting writes while the new payload-binding behavior is being enabled. Existing legacy sync event rows remain unverified and conflict on replay.

Phase 2 is complete locally. Production database verification or changes, Android integration, and any deployment still require separate approval.

## 11. Phase 3 Supabase pre-migration reconciliation

The user supplied live findings of PostgreSQL 17.12, PostGIS 3.3.7, Alembic revision `0004_device_token_lifecycle`, RLS enabled on all 14 public tables with no policies, no direct table grants to `anon`/`authenticated`, `BYPASSRLS` on `postgres` and `service_role`, differing physical names for three ORM checks, and the expected `saved_places_check` soft-delete condition.

Read-only catalog queries through the configured workspace connection confirmed the version, extension, and revision. They also found RLS enabled and not forced on all 14 public tables, no policies, no effective table privileges for `anon` or `authenticated`, and `BYPASSRLS` for `postgres` and `service_role`. `current_user` and `session_user` were `postgres`; it owns all public tables and has broad table and DDL privileges. The same `CONTEXTROUTE_DATABASE_URL` setting is used by FastAPI and Alembic, with no separate migration-role setting in source.

The queried schema through 0004 matched the local ORM/migration expectation. The two columns introduced by pending 0005 were absent, all 33 indexes were valid/ready, the expected FK indexes existed, and `saved_places_check` was validated with the required tombstone condition. The three disputed check names and expressions matched ORM metadata on this connection, contradicting the supplied mismatch statement. Confirm that this connection targets the intended project before relying on the result. No check-name change or forward rename is indicated by the observed catalog.

See [PHASE3_SUPABASE_RECONCILIATION.md](PHASE3_SUPABASE_RECONCILIATION.md) for the PASS/FAIL/UNKNOWN/PENDING matrix, 0004/0005 lock and rollback analysis, role/RLS architecture proposal, and read-only findings. The [pre-migration checklist](supabase_pre_migration_checklist.md) records current results and remaining decisions.

**Status remains NO-GO / PENDING.** Migration readiness is blocked by the shared `postgres` runtime/migration identity, ownership/BYPASSRLS and excessive privileges, unresolved role/RLS architecture, and outstanding staging/deployment decisions. Only read-only catalog queries were run; no migration or database change was performed.
