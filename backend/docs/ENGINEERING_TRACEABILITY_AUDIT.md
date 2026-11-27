> **Supersession notice (2026-11-28):** The historical audit below predates the current Valhalla-only routing migration. Current branch behavior is Valhalla-only, with no OSRM provider or fallback in the active backend route path. The API contract, deployment constraints and graph coverage decision are documented in [API_CONTRACT_CURRENT.md](API_CONTRACT_CURRENT.md) and [VALHALLA_DEPLOYMENT_AND_CAPACITY.md](VALHALLA_DEPLOYMENT_AND_CAPACITY.md). The live Valhalla host and graph remain unprovisioned.

# ContextRoute AI — Engineering Traceability Audit

**Audit date:** 2026-11-27  
**Repository:** `Tharunkumarpallapu21/New-context-Ai-App`  
**Working branch:** `codex/contextroute-ai-engineering`  
**Audited implementation head before this documentation update:** `f28daeb7da09eb181ef39ab5e24e55be87c6ec33`  
**PR:** #2 — open, draft, base `main`  
**Main baseline:** `2f54bf659d07a20aaa1b380faca4c20ce80acf7b` (unchanged)

## 1. Executive acceptance assessment

**Overall: PARTIALLY IMPLEMENTED — NOT PRODUCTION-ACCEPTANCE READY.**

Phase 2 adds a reproducible self-hosted Valhalla deployment path, provider readiness probing, explicit OSRM fallback semantics, a runtime-schema compatibility migration, real PostgreSQL/PostGIS CI, and SRID-correct spatial hazard matching. These changes improve deployability and remove previously hidden database/spatial defects.

They do **not** establish a live Valhalla deployment, live traffic, authoritative road/hazard data, a populated verified facilities catalogue, secure photo storage, production database hosting, or physical-device acceptance. The current branch has no configured Valhalla host or graph tiles. No endpoint health test against a deployed Valhalla server has been run.

The latest workflow for the audited code head is **run #347** (GitHub run ID `46033904985`). The backend/PostgreSQL/PostGIS job passed, including migration upgrade and live integration tests. The Android job is still in progress at the time of this audit; Android unit tests have not yet reported completion, and lint/APK assembly/artifact upload remain pending. Do not treat the older APK below as a build of this branch head.

## 2. Routing provider architecture and deployment

### Existing architecture

- Android's existing `OsrmRoutingProvider` remains the single backend route client. It sends route requests to `POST /api/v1/routing/routes`; the Valhalla host is not embedded in Android configuration.
- The backend provider factory selects OSRM by default or Valhalla when `CONTEXTROUTE_ROUTING_PROVIDER=valhalla`.
- Valhalla request construction is in `backend/app/services/valhalla.py`; OSRM remains in `backend/app/services/osrm.py`.
- The route response exposes the actual provider, costing profile, provider-applied preferences and provider notes.
- Valhalla requests preserve up to three provider-returned routes (main route plus at most two alternatives).

### Why Valhalla was not operational

The repository previously contained the adapter and request-construction tests but no deployed Valhalla service, no regional OSM graph/tile data, no health-checked endpoint, and no approved HTTPS host. The backend consequently defaulted to OSRM.

### Deployment assets added

- `backend/valhalla/docker-compose.yml`: official Valhalla scripted Docker image, persistent graph volume, loopback-only port binding, configurable CPU/RAM limits, controlled server thread count and restart policy.
- `backend/valhalla/.env.example`: regional OSM PBF URL, image, port, thread, CPU and memory settings.
- `backend/valhalla/deploy.sh`: validates configuration, starts the service, polls `GET /status`, then runs a real Bangalore-to-Chennai auto route smoke test. It fails if the graph cannot produce a trip.
- `backend/valhalla/README.md`: first deployment, HTTPS reverse proxy, resource planning, graph update, health, teardown and fallback instructions.

The sample Geofabrik Southern Zone extract is approximately 535 MB in the current listing. This is a regional pilot input, not full-India coverage. Start with the regional graph and measure the generated tile footprint and peak build memory on the actual host. The documented 4 vCPU / 12 GiB RAM is a capacity-planning starting point, not a guarantee. Production should pin a tested image tag or digest instead of using `latest`.

**Required backend configuration after a real endpoint exists:**

```dotenv
CONTEXTROUTE_ROUTING_PROVIDER=valhalla
CONTEXTROUTE_VALHALLA_BASE_URL=https://<your-real-host>
CONTEXTROUTE_ROUTING_FALLBACK_TO_OSRM=true
```

The service is intentionally bound to localhost; an HTTPS reverse proxy and appropriate access/rate controls must be configured on the host. No host, graph, TLS proxy or external deployment was provisioned from this repository environment.

### Provider capability matrix

| Capability | OSRM active provider | Valhalla adapter |
|---|---|---|
| Road geometry, distance, ETA, maneuvers | Yes; static estimates | Yes |
| Alternatives | Provider-returned alternatives; up to three retained | Requests up to two alternates; up to three routes total if returned |
| Car profile | Driving | `auto` |
| Taxi / bus / truck / motor-scooter costing | Not distinct; no ContextRoute preference costing | Adapter maps to corresponding Valhalla costing profile |
| Pedestrian routing | Not supported by configured driving endpoint | `pedestrian` |
| Wheelchair pedestrian costing | No | Supported costing request; not an accessibility certification |
| Highway/toll preferences | Not applied | Soft costing preferences for supported motorized profiles; not hard exclusions |
| Night lighting | Not applied | `use_lit` for pedestrian night travel where OSM tags exist |
| Hill / mapped-step preference | Not applied | Pedestrian soft costing controls where mapped attributes exist |
| Live traffic | No | No live traffic feed configured |
| Verified road closures / surface quality / clearance | No | No verified dataset configured |

### Fallback and readiness behavior

- Added `GET /api/v1/routing/provider-health`. When Valhalla is selected, it makes a bounded request to the configured `/status` endpoint and reports configuration/readiness metadata without exposing the host.
- Added `CONTEXTROUTE_ROUTING_FALLBACK_TO_OSRM` (default true).
- If Valhalla is unavailable, fallback is allowed only for the generic car profile. The response identifies `OSRM` as the actual provider and adds explicit notes that Valhalla costing and requested preferences were not applied.
- No fallback is attempted for walking, taxi, bus, truck, two-wheelers, or a genuine Valhalla no-route result. This avoids returning a driving route or misrepresenting a preference as applied. When OSRM is selected directly, non-car profiles are rejected and unsupported user preferences receive explicit response notes.
- OSRM fallback does not make the route context-aware. If the OSRM endpoint is also unavailable, the API returns an unavailable response.

**Routing acceptance:** PARTIALLY IMPLEMENTED. The adapter and fallback semantics are automated-testable; production context-aware routing remains blocked on a real Valhalla deployment and live smoke tests for every supported profile.

## 3. Context recommendation and ranking

The current implementation is provider-context-aware only for the Valhalla inputs listed above. It is not a fully weighted AI ranking model.

- Valhalla provider ordering is preserved when supported costing preferences are applied; ContextRoute does not overwrite that order with fastest-first sorting.
- OSRM remains ETA/provider-order-led and does not apply toll/highway/accessibility/purpose/traveler preferences. Its route response now explicitly lists unsupported preferences and context as not applied. The backend rejects non-car profiles on OSRM rather than returning a generic car route for bus/taxi/truck/two-wheeler/walking.
- No fabricated AI score, safety percentage or route-wide safety guarantee is generated.
- Family/group/children composition, most journey purposes, motorized senior/pregnancy assistance, low-clearance dimensions, live traffic, road quality and verified closures do not currently affect route selection.
- Wheelchair costing, lighting and hill/step controls are soft provider costs dependent on mapped OSM attributes. Missing OSM tags are not evidence of accessibility or safety.
- Provider notes disclose unsupported inputs. Journey purpose and traveler composition are not claimed as applied when they are only recorded.

**Ranking status:** PARTIALLY IMPLEMENTED — supported Valhalla provider costs and deterministic provider order are tested; the complete user-context rule engine and evidence-aware route ranking are not implemented.

## 4. Road evidence and hazard intelligence

### Implemented

- Existing guest hazard submission, idempotency and status persistence remain.
- PostGIS geometry input now uses explicit SRID 4326 geography points.
- Nearby hazard queries use geography point distance.
- Route association now uses PostGIS `ST_DWithin` between a hazard geography point and the actual route LineString, with a metre-based threshold; SQLite unit-test fallback remains Haversine-based.
- Integration coverage was added for PostGIS nearby-radius and route-segment matching.

### Limitations

- Current community hazard status is not equivalent to independently verified evidence. Results must remain labelled as community-reported.
- No independent verification/moderation workflow, route-wide coverage guarantee, verified road-closure feed, pothole sensor feed, construction feed, lighting dataset or live traffic provider is configured.
- Expiry/freshness enforcement across every hazard query and route evidence provenance is not complete.
- Offline event states and idempotency exist, but end-to-end real device/network interruption and retry behavior still needs device/integration validation.
- Secure server-side photo storage is not implemented; a local photo selection is not a server-uploaded report.

**Hazard status:** PARTIALLY IMPLEMENTED — spatial matching and PostGIS query behavior are implemented; authoritative verification, freshness/expiry policy, route-wide evidence coverage and secure media storage remain incomplete.

## 5. Real-data source inventory

| Source | Intended use | Current status |
|---|---|---|
| OpenStreetMap via Geofabrik regional PBF | Road graph for self-hosted Valhalla; map attributes used by routing | Deployment recipe only; no graph deployed. OSM tags may be incomplete and require ODbL attribution |
| OSRM route endpoint | Static driving route geometry/ETA/alternatives | Existing backend provider; shared public demo endpoints have no production SLA |
| Community hazard submissions | User-reported road observations | Persisted and spatially associated; not independently verified and not a complete route-wide evidence source |
| Live traffic | Congestion and traffic-aware ETA | No operational source configured |
| Authoritative closures/construction/road quality/clearance/lighting | Route restrictions and evidence | No dependable source configured |
| Nearby places / Explore | Destination and nearby discovery | Explore still contains labelled local demo content; no complete live catalogue/image provenance pipeline |
| Emergency facilities | Hospitals, police and fire stations | Database query architecture exists, but no verified populated facility catalogue is established; empty results must remain honest |

No fabricated live traffic, hazards, closures, facilities, destination images or safety ratings are permitted.

## 6. Backend and database verification

### Changes

- Added Alembic revision `0007_runtime_model_compatibility`. The previous migration history described a legacy `app.db.models` schema while active repositories use `app.models.*` tables. The forward migration preserves legacy columns/data and adds the guest-session, saved-place, preference, hazard, recent-search, offline-sync, destination, nearby-place and emergency-facility columns/tables required by the active runtime ORM.
- Added PostGIS geography columns and spatial indexes for active hazard/destination/nearby/facility geometry.
- CI now provisions a temporary `postgis/postgis:16-3.4` service, sets `TEST_DATABASE_URL` and `CONTEXTROUTE_DATABASE_URL`, runs `alembic upgrade head`, then runs the backend suite. The four integration tests are no longer intentionally skipped in this CI job.
- Fixed the PostGIS version test to use `PostGIS_Full_Version()`; `PostGIS_Version()` legitimately returns a value such as `3.4 USE_GEOS=1...` without the word POSTGIS.
- Fixed spatial queries to use SRID-aware geography inputs rather than passing geometry/text values into geography distance functions.

### Verification qualification

An earlier live-PostGIS run successfully applied migrations through revision 0007 but exposed test/schema issues: the old geometry type, an incorrect PostGIS version assertion, and a stale migration-head assertion. Those were corrected in later commits. The latest run for the final corrected head is still pending at this audit snapshot; therefore the corrected migration plus all live PostGIS tests are **not yet marked passed**.

Production PostgreSQL/PostGIS hosting, backups, connection pooling, migration execution against the production database, and monitoring remain external deployment work. The CI database is ephemeral and is not production infrastructure.

## 7. Android navigation and usability

The native Kotlin/Compose/Material 3 application and existing backend route client were preserved. No Android direct Valhalla endpoint was added.

| Area | Status | Remaining verification |
|---|---|---|
| Home / Explore / Report and map-first white/blue UI | IMPLEMENTED IN CODE — DEVICE TESTING REQUIRED | Real-device visual/layout verification |
| Guest-first / no compulsory login or OTP | IMPLEMENTED IN CODE — DEVICE TESTING REQUIRED | Clean install, token expiry/recovery, reinstall |
| MapLibre gestures, recentering, GPS/manual origin, map-tap destination | IMPLEMENTED IN CODE — DEVICE TESTING REQUIRED | Pinch/double-tap/pan smoothness, permission denial, stale GPS |
| Route preview and alternatives | IMPLEMENTED IN CODE — DEVICE TESTING REQUIRED | Live route checks with backend and all supported profiles |
| Turn instructions, progress, off-route and rerouting | PARTIALLY IMPLEMENTED — DEVICE TESTING REQUIRED | Physical route, background/foreground and interruption testing |
| Offline maps and offline routing | NOT IMPLEMENTED | Local cache is not offline map tiles or offline route computation |
| TalkBack, large fonts, touch targets and contrast | PARTIALLY IMPLEMENTED — DEVICE TESTING REQUIRED | Accessibility audit on supported devices |
| Microphone / audio controls | EXCLUDED BY REQUIREMENT | No `RECORD_AUDIO` permission |

No physical device or real-world navigation validation was available in this repository execution.

## 8. Automated QA and CI

### Latest code-head workflow at audit time

- Run #347 — [GitHub Actions](https://github.com/Tharunkumarpallapu21/New-context-Ai-App/actions/runs/46033904985)
- Audited code head: `7641014bad6fff59cc15aa2b412c41cc4ac30e38`
- Backend/PostGIS job: success. Android unit-test job: in progress at the audit snapshot. Android lint, APK assembly and artifact upload: pending.

Required checks in the workflow:
1. Python compilation.
2. Alembic head validation.
3. Temporary PostgreSQL/PostGIS `alembic upgrade head`.
4. Backend pytest, including live PostGIS integration tests.
5. Android unit tests.
6. Android lint.
7. Debug APK assembly and artifact upload.

Earlier run #321 applied the migration chain but backend tests failed on the then-current PostGIS test/schema defects; those defects were corrected after that run. Do not report run #321 as passing.

### Last verified APK before Phase 2 changes

- Older successful run #289: [GitHub Actions](https://github.com/Tharunkumarpallapu21/New-context-Ai-App/actions/runs/46020846563)
- Artifact ID: `15208766856`
- [Download older debug APK artifact](https://github.com/Tharunkumarpallapu21/New-context-Ai-App/actions/runs/46020846563/artifacts/15208766856)
- Size: 35,859,283 bytes
- SHA-256: `7cde85e67bb6b8c7c60add050468d79b35790c80f190df6dca3585c7aedb61d6`

This artifact was built from `d54b58ad`, before the Phase 2 changes. It is **not** the current branch APK.

## 9. External dependencies and blockers

1. Provision an always-on Linux host/VM with Docker, persistent disk and adequate RAM/CPU for the selected regional Valhalla graph.
2. Choose and record the actual OSM extract region, download timestamp, checksum, tile build version and tested Valhalla image digest.
3. Configure HTTPS reverse proxy and a real public backend-to-Valhalla URL; set the two required backend provider variables. Run the deployment script and profile-specific smoke tests.
4. Configure production PostgreSQL/PostGIS hosting, secrets, backups, connection limits, TLS and migration deployment.
5. Select dependable Indian live traffic and authoritative road-closure/condition sources if those features are required. No free reliable source has been wired or verified.
6. Populate Explore/Nearby/Emergency only from a licensed, provenance-aware, location-aware provider or a reviewed data import. Do not seed fabricated facilities.
7. Implement secure server-side photo storage and retention controls if photo upload is required.
8. Execute the physical-device checklist below.

## 10. Physical-device acceptance checklist

- Install current-head APK on API 31 and a current Android release.
- Verify cold start, guest flow, token expiry/recovery and app reinstall behavior.
- Test map load, attribution, pinch zoom, double-tap zoom, pan, recenter and map-tap destination.
- Test GPS disabled, denied, approximate, stale and interrupted network conditions.
- Test route preview and each vehicle/pedestrian profile against the deployed provider.
- Toggle toll/highway, wheelchair, night-lighting and hill/step preferences; confirm the actual backend provider and applied-preference response.
- Confirm OSRM fallback shows explicit limitations and never returns a driving route for walking.
- Test navigation foreground/background transitions, screen lock, off-route detection, rerouting and process recreation.
- Test offline hazard submission, pending sync, retry, idempotency and failed submission.
- Audit TalkBack order, labels, focus, 200% font scaling, contrast and minimum touch targets.
- Confirm no microphone permission, voice/audio controls, or compulsory authentication.

## 11. Phase 2 implementation commits

The following 29 commits were added after the previously audited head `d54b58ad34206aea4379d08b3ae5b5293ca367dc`:

- `bb07917ba67534dd520cd301194f6f6f362a02cb`
- `2ecca5c1bc85ced9a7a0e96d8aeda253fe4032ae`
- `a907b98863543569f10ec5fd6399e967770ba2df`
- `16f479cffb7706f822a236aad920668677d7b714`
- `14a593c35f147ec431256fa79d79626c44d271e7`
- `d6f46696b65dfb5bed057f41f5ff7b728b303a62`
- `a03bf78dd6e130f33bcd48f5c32ff851e44cf249`
- `d74d321392683fba8440e786bb7f5e6b24377223`
- `7445a60d5c23db076fde658aafcf0f2bbd968fb4`
- `d7bd7d61da4fbf502b03e79d9316f776f66a0434`
- `d78a78c75ff1f07a126b5e26d1ff1f50feb7ad40`
- `4593ea742f72457e4a3d913929ac5b85ad5a26d5`
- `58c5b82732d48833307fe9d454664a64a3aeff12`
- `3534b4244759438a21864d941aaefef65a24601c`
- `ed6a1204cd79149bfd4860ec0a821a8a0753254a`
- `2227c4bbd60ce2d3e2d743df52266c92bf83a064`
- `a657988e43264ffa16f51946f281556622a2c300`
- `90bbe31e250d6aee58a2d691da89a243f99ebd99`
- `b2e2b4fe9ee44a4a608795ac10c38fc0630eb319`
- `36903927a36c247aad5b3a05cedf2d7705dd42fa`
- `aee75bc6b5d7c2c990439fef8ec8fae4ada4de32`
- `e4ca74fc7cad119e885c4a9205b5dc291fb15c8d`
- `6322e5b8836b98b3aaff9f2f94bb36fd95dbcfd7`
- `e53829339b3997959df303fa0a4e81eaedb9fa55`
- `a2e9821f6263f53665881914f6a7707ba5aa7b5c`
- `64b658c5dfd26336a711b60b05467792c50ff266`
- `5ab6c2386bca38661ebd8613e82fa27216977db8`
- `f359f0b7b5612b50213b542840c0c7e2a235c4d6`
- `4610c5bb2605541ae679d43b49006537faacc5ae`
- `e736a4fdae8068f35c1401fc3dc2267d02145fad`
- `a3f1924479642d2e77c89eacc5f1f3b108fa7e64`
- `7641014bad6fff59cc15aa2b412c41cc4ac30e38`

## 12. Final status

- **Branch:** `codex/contextroute-ai-engineering`
- **Audited code head:** `7641014bad6fff59cc15aa2b412c41cc4ac30e38`
- **PR #2:** remains open and draft; base `main`; no merge.
- **Main:** unchanged.
- **Valhalla endpoint:** not deployed; no live endpoint health evidence.
- **Current-head CI/APK:** run #347 backend/PostGIS passed; Android unit tests still in progress at audit time; no current-head APK SHA/size is available yet.
- **Last verified APK:** run #289 artifact above; stale relative to Phase 2.
- **Acceptance:** not complete. Production routing requires a deployed Valhalla graph/HTTPS host and live profile tests; database corrections require latest PostGIS CI pass; external real-data sources and physical-device validation remain blockers.


## 13. Phase 3 execution update — 2026-11-27

**Implementation snapshot:** `1c8af7992769d00014d4f47bd6189a3852c02cf8` (the following audit-only documentation commit is subsequent to this snapshot).

### Repository-side changes made

- `backend/valhalla/deploy.sh` now delegates to a separately testable `backend/valhalla/smoke_test.py`.
- The smoke runner polls `/status`, refuses an explicit `has_tiles=false`, and performs real route requests for Bengaluru–Chennai, Hyderabad–Bengaluru and Kochi–Chennai. Each route must return valid positive distance/ETA and non-empty geometry. The script reports the actual alternative count and does not require three alternatives.
- Added `backend/tests/test_valhalla_deployment.py` for readiness retry, missing-tile rejection, three-corridor request generation, metrics and geometry validation.
- CI now compiles `valhalla/` Python sources and runs `bash -n valhalla/deploy.sh`.
- Added `backend/app/services/route_evidence.py`. The routing endpoint now matches each actual provider-returned LineString against community hazard records using PostGIS `ST_DWithin` with a 500 m corridor. It filters by community provenance, active moderation states, configured freshness window and expiry.
- Route evidence is annotation-only. It separates platform-verified reports from pending/unverified submissions, explicitly disclaims official road-authority confirmation, and does not change route order or produce a safety score. If the evidence query fails, the route remains available and the evidence-unavailable state is disclosed.
- Added a live PostgreSQL/PostGIS integration test proving that a fresh verified report on the route is counted while expired and stale reports are excluded.

### Geofabrik source verification

On 2026-11-27, the official Geofabrik Southern Zone page listed `southern-zone-latest.osm.pbf` as available at approximately 535 MB. The page publishes the region extent polygon and ODbL 1.0 attribution. The three smoke-test city coordinates are within the Southern Zone region extent; the actual route corridors and road connectivity still require the live graph smoke tests after deployment. The India-wide extract was approximately 1.6 GB. PBF download size is not generated graph storage size.

- Southern Zone: https://download.geofabrik.de/asia/india/southern-zone/
- Region polygon: https://download.geofabrik.de/asia/india/southern-zone/southern-zone.poly
- ODbL 1.0: https://opendatacommons.org/licenses/odbl/1-0/

### Current verification state

- Run #349 passed on earlier commit `5d6ce90620aee29ade545f77ef908f91adc363dd`, including Android tests/lint/APK and backend/PostGIS checks. Its APK is not a build of the Phase 3 implementation.
- The Phase 3 workflow associated with the latest implementation head was queued at the time of this update. It must complete successfully before the new smoke-runner and route-evidence code can be marked verified.
- A prior backend CI job from run #352 remained in progress without reporting steps; newer runs were queued/cancelled by branch concurrency. This is a CI execution blockage, not a passing test result. Recheck GitHub Actions after the older job terminates.

### Updated Phase 3 acceptance matrix

| Requirement | Status |
|---|---|
| Regional extract availability, current size, published extent and ODbL checked | IMPLEMENTED AND VERIFIED (source metadata only) |
| Multi-corridor live Valhalla smoke runner and deterministic tests | IMPLEMENTED BUT NOT LIVE-VERIFIED |
| Real Valhalla endpoint, graph tiles and route responses | BLOCKED BY EXTERNAL DEPENDENCY |
| Supported Valhalla costing preferences and vehicle profiles | IMPLEMENTED BUT NOT LIVE-VERIFIED |
| OSRM fallback and unsupported-preference disclosure | IMPLEMENTED AND VERIFIED by existing automated tests on earlier passing CI |
| Route-wide PostGIS community hazard matching, freshness and expiry filters | IMPLEMENTED BUT NOT LIVE-VERIFIED pending the new CI run |
| Verified versus pending community report distinction | IMPLEMENTED BUT NOT LIVE-VERIFIED pending the new CI run |
| Authoritative live traffic, road closures, road quality and lighting sources | NOT IMPLEMENTED |
| Production host, TLS, persistent graph volume and external backend configuration | BLOCKED BY EXTERNAL DEPENDENCY |
| Physical-device navigation, offline interruption/retry and accessibility validation | NOT IMPLEMENTED / DEVICE VALIDATION REQUIRED |

**Do not mark Phase 3 complete.** The new code still needs successful current-head CI, a reachable Valhalla deployment, actual live routes, fresh APK generation from a verified Phase 3 commit, and physical-device acceptance.


### Follow-up deployment reproducibility correction

After the implementation snapshot above, the deployment review found and corrected an invalid sample Geofabrik PBF URL in `.env.example`. The configured path now matches the official Southern Zone file path:
`https://download.geofabrik.de/asia/india/southern-zone/southern-zone-latest.osm.pbf`.

The example image is now pinned to the published upstream multi-architecture `valhalla-scripted:3.9.3` manifest digest (`sha256:d438516425e785442562852d2f38d048478b6895bb15850491b81332f85bc4be`) instead of `latest`. This pin is source-verified, not yet tested by a live graph build. `VALHALLA_STARTUP_TIMEOUT_SECONDS` is also documented and configurable.


## Phase 3 Android CI verification — 2026-11-27

- Current PR head at verification: `4838250ac74714dd1e7e0407601ae0f596eb7c8b`.
- GitHub Actions run #369 (`46038954444`) completed successfully on that exact head. Android unit tests, Android lint, debug APK assembly, APK artifact upload, Python compilation, deployment Bash syntax, Alembic graph validation, PostgreSQL 16/PostGIS migration upgrade and backend/PostGIS tests all passed.
- Uploaded artifact: `contextroute-debug-apk`, artifact ID `15219508800`, associated workflow run head SHA `4838250ac74714dd1e7e0407601ae0f596eb7c8b`.
- APK file size: 113,386,680 bytes. APK SHA-256: `36553f31b3814b21e87b3c2ae8beb9caa631db4fe36f37d8d910c65edcf27be5`.
- Artifact ZIP size: 35,859,280 bytes. Artifact ZIP SHA-256: `114507e6641a9a43417d4f625a161ca21a08d71d28a7cea2650240dce0d278ad`.
- Both checksums were calculated from the downloaded GitHub artifact and extracted APK. Artifact expires 2026-12-11; retain a separate release copy if required.
- This is CI verification only. No physical Android device installation, live GPS, background navigation, or real-world route acceptance has been performed in this workflow.

## Phase 3 remaining acceptance gates

- Valhalla regional graph deployment and live route smoke tests remain blocked until a suitable always-on Linux host with Docker, persistent storage, public HTTPS reverse proxy and operational access is provisioned. Do not build the graph on the user's Windows 11 / 16 GB laptop.
- OSRM remains the default backend routing provider. If Valhalla is enabled but unavailable, backend health reports it as unhealthy; configured fallback is limited to generic car routing and the response identifies OSRM plus provider notes explaining that Valhalla preferences were not applied. Other costing profiles must fail explicitly rather than silently switching to car.
- Android's optional direct Valhalla provider returns a typed `RoutingResult.Unavailable` when no endpoint is configured, on HTTP errors, invalid responses or connection failure. The normal Android route provider continues to call the ContextRoute backend API; the direct Valhalla provider must not be mistaken for an operational deployed endpoint.
- No production-ready claim is permitted until live provider and physical-device acceptance gates pass.

---

## Current implementation and acceptance addendum — 2026-11-28

This addendum supersedes the earlier OSRM-default and OSRM-fallback descriptions above. Those sections describe a historical architecture and are not the current routing contract.

### Current routing contract

- Backend configuration registers Valhalla as the only allowed routing provider.
- POST /api/v1/routing/routes calls the Valhalla service directly. A missing or unreachable Valhalla endpoint produces a recoverable provider error; there is no OSRM or public-demo fallback.
- Android calls the ContextRoute backend. It does not receive the Valhalla host or bearer token.
- Valhalla requests can ask for up to two alternatives. The API retains only valid provider-returned trips and never synthesizes alternatives.
- Route-cache identity includes provider endpoint, graph version, canonical Valhalla request and canonical travel-context inputs. Force refresh bypasses cache reads.
- Android deterministic ranking preserves Valhalla provider order when supported costing preferences are applied; otherwise it uses available route metadata. Unsupported purpose, traveler, accessibility, traffic, road-quality and clearance requirements are disclosed. No numerical safety score or live traffic claim is generated.

### Deployment and map coverage

- The repository contains pinned Valhalla deployment assets, a persistent Docker volume definition, loopback-only listener binding, authenticated reverse-proxy pattern, readiness checks and three real corridor smoke tests.
- No user-owned Valhalla host, generated graph tiles, persistent graph volume, TLS proxy or reachable endpoint is configured. The backend environment template leaves the Valhalla endpoint unconfigured and identifies the graph as unprovisioned.
- The configured sample extract is Geofabrik Southern Zone, a regional pilot only, not full-India coverage. Current Geofabrik listings show approximately 535 MB for Southern Zone and 1.6 GB for India as compressed PBF inputs; generated graph tiles and build scratch require additional storage and RAM.
- Render Free is not a viable Valhalla host: Free web services have ephemeral filesystems, cannot attach persistent disks, spin down when idle and are explicitly not intended for production. The repository's 4 vCPU / 12 GiB regional sizing is only a starting estimate and has not been measured on a deployed host.
- OSM data is ODbL. Preserve attribution and comply with redistribution obligations.

### Backend, database and Android verification

- Workflow #414 for commit 32f95a20df684ea780e6dfd677eaf999957dc77a: backend compilation, deployment-script syntax, migration graph, PostgreSQL 16/PostGIS migration upgrade, backend tests and PostGIS integration tests passed.
- The same workflow's Android unit-test step passed. Its Android 16 emulator startup smoke step failed before the emulator appeared to ADB (emulator-5554 not found; boot timeout). This is an emulator provisioning/startup gate, not evidence of an application crash. Per task scope, emulator/startup investigation is tracked separately.
- Because that smoke step stopped the job before lint and APK assembly, the CI workflow was updated in commit 85aa8820f9844ac5a4c4252ad62287bffcd1edec so lint and debug APK assembly still run after an emulator-smoke failure; artifact upload runs only if assembly succeeds.
- A new workflow run #441 was triggered for the subsequent documentation/CI updates. Its result must be checked before claiming lint or APK verification for the latest head.
- No live Valhalla route response, real deployed graph coverage, live Supabase production operation, or physical-device acceptance is claimed.

### Phase acceptance

| Phase | Current status |
|---|---|
| A — Repository and requirements audit | Repository implementation and engineering docs reviewed; approved PRD, Architecture, UI blueprint, wireframe and roadmap files were not located in accessible repository search, so a complete document-by-document traceability claim is not made |
| B — Valhalla deployment and India graph | Deployment assets and regional smoke tooling exist; actual host, persistent volume and graph deployment remain blocked by infrastructure |
| C — Backend routing API | Valhalla-only API, validation, response mapping, alternatives, cache and structured provider errors are implemented; live-provider acceptance is blocked by the missing endpoint |
| D — Context-aware recommendation | Supported Valhalla costing and deterministic ranking/explanations are implemented; unsupported context and unavailable verified datasets remain explicitly disclosed |
| E — Database/PostGIS/persistence | Provider cache, route-evidence spatial queries, hazard lifecycle and migration/integration coverage are present; production Supabase deployment/permissions still require external verification |
| F — Android integration | Backend route integration, route geometry/alternatives/details, guest-first local persistence and Explore/Report workflows are present; live route acceptance requires a deployed backend/Valhalla graph |
| G — Functional verification | Backend/PostGIS and Android unit tests passed in #414; emulator smoke failed to provision; lint/APK verification for the latest workflow revision is pending |

### Remaining external requirements

1. Provision an always-on Linux host with persistent storage and enough measured CPU/RAM for the selected regional graph.
2. Build and retain the regional graph; record exact PBF URL, retrieval time, checksum, Valhalla image digest, graph version and coverage polygon.
3. Configure authenticated TLS access and set CONTEXTROUTE_VALHALLA_BASE_URL, CONTEXTROUTE_VALHALLA_API_TOKEN and CONTEXTROUTE_VALHALLA_GRAPH_VERSION in the backend secret manager.
4. Run live readiness and three-corridor smoke checks, then test all enabled costing profiles and real route alternatives.
5. Verify Supabase production connectivity, grants and RLS behavior with actual deployment credentials.
6. Complete the separate emulator/device stability and release track.

Overall acceptance remains PARTIAL. Repository-side implementation and controlled verification are substantial, but production routing is not operational until the Valhalla endpoint and graph exist. No live traffic integration is configured.