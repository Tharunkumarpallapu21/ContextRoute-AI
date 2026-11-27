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
| Context-aware ranking engine | Missing | No dedicated ranking engine verified; suitability strings are not ranking | Deterministic ranking tests |
| Heavy-traffic preference mapping | Broken | Wizard maps `AVOID_HEAVY_TRAFFIC` to `AVOID_HIGHWAYS` | Mapping regression test |
| Toll avoidance | Blocked | UI preference exists; public OSRM does not guarantee toll exclusion | Provider capability evidence |
| Highway avoidance | Partially implemented | Road refs are extracted, but missing refs do not prove a road is not a highway | Evidence-aware ranking and caveat tests |
| Road quality, lighting, ghats, accessibility | Blocked | No validated road-surface/lighting/gradient/accessibility evidence in current OSRM response | Real provider or explicit unsupported state |
| Live traffic | Blocked | Current backend route response says static estimate and `traffic_aware=false` | Operational traffic feed and freshness checks |
| Vehicle restrictions | Partially implemented | SUV and heavy vehicle map to CAR; OSRM profiles are only driving/foot | Vehicle-specific provider support |
| Route provenance / explanations | Partially implemented | Provider and community report labels exist; stale/unknown semantics need end-to-end review | Provenance/freshness tests |
| Preference-aware route cache | Broken | DAO key is coordinates + costing mode + profile; full preferences are omitted | Cache-key isolation tests |
| Cache freshness | Partially implemented | Fresh/stale states and warnings exist; hazard freshness/overlay requires work | TTL and stale hazard tests |
| Android/backend routing contract | Partially implemented | Legacy Retrofit route DTO targets `routing/calculate`; current API is `routing/routes` with `origin/destination` and a common envelope. A separate OkHttp adapter targets the current endpoint. | Generated OpenAPI contract tests |
| Guest-first / local persistence | Implemented but unverified | Device token and local stores exist | No-token/offline/restart tests |
| Offline sync | Implemented but unverified | OfflineSyncManager and backend sync endpoints exist | Idempotency/retry/conflict integration tests |
| Hazard reporting | Partially implemented | Local store and backend APIs exist; verification/retry/ack path needs proof | Pending/submitted/failed tests |
| Explore / nearby places | Partially implemented | Local/demo and provider-backed sources coexist | Provenance, empty, offline and source tests |
| Emergency facilities | Partially implemented | Repository and backend endpoint exist; real facility dataset not verified | Real data and dialer-intent tests |
| Profile / saved places / preferences | Implemented but unverified | Local persistence exists | Persistence, reset and sync tests |
| No microphone / no RECORD_AUDIO | Implemented but unverified | No RECORD_AUDIO permission in inspected main manifest | Full code/permission scan |
| No compulsory login / OTP | Implemented but unverified | Guest-first flow exists | Primary flows without token |
| No background tracking | Implemented but unverified | Foreground location helper exists | Manifest/service/device audit |
| FastAPI, SQLAlchemy, PostGIS, Alembic | Implemented but unverified | Versioned API, models and migrations exist | Current pytest and local DB migration tests |
| Backend security / guest lifecycle | Partially implemented | Historical audit flags expired-token recovery, event-ID payload binding and registration throttling; revalidate current main | Security regression tests |
| Android/backend tests | Implemented but unverified | Test sources exist; prior test counts are historical and not reused as current results | Execute current branch test suites |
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
