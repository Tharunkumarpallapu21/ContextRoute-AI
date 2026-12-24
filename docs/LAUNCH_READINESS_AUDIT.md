# Launch readiness audit — phase 1
Scope: Android Kotlin/Compose, FastAPI/PostgreSQL; 25 existing screens and 5 wizard states. This is a source audit, NOT a rendered pass/fail certification.

| Checklist | Evidence / disposition |
|---|---|
| 1 Alignment | Help text start aligned; audit remaining screens |
| 2 Icons | Existing Material set; consistency review open |
| 3 Real content | Existing provenance retained; real photo picker; verify catalog/asset identities |
| 4 One accent | Existing blue + neutral dark palette; safety colors remain |
| 5 One-line headings | Small-width/font-scale audit open |
| 6 Short actions | Review all labels; no ambiguity introduced |
| 7 Spacing | Wizard spacing normalized; global audit open |
| 8 Fewer borders | Existing flat profile and Explore; global audit open |
| 9 Long names | Existing ellipsis in lists; 40-character device tests open |
| 10 Gradients | Wizard gradient replaced with solid navy; approved Home map overlay retained; other screens open |
| 11 Shared cards/buttons | Theme shapes existing; full shared component migration open |
| 12 Photo crop | Category tiles now 4:3; other list/photo surfaces open |
| 13 Status bar | Existing theme synchronization; actual screen tests open |
| 14 IME | adjustResize explicit; all-form tests open |
| 15 Settings groups | Existing grouped preferences; review remaining |
| 16 Dates | Shared human date formatter + unit test added |
| 17 Pressed states | Compose default ripple and animated nav; custom feedback/loading audit open |
| 18 Icon | Keep original approved icon; user explicitly rejected redesign |

Performance:
- Active places endpoint already LEFT JOINs categories; no per-row category query. Legacy geocoding catalog lookups now batched; legacy router paths are not registered in active API. Sync events are ordered, transactional and idempotent; do not parallelize without tests.
- Proposed indexes ix_places_active_name_id (name,id active), ix_places_active_name_trgm (GIN name active); existing spatial/category indexes retained. Migration staged, not applied. Verify pg_trgm and EXPLAIN ANALYZE in staging.
- Immutable local catalog reused; featured/category/ID indexes cached; no invalidation needed for bundled immutable release assets. Mutable state still flows from DataStore. No unsafe caching of traffic/route freshness.
- Category tiles fixed ratio; existing LazyColumn/LazyRow compose visible items. Image decode and optimistic rollback audit still open.
- Optimistic toggles/forms: not universally implemented; retain transactional saves until failure handling is verified.

Privacy and trust:
- In-app privacy notice and use limitations added, not legal-approved Terms of Service or complete privacy policy. Operator/contact, retention and provider disclosures require owner verification. No claim of compliance.
- Refunds, cookies, cookie banner and unsubscribe: no paid purchase/subscription, cookie-based web UI or marketing email feature identified in Android scope; reassess if introduced. Do not add meaningless consent.
- Form consent: existing OS permission/photo picker, assess explicit hazard-sharing notice before enabling server upload. 
- Data minimization: private file, database, preferences excluded from Android backup/device transfer; review declared permissions, runtime SDKs, query logs and retention.
- SDK audit: dependencies include MapLibre, AndroidX, Room, Retrofit, OkHttp, Moshi, Google services/secrets and test tools. Inventory only; transitive SDK/version/vulnerability and release manifest audit pending.
- Dark patterns/fees and fake claims: preserve truthful route/cache provenance and catalog limitation labels; test all flows.
- Accessibility: existing semantic navigation/photo labels; contrast, TalkBack, switch access and physical keyboard testing pending.
- Business details: NEED verified operator identity/contact; no fabricated address/email.
- Children: NEED owner decision on audience and age/consent process; do not collect DOB without a justified flow.
- Licensed fonts/images: NEED file-level source/author/license verification, not just generic attribution.
- Deletion: existing local controls and clear app data guidance; authenticated active API DELETE /devices/me added (not deployed, no production data touched), server/client integration and deletion isolation tests required before release. External provider and backup retention not erased by local deletion.

Icon ideas if user later approves a change: map pin, route turn, or road marker; current original icon locked.

## Follow-up implementation
- Lazy Explore category rows replace the eager nested grid; featured and result photos use 4:3 crops.
- Reversible bookmark toggles update immediately and roll back on persistence failure with a message; pending operations are guarded. Other saves require individual failure-handling tests.
- Shared ContextRouteCard and ContextRouteActionButton introduced for Help and wizard, not yet migrated everywhere. Solid navy also used on Route Alternatives.
- Explicit hazard review disclosure and emergency-contact privacy disclosure added.
- Backend active-suite CI, index/migration tests and device-deletion authorization tests added. Real PostgreSQL staging execution remains required.
