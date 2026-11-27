# ContextRoute AI — Engineering Traceability Audit

**Audit date:** 2026-11-27  
**Repository:** `Tharunkumarpallapu21/New-context-Ai-App`  
**Working branch:** `codex/contextroute-ai-engineering`  
**Latest implementation commit audited:** `d9d2483b15ad2f1c0e875c97a806047774a35c66`  
**PR:** #2 — open, draft, base `main`  
**Main baseline:** `2f54bf659d07a20aaa1b380faca4c20ce80acf7b` (unchanged)

## 1. Requirements baseline and change control

The audit was reconciled against the project Library copies of PRD v1.0, Architecture v1.0, UI/UX Blueprint v1.0, 28-screen wireframes v1.0, UI Component Specification v1.0 and Development Roadmap v1.0 (approval baseline 2026-11-24). Those Library documents identify themselves as reconstructions from approved project-conversation decisions rather than verbatim archival exports.

Later explicit owner decisions take precedence where they supersede the earlier screen/navigation baseline:
- Primary navigation is **Home / Explore / Report**, not Home / Explore / Profile.
- Profile is entered from the Home search header.
- Splash, onboarding and authentication-first screens are excluded from the primary flow.
- The separate Travel Preferences screen is not in the main journey flow.
- Guest-first use remains available; login/OTP is not compulsory.
- No microphone, voice/audio controls or `RECORD_AUDIO` permission. The current Android manifest contains no `RECORD_AUDIO` permission.
- The map-first, clean white/blue Material 3 design remains the visual baseline.

The current task explicitly authorizes continuing all engineering phases without repeated approval. No merge, production deployment, paid API subscription, production secret or live database migration was performed.

## 2. Routing provider evaluation and selection

| Provider | Verified capability relevant to this project | Operational/cost consideration | Decision |
|---|---|---|---|
| OSRM | Actual road geometry, distance, duration, maneuvers and provider-returned alternatives; the configured profile is static and does not consume traveler/purpose/accessibility context or runtime toll/highway preferences | Open source; public demo infrastructure is shared and has no production SLA | Retained as the current default/fallback |
| Valhalla | Runtime costing profiles for auto, taxi, bus, truck, motor-scooter and pedestrian; pedestrian wheelchair, hill, step and lighting preferences; route maneuvers expose OSM toll/highway/rough flags | Open source and no hosted API key when self-hosted, but requires an approved always-on host and regional OSM graph/tile data | Selected as the preferred context-capable adapter; backend integration is wired, but no approved endpoint/tiles are configured |
| openrouteservice | Hosted directions and alternative-route features with avoid-feature options | Hosted API requires a server-side key and is quota-limited; self-hosting also requires graph infrastructure | Not selected; no hosted key/quota dependency approved |
| GraphHopper | Hosted routing and custom-model road-class weighting | Hosted API requires a key and its free tier has credit/usage limits; self-hosting requires graph infrastructure | Not selected for this deployment |

**Active configuration:** The existing Android `OsrmRoutingProvider` is the backend API adapter and calls `POST /api/v1/routing/routes`; the backend selects OSRM or Valhalla from server configuration. Backend routing defaults to OSRM. Valhalla is opt-in using `CONTEXTROUTE_ROUTING_PROVIDER=valhalla` and an HTTPS `CONTEXTROUTE_VALHALLA_BASE_URL`. Production configuration rejects a non-HTTPS Valhalla URL. No live Valhalla server was available, so provider integration was validated with request/response fixtures and tests, not a live-server smoke test. The Android adapter does not silently fall back to direct OSRM when the configured backend is unavailable, because doing so could ignore server-side costing preferences.

### Actual context behavior implemented

The Android route request now forwards validated preferences to the backend. When Valhalla is explicitly configured:

- Vehicle mapping selects the corresponding costing profile: car/SUV → `auto`; taxi → `taxi`; bus → `bus`; heavy vehicle → `truck`; two-wheeler → `motor_scooter`; walking → `pedestrian`. Auto-rickshaw currently maps to generic `auto`, not a dedicated three-wheeler profile. Truck dimensions use server defaults because the app does not collect actual height/width/weight.
- `avoid_highways` and `avoid_tolls` set Valhalla willingness preferences for auto, bus, taxi, truck and motor-scooter costing. These are **soft preferences**, not hard exclusions. The adapter does not use experimental server-side hard exclusions. Pedestrian costing does not receive these motor-vehicle controls. Regression tests cover the taxi profile as well as unsupported pedestrian selections.
- For walking, accessibility requests select Valhalla's wheelchair pedestrian costing type. Senior/mobility/pregnancy context applies `use_hills=0` and a mapped-step penalty. Night-travel purpose applies `use_lit=1`. These preferences depend on OSM elevation, step and lighting tags and do not guarantee step-free access, gradients, lighting or personal safety.
- Up to two alternates are requested, yielding at most three provider-returned routes. Fewer are accepted if the provider returns fewer. Geometry, distance, duration, maneuvers and toll/highway/rough maneuver flags are preserved.
- Android preserves Valhalla's provider-costing order rather than re-sorting it as fastest-first. Route explanations identify the provider-preferred route and surface OSM flags as unverified evidence; no fabricated numeric safety/AI score is generated.
- The Valhalla response does not expose the graph/tile update timestamp. The adapter discloses that underlying map-data freshness cannot be verified.

**Unsupported context is explicitly disclosed:** family/group/children composition, most journey purposes (including tourism/pilgrimage/commute), senior/pregnancy preferences for motorized travel, vehicle dimensions/low-clearance constraints, live traffic, verified closures/construction, verified road quality and route-wide facility availability do not currently influence route selection.

When OSRM is active, it remains a driving-profile provider. The backend now rejects a walking request with a clear unavailable response instead of returning a driving route. OSRM route order remains provider/ETA-led with only limited identified-highway-reference evidence; it is not described as full contextual ranking.

**Routing acceptance status:** PARTIALLY IMPLEMENTED — the adapter and supported context-to-costing behavior are implemented and regression-tested, but the context-capable provider is not activated against a deployed endpoint. The central context-aware routing requirement is not complete for production use.

## 3. Backend integration, security, caching and data

| Area | Current implementation and verification | Status / limitation |
|---|---|---|
| Android/backend route contract | Existing `OsrmRoutingProvider` sends typed origin/destination and all travel preference enums to `POST /api/v1/routing/routes`; response parsing preserves provider, profile, geometry, distance, duration, maneuvers, applied preferences and provider notes | Existing integration retained; bounded retry/cancellation and provider-response regression tests added; latest Android CI pending |
| Provider timeouts/retries | Backend OSRM/Valhalla clients use bounded timeouts and up to three transient retries. Existing Android backend route client uses 10 s connect, 15 s read, 10 s write and 20 s call timeouts; retries network failures and HTTP 429/5xx with bounded exponential backoff and cancels the OkHttp call when its coroutine is cancelled | Implemented; backend tests passed; Android retry test awaits CI result |
| Route caching | OSRM keys include normalized provider endpoint, six-decimal coordinates and alternatives. Valhalla keys include normalized endpoint, canonical route request and the complete canonical preference set. Cache hits are reflected in response metadata | Implemented and regression-tested; cache is short-lived and process-local, not distributed |
| Guest access/session recovery | Guest-first device identity and local persistence remain; token recovery path is retained | Existing tests pass; device reinstall/expiry recovery still needs physical/integration validation |
| Registration throttling | Registration and token-recovery POST endpoints share a per-client rate-limit bucket | Implemented and backend-tested; in-memory per process, not a distributed limiter |
| Sync event idempotency | Event ID is bound to payload identity; reuse with a different payload is rejected | Existing backend tests cover this behavior |
| Offline/local data | Local preferences, saved/recent data and hazard persistence remain; hazard retries use stable idempotency identifiers and explicit pending/submitted/failed states | Partially implemented; device/network interruption testing remains |
| Request validation | Pydantic request models validate coordinates, route preferences, vehicle/context enums and bounded alternative count | Implemented and tested |
| Migrations | Alembic graph has one head: `0006_provider_cache_entries` | Graph validation passed; no live database migration was applied |
| Production deployment | HTTPS is required for a configured production Valhalla URL; provider selection remains environment-configurable | No production Valhalla deployment, PostGIS database migration or deployment smoke test was performed |

Four PostgreSQL/PostGIS integration tests are skipped in CI because neither `TEST_DATABASE_URL` nor `DATABASE_URL` supplies a live PostgreSQL connection string. The skip reason in `backend/tests/integration/test_postgres_postgis.py` is explicit: live PostgreSQL/PostGIS connectivity is required. Therefore the CI migration result validates the migration graph, not a live database upgrade.

## 4. Feature-by-feature traceability matrix

| Requirement | Status | Evidence and remaining limitation |
|---|---|---|
| Native Android Kotlin, Compose, Material 3, API 31 | IMPLEMENTED AND TESTED | Android unit tests, lint and debug APK pass |
| Home / Explore / Report navigation and map-first white/blue baseline | IMPLEMENTED — PHYSICAL DEVICE VERIFICATION PENDING | Source/UI flow exists; verify real device layout, accessibility and approved navigation |
| Guest-first local persistence; no compulsory login/OTP | IMPLEMENTED IN CODE; DEVICE VERIFICATION PENDING | Local stores and guest recovery code/tests exist; clean-install, expiry and reinstall scenarios need device testing |
| OSRM route geometry, distance, ETA, maneuvers and provider alternatives | IMPLEMENTED AND TESTED | Provider response parsing and alternative handling tested; no live provider smoke test in CI |
| Context-aware routing with supported Valhalla inputs | PARTIALLY IMPLEMENTED — EXTERNAL ENDPOINT BLOCKER | Android is now wired to the backend-selected provider. Valhalla applies vehicle costing, motorized toll/highway soft preferences (including taxi), and pedestrian wheelchair/hill/step/night-lighting inputs where supported. No approved Valhalla endpoint/OSM tiles are configured; family/group and most journey-purpose contexts remain unsupported |
| Live traffic, verified closures, construction, verified road quality/lighting | BLOCKED — EXTERNAL DATA DEPENDENCY | No configured live/authoritative source; OSM flags are not treated as verification |
| Route-wide hazard intelligence | PARTIALLY IMPLEMENTED | Local persistence, freshness filtering and idempotent sync exist; no authoritative route-wide coverage feed; endpoint/local reports are not complete route coverage |
| Hazard photo upload | BLOCKED / NOT IMPLEMENTED | No secure backend photo-storage contract; do not represent local photo selection as a submitted server photo |
| MapLibre vector map and route visualization | IMPLEMENTED IN CODE — PHYSICAL DEVICE VERIFICATION PENDING | Shared map/route UI exists; gesture smoothness, attribution, GPS and lifecycle behavior require device checks |
| Turn-by-turn navigation, off-route/rerouting, GPS/network/lifecycle recovery | PARTIALLY IMPLEMENTED — PHYSICAL DEVICE VERIFICATION PENDING | Source state/route instructions exist; no real-world route or physical lifecycle validation was executed |
| Full offline maps/offline routing | NOT IMPLEMENTED | Cached/local data does not constitute offline map tiles or offline route computation |
| Explore | PARTIALLY IMPLEMENTED | Local destination catalogue remains clearly labelled demo content; no complete live provider-backed catalogue or destination-image provenance pipeline |
| Nearby | BLOCKED — EXTERNAL PROVIDER/DATA DEPENDENCY | Returns an honest empty state when no location-aware provider/catalogue is available; no synthetic nearby facilities |
| Emergency | PARTIALLY IMPLEMENTED | Dialer/configured-contact actions exist; no verified populated facility directory and no dispatch integration |
| Accessibility | PARTIALLY IMPLEMENTED — PHYSICAL DEVICE VERIFICATION PENDING | Material 3 semantics exist; TalkBack, font scaling, contrast and touch-target audit not completed on devices |
| CI and debug build | PARTIALLY VERIFIED | Run #270 on the current code commit has backend tests and migration graph passing; Android unit tests are still running and lint/APK/artifact have not yet completed |

## 5. Latest CI evidence

**GitHub Actions run #270:** [run details](https://github.com/Tharunkumarpallapu21/New-context-Ai-App/actions/runs/46020284596)  
**Code head:** `d9d2483b15ad2f1c0e875c97a806047774a35c66`

| Check | Result | Qualification |
|---|---|---|
| Python source compilation | PASS | `python -m compileall -q app migrations tests` |
| Backend pytest | PASS | Four live PostgreSQL/PostGIS integration tests skipped because CI has no database URL |
| Alembic migration graph | PASS | Single head `0006_provider_cache_entries` |
| Android unit tests | IN PROGRESS | Current run includes new backend retry and Valhalla pedestrian-context regression tests; do not treat as passed until the job completes |
| Android lint | PENDING | Runs after unit tests |
| Debug APK assembly | PENDING | Runs after lint |
| APK artifact upload | PENDING | No artifact is available from this run yet |

The previous successful run #235 was on an older commit and its APK must not be represented as the artifact for the current implementation. The latest code commit adds bounded retry/cancellation handling to the existing Android backend routing client plus backend-response and Valhalla pedestrian-context regression tests; await run #270 before claiming those Android tests passed. CI validates the migration graph, not a live PostgreSQL/PostGIS upgrade.

## 6. Physical-device acceptance checklist

- Install the latest debug APK on API 31 and a current Android release; verify cold start, guest use and app update behavior.
- Grant, deny and revoke foreground location permission; test approximate location, GPS disabled, GPS timeout and manual origin/destination fallback.
- Exercise pinch zoom, double-tap zoom, pan, recenter, map-tap selection, route framing and alternative-route visibility on low- and mid-range devices.
- Validate route geometry, maneuvers, ETA and off-route behavior against real Indian city and rural routes using a configured provider; record provider, time and discrepancies.
- Interrupt GPS during navigation, restore it, background/foreground the app, lock/unlock, rotate/recreate the activity and verify truthful position/progress recovery.
- Disconnect/reconnect mobile data during route fetch, map-tile loading and hazard submission; verify timeout, stale, pending-sync and retry states.
- Verify route cache reuse/invalidation after changing origin, destination, provider endpoint, vehicle, purpose and route preferences.
- Verify emergency dialer and configured-contact intents; confirm no screen implies dispatch or a control-room response.
- Check TalkBack, large-font/text scaling, contrast, 48dp touch targets and focus order on actual devices.
- Check OSM/map attribution, tile-provider terms and rate limits in the built app.
- Validate Explore images and facility source/freshness before enabling any live catalogue.
- Test report creation, pending-sync, submitted and failed states, duplicate retry protection and behavior when photo upload is unavailable.

## 7. External dependencies and blockers

1. **Valhalla deployment:** an approved HTTPS endpoint and regional OSM graph/tile dataset with an update process and adequate always-on compute. Required backend variables: `CONTEXTROUTE_ROUTING_PROVIDER=valhalla` and `CONTEXTROUTE_VALHALLA_BASE_URL=https://<approved-host>`. No API key is required for a self-hosted Valhalla server, but hosting and tile generation are not free by default.
2. **Live/verified road evidence:** traffic, closures, construction, road quality, lighting, gradients and verified hazards need authoritative/provider feeds with provenance, coverage and freshness contracts.
3. **Nearby/Emergency catalogue:** a maintained, geographically populated and source-attributed facility dataset, including verified emergency contacts.
4. **Production database:** a reachable PostgreSQL/PostGIS database and an approved migration window to apply and verify migrations; CI currently checks only the migration graph.
5. **Secure photo storage:** a backend upload/storage contract, access control, size/type validation, retention and sync semantics.
6. **Physical devices:** GPS, lifecycle, navigation, accessibility, map performance and real-world route validation cannot be established by repository CI.

## 8. Acceptance decision

**PARTIALLY COMPLETE — NOT ACCEPTANCE-READY OR RELEASE-READY.**

The existing application is materially improved, and backend tests plus migration-graph validation pass on the current code. Android unit tests, lint and debug APK assembly are not yet verified on the latest code head, and no current-head APK artifact is confirmed. The existing backend routing client now has bounded retry/cancellation handling, while Valhalla supports a tested subset of contextual costing inputs. However, the active deployment remains OSRM; the context-capable Valhalla endpoint is not configured, and several core product requirements still depend on external datasets/catalogues or physical-device validation. Nearby/Emergency catalogues, live traffic/closures, route-wide hazard coverage, complete Explore data, secure photo upload and production database/deployment validation remain incomplete.

Keep PR #2 open and draft. Do not merge or claim production readiness until the blockers above are resolved or explicitly accepted by the project owner.
## 9. Routing integration changes after audit baseline

- `a08fa418` / `55583c03`: backend Valhalla now applies `use_highways=0` and `use_tolls=0` for the taxi costing profile; regression test asserts both are sent and treated as soft preferences.
- `def8aa36`, `a9c01cf0`, `83ad0068`: Android Valhalla ranking preserves provider order only when the selected inputs were actually applied; pedestrian purpose/traveler/assistance explanations distinguish applied inputs from unsupported preferences.
- `b273c3e6`: hardened the existing Android backend routing client with bounded retry/timeout/cancellation handling. `6ff7fb22`: its route-ranking explanations now distinguish applied pedestrian context from unsupported context. `95196a91` and `d9d2483b`: added backend retry/response parsing and pedestrian-context regression tests. The existing Android-to-backend route contract remains in place; no duplicate route-provider adapter is retained.
- The active deployment remains OSRM until an approved Valhalla endpoint and OSM graph/tile deployment are supplied. Do not describe production route recommendations as fully context-aware while that provider dependency remains unresolved.
