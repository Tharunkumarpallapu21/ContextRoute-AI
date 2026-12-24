# ContextRoute AI engineering and design rules

Preserve approved launcher name ContextRoute, in-app ContextRoute AI, original splash logo on white, blue accent, neutral dark surfaces, transparent map overlay, floating navigation and all existing functions.

## UI rules (all 18)
1. Start-align titles and body except short empty/success states and approved centered splash/profile identity.
2. Use Material outlined icons consistently, filled only for selected tabs; no emojis.
3. Real user-selected photos, truthful provider data and source labels; never fabricate content.
4. Establish hierarchy in grayscale; one blue accent, semantic safety colors excepted.
5. Short single-line screen titles; no font shrinking. 6. Short action labels where meaning remains clear.
7. Spacing tokens 4/8/12/16/24/32 dp; section rhythm 32/12. 8. No decorative borders/dividers.
9. Long user content wraps two lines and ellipsizes; test 40-character names.
10. Solid text surfaces or readable photo scrims; approved transparent Home map overlay is the only branding exception.
11. Shared 16 dp cards, 16 dp padding and 12 dp buttons. 12. Crop list/grid photos to 4:3; profile circle and maps exempt.
13. Contrast-safe system bars per screen. 14. IME-safe scrollable forms and visible actions.
15. Group settings by purpose; destructive actions confirmed. 16. Human dates via IndiaFormatters.
17. Pressed feedback, disabled/loading states and reduced-motion support; never fake progress.
18. Keep the approved original icon; no icon replacement without explicit approval.

## Performance, privacy and release gates
Profile before changing queries; batch N+1 queries, index actual predicates and check EXPLAIN before applying migration.
Cache immutable catalog only; invalidate editable data on writes, never present stale safety data as live.
Lazy compose long lists; bound/decode images off main thread and reserve their size.
Optimistic updates only for reversible actions with failure rollback; never pretend a hazard or deletion succeeded.
Minimize permissions and data; do not back up credentials/photos; redact logs.
Review SDKs, assets and license attribution. No fake reviews, hidden fees or coercive consent.
Document actual privacy/terms, operator/contact, age and deletion policy before release; no unnecessary cookie or marketing opt-ins.
Run all Android and backend tests, 25 screens + 5 wizard states in light/dark, keyboard and 40-character tests; report actual results. No deployment, merge or production migration without approval.
