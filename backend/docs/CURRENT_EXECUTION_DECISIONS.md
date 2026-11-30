# Current implementation decisions and approved baseline

**Reviewed:** 2026-11-28

## Approved documents inspected

The following v1.0 approval-baseline files were retrieved from the project Library and reviewed:

1. `01_ContextRoute_AI_PRD_v1.0.docx`
2. `02_ContextRoute_AI_Architecture_v1.0.docx`
3. `03_ContextRoute_AI_UI_UX_Blueprint_v1.0.docx`
4. `04_ContextRoute_AI_28_Screen_Wireframes_v1.0.docx`
5. `05_ContextRoute_AI_Detailed_UI_Component_Specification_v1.0.docx`
6. `06_ContextRoute_AI_Development_Roadmap_v1.0.docx`

These approval documents are in the user's Library, not checked into this repository. Their core constraints include native Kotlin/Compose/Material 3, API 31, guest-first/no mandatory login, Room/DataStore local persistence, no microphone/audio, source/freshness-aware data, no fabricated routes/facilities/traffic/safety scores, explicit unavailable/offline states, 28-screen product scope and a white/blue map-first design.

## Current user-approved overrides applied to this task

The latest execution instruction is more recent and explicit than the initial v1.0 architecture defaults:

- Backend: use the existing Render FastAPI + Supabase PostgreSQL/PostGIS architecture for shared routing/hazard/cache operations. This supersedes the v1.0 architecture's initial "no mandatory backend initially" deployment baseline. The app remains guest-first and local-first; no login is required.
- Routing: Valhalla is the exclusive route calculation provider. OSRM implementation and fallback are removed from active code. No public demo routing server is used.
- Graph: begin with a clearly bounded Southern Zone regional strategy if infrastructure is provisioned. No nationwide coverage claim.
- Traffic: deferred. ETA is a static road-network estimate with no traffic adjustment.
- Navigation: primary tabs are Home / Explore / Report, superseding the earlier Home / Explore / Profile navigation in the design document.
- Main flow: splash/onboarding and standalone Travel Preferences screens are not part of the current main navigation flow, following the user's later screen-flow decisions.
- Phase execution: the current user instruction requires A–G to run sequentially without intermediate approval prompts, superseding the roadmap's phase-by-phase approval gate for this execution.

## Preserved product rules

- No mandatory login, signup, OTP, email or phone identity.
- No RECORD_AUDIO, microphone, speaker or voice-search features.
- Foreground location only; manual location entry remains available.
- No fabricated route geometry, alternatives, ETA, live traffic, hazards, facility records, opening status, phone numbers or numerical safety score.
- Provider-backed facts, local curated catalogue entries and community reports must retain distinct provenance.
- A preference is not a guarantee. Unsupported preferences must be disclosed.
- Map display, route calculation and offline map/routing availability are separate capabilities.

## Current implementation note

Explore currently uses a local curated catalogue because the connected Supabase places/emergency-facility tables contain no records and no approved production POI import source is configured. The Android Explore UI now labels this catalogue as offline and not live-verified. Hazard reports use local persistence and the existing sync queue; cloud sync requires the backend and live schema migrations to be provisioned.
