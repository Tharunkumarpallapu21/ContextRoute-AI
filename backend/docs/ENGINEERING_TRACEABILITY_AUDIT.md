# ContextRoute AI — Engineering Traceability Audit

**Inspected baseline:** `main` at `2f54bf659d07a20aaa1b380faca4c20ce80acf7b`  
**Working branch:** `codex/contextroute-ai-engineering`  
**Method:** Source inspection only. No current-branch build, pytest, device test, live provider call, database migration or deployment was executed in this session.

## Requirements provenance

The implementation is in this repository. The six approved documents (PRD, Architecture, UI/UX Blueprint, 28-screen wireframes, UI Component Specification and Roadmap) are in `Tharunkumarpallapu21/ContextAi-App`. Latest owner decisions supersede older document details where they conflict: Home / Explore / Report bottom navigation, Profile entry from Home, and no splash/onboarding/authentication-first primary flow.

## Initial traceability matrix

| Requirement / feature | Initial status | Source-level observation | Main verification required |
|---|---|---|---|
| Native Kotlin + Compose + Material 3 | Implemented but unverified | Android app and Compose features exist | Current Gradle build, lint, device smoke |
| Map-first Home, location picker, foreground GPS | Implemented but unverified | Home map, vector map and location helpers exist | Permission/GPS-off/map gesture tests |
| Home / Explore / Report navigation | Implemented but unverified | Navigation and Report feature exist | Verify latest Profile entry and navigation tests |
| Genuine OSRM route geometry, ETA, steps | Implemented but unverified | Backend OSRM endpoint and Android adapter exist | Contract and live-provider tests |
| Up to three actual alternatives | Implemented but unverified | Code caps provider-returned alternatives at three | Fixtures returning 1/2/3 and distinct geometry |
| Context-aware ranking engine | Partially implemented | Deterministic ranking orders fastest provider estimates by default, compares identified highway references when requested, and annotates fresh platform-verified physical obstruction reports without changing order because the current feed only searches endpoint areas, not the full route. Purpose, traveler composition, accessibility, traffic, toll and road quality remain caveats where evidence/providers are unavailable. No safety score exists. | `RouteRankingEngineTest`; current branch CI required |
| Heavy-traffic preference mapping | Implemented but unverified | Wizard maps `AVOID_HEAVY_TRAFFIC` independently from `AVOID_HIGHWAYS`; traffic remains unsupported without a genuine feed. | `RouteWizardPreferenceMappingTest` |
| Toll avoidance | Partially implemented | Active OSRM cannot apply toll avoidance; optional Valhalla adapter sends `use_tolls=0` where supported, with incomplete OSM toll tagging caveats. | Valhalla request serialization and provider tests; active deployment remains OSRM |
| Highway avoidance | Partially implemented | Road refs are extracted, but missing refs do not prove a road is not a highway | Evidence-aware ranking and caveat tests |
| Road quality, lighting, ghats, accessibility | Blocked | No validated road-surface/lighting/gradient/accessibility evidence in current OSRM response | Real provider or explicit unsupported state |
| Live traffic | Blocked | Current backend route response says static estimate and `traffic_aware=false` | Operational traffic feed and freshness checks |
| Vehicle restrictions | Partially implemented | Android preserves separate vehicle types. Active OSRM uses generic driving for non-walking modes; optional Valhalla supports distinct car/taxi/bus/truck/motor-scooter/pedestrian costing profiles. | Mapping and Valhalla profile tests; active provider configuration required |
| Route provenance / explanations | Partially implemented | Provider estimates and community reports are distinguished; hazard expiry/feed freshness is carried into Android models. Community obstruction reports remain annotations only (fresh or stale) because endpoint-only queries do not establish route-wide coverage; stale/unknown reports are explicitly labelled and cannot affect ordering. | `RouteRankingEngineTest`; current CI required |
| Preference-aware route cache | Implemented but unverified | `CachedRouteRepository` passes a canonical preference fingerprint into the DAO key, including profile, purpose, vehicle, traveler composition, assistance, route preferences and unsupported selections; cache schema version is 2. | `CacheKeyNormalizerTest`; cache repository tests |
| Cache freshness | Partially implemented | Route cache distinguishes fresh/stale with a max stale age; hazard feed expiry/freshness is parsed and stale/unknown verified reports do not influence route ordering. | TTL and stale hazard tests; current CI required |
| Android/backend routing contract | Partially implemented | Active `OsrmRoutingProvider` posts the current `routing/routes` contract and parses the `data.routes` envelope. Legacy Retrofit DTOs remain but are not the active path. Backend maneuver instruction text is now preserved by the adapter. | `OsrmRoutingProviderTest`; end-to-end provider contract still required |
| Guest-first / local persistence | Implemented but unverified | Device token and local stores exist | No-token/offline/restart tests |
| Offline sync | Implemented but unverified | OfflineSyncManager and backend sync endpoints exist | Idempotency/retry/conflict integration tests |
| Hazard reporting | Partially implemented | Local persistence, guest-authenticated backend submission, stable idempotency keys, retry for failed reports and truthful Submitted/Pending/Failed states exist. Attached photos remain local and are not uploaded. | Codec test and backend hazard tests; Android store/ViewModel integration tests required |
| Explore / nearby places | Partially implemented | Explore uses a small bundled catalogue of known Indian destinations marked `isDemoData=true`; Nearby returns an empty list until a real provider is connected. No synthetic business listings are shown. | UI tests plus backend catalogue integration |
| Emergency facilities | Partially implemented | Android repository deliberately returns empty results; backend endpoints exist but Android is not wired to them and no verified facility catalogue is confirmed. | Real catalogue and Android API integration tests |
| Profile / saved places / preferences | Implemented but unverified | Local persistence exists | Persistence, reset and sync tests |
| No microphone / no RECORD_AUDIO | Implemented but unverified | No RECORD_AUDIO permission in inspected main manifest | Full code/permission scan |
| No compulsory login / OTP | Implemented but unverified | Guest-first flow exists | Primary flows without token |
| No background tracking | Implemented but unverified | Foreground location helper exists | Manifest/service/device audit |
| FastAPI, SQLAlchemy, PostGIS, Alembic | Implemented but unverified | Versioned API, models and migrations exist | Current pytest and local DB migration tests |
| Backend security / guest lifecycle | Partially implemented | Historical audit flags expired-token recovery, event-ID payload binding and registration throttling; revalidate current main | Security regression tests |
| Android/backend tests | Partially implemented | Backend CI passed on commit `c7b3f531`; Android unit tests compiled but lint failed while minSdk was 24. Minimum SDK was subsequently aligned to API 31; later route/map/hazard changes still need a fresh CI run. | Trigger current branch CI and review complete lint report |
| Release readiness | Implemented but unverified | Gradle and Render configuration exist | Build, lint, dependency scan and runtime verification |

## Confirmed source-level defects and risks

1. `WizardRoutePriority.AVOID_HEAVY_TRAFFIC` is mapped to `RoutePreferenceOption.AVOID_HIGHWAYS`. This is incorrect semantic mapping.
2. `CachedRouteRepository.getRoute` reads/writes by coordinates, costing mode and profile only. Its preference fingerprint helper is not used by DAO lookup.
3. Legacy `ContextRouteApiService` / `BackendRoutingProvider` route DTOs target `routing/calculate` and a different payload/response model. Current backend endpoint is `POST /api/v1/routing/routes`, accepting `origin` and `destination` and returning an ApiResponse envelope. The separate OkHttp adapter targets the current endpoint.
4. Current backend OSRM route response explicitly states `traffic_aware=false`; no validated live traffic feed was found.
5. OSRM response does not supply toll costs, verified road quality, lighting, accessibility audits or vehicle-specific restrictions. These must remain unknown/unsupported.
6. `BackendRoutingProvider` fallback calls `OsrmRoutingProvider`, which itself calls the ContextRoute backend endpoint. This is not an independent direct-OSRM fallback.
7. Cached route alternatives can retain hazard summaries, but cache fetch currently calls the provider with an empty local hazard list. Hazard freshness/overlay needs correction.

## Important historical audit qualification

`backend/docs/COMPLETE_PROJECT_AUDIT.md` records a prior audit of `feature/backend-foundation`. Its test counts and local-worktree findings are historical evidence only; they are not claimed as tests executed against this `main` baseline or this feature branch.

## Next implementation order

1. Fix heavy-traffic preference mapping and add regression tests.
2. Add canonical preference/profile fingerprints to route cache keys and version cache semantics.
3. Reconcile/remove the stale Android routing contract and make fallback behavior explicit.
4. Add a deterministic, explainable ranking engine using only supported evidence; never convert unknown data into a safety claim.
5. Correct hazard provenance/freshness for cached routes.
6. Run Android and backend suites in CI and report only actual results.


## Current implementation updates (2026-11-27)

The following changes were committed on `codex/contextroute-ai-engineering` after the initial source-level inspection. These are implementation claims, not test-pass claims:

- Aligned `app/build.gradle.kts` minimum SDK with the approved API 31 baseline.
- Preserved backend-provided maneuver instruction text in Android route-step parsing and added a regression assertion.
- Moved Route Alternatives and Route Preview onto the shared MapLibre/OpenFreeMap vector map used by Home and Active Navigation; added subdued alternate-route line rendering.
- Added backend hazard feed freshness/expiry parsing. Platform-verified obstruction reports are annotations only while the current backend queries only origin/destination areas; stale/unknown reports remain visible but are explicitly excluded from evaluation.
- Added stable hazard idempotency keys, failed-report retry, and truthful report status labels. Attached photos are not uploaded by the current API and remain local.
- Nearby and Emergency Android repositories return empty results rather than fabricated facilities. Explore's bundled destination catalogue remains explicitly labelled local demo content.
- Updated provider capability notes. Live traffic, verified road quality, authoritative closures, accessibility audits, and live emergency facility availability remain unavailable.

**Verification boundary:** the last completed Android CI run before the API 31 correction failed lint with two errors; the log exposed `java.time.Instant.parse` as the first API-level error. The backend job passed on that run. The latest source changes listed above still require a fresh CI run. No production database migration, deployment, live traffic integration, or emergency dataset import was performed.


### Additional follow-up corrections (2026-11-27)

- Route step schema now includes optional OSRM `ref`; Android maps road references and maneuver locations so highway evidence is not discarded in transit. Highway reranking remains evidence-gated and is skipped when any candidate lacks mapped references.
- The current endpoint-only community hazard feed is annotation-only. It does not change route order because intermediate route segments are not exhaustively queried.
- Explore destination galleries now include only destination-specific bundled photos where available. Generic category illustrations are no longer presented as destination photographs; entries without a genuine photo use a neutral fallback icon.
- Nearby and emergency facility empty states explicitly disclose that verified directories are not connected. Emergency dialer shortcuts use 112, 102, 100 and 1073; these open the user's dialer and do not imply dispatch integration.
- The obsolete raster-map setting was removed from Settings. Map cache/offline copy now states that cached map tiles may appear, but no offline map package or offline route calculation is provided.
- The wizard no longer preselects unsupported smooth-road quality. The Explore test now asserts that Nearby remains empty without a provider and that destination galleries do not use generic category art.

**Latest verification:** backend test/migration job passed on commit `520b4ee`; later route-step `ref`, Explore photo and map-overview changes are in the current CI run and have not yet been verified. Android unit tests, lint and APK assembly remain pending in the current run.
