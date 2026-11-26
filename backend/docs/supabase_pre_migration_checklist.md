# Supabase pre-migration verification checklist

**Scope:** Read-only preflight for applying `0002_guest_sync`, `0003_preference_tombstones`, `0004_device_token_lifecycle`, and `0005_device_recovery_hash` to ContextRoute AI's Supabase PostgreSQL database.

**Safety:** The accompanying [`supabase_pre_migration_audit.sql`](../scripts/supabase_pre_migration_audit.sql) is intended for Supabase SQL Editor and contains `SELECT` statements only. It does not connect to the database, modify data, change permissions, or apply migrations. Do not run Alembic upgrade commands as part of this verification.

## Run and record the inspection

1. Confirm this is the intended Supabase project using the SQL Editor UI; do not copy credentials or connection strings into the script or report.
2. In `supabase_pre_migration_audit.sql`, replace `REPLACE_WITH_BACKEND_API_ROLE` and `REPLACE_WITH_ALEMBIC_MIGRATION_ROLE` with the actual role names. Role names are not secrets. If either role is the current SQL Editor role, the script also reports `current_user` and `session_user`.
3. Paste/run the complete script in SQL Editor. Each numbered comment labels the next result set. Save/export results without including secrets.
4. Record the observed results below. A missing result, an unknown role, or a query that could not be run is **UNKNOWN**, not PASS. For prerequisites whose parent migration is not yet applied, UNKNOWN means "deferred"; re-run the relevant checks after verifying the parent revision. Section 15 is the initial `0001_initial` gate and should not be treated as a post-upgrade gate.
5. Do not proceed to a database write based only on the local code review. Resolve every FAIL and UNKNOWN and obtain explicit deployment approval.

## Production precondition assessment

**Phase 3 status:** read-only catalog SELECTs were run through the configured workspace connection. The observed PostgreSQL/PostGIS versions and Alembic revision match the supplied live fingerprint. No credentials, connection strings, or hostnames were printed. No database changes or migrations were performed.

Use the status criteria below when recording SQL result sets:

- **PASS** — observed state exactly matches the expected condition.
- **FAIL** — observed state conflicts with the condition or a required object/permission is missing.
- **UNKNOWN** — not queried, result is ambiguous, role identity is unresolved, or access prevents verification.
- Any **FAIL** or non-deferred **UNKNOWN** blocks the applicable revision. A parent-stage UNKNOWN means defer that revision until its parent has been applied and verified, then rerun the read-only checks.

| Migration / prerequisite | Expected pre-migration state | Assessment | Evidence / result to record |
|---|---|---:|---|
| Live PostgreSQL version | PostgreSQL 17.12 | PASS (read-only query) | Configured workspace connection |
| PostGIS prerequisite | PostGIS 3.3.7 is installed and available | PASS (read-only query) | Configured workspace connection |
| Current Alembic revision | Exactly `0004_device_token_lifecycle` | PASS (read-only query) | `public.alembic_version` |
| Revision 0005 parent | Local `0005_device_recovery_hash` directly follows `0004_device_token_lifecycle` | PASS (local graph + live revision) | `alembic history --verbose` |
| App tables and columns through 0004 vs ORM | 13/13 app tables, all columns/types/nullability/defaults match, except 0005 additions | PASS with expected pending delta | Read-only catalog and SQLAlchemy reflection; geography typmods separately confirmed |
| `0005` columns are absent before its migration | Both `recovery_token_hash` and `request_hash` absent | PASS | `information_schema.columns` SELECT |
| `0005` tables exist | `device_installations` and `sync_events` exist | PASS | Live catalog |
| Live public tables have RLS enabled | 14 public tables enabled | PASS | `pg_class.relrowsecurity` |
| FORCE RLS state | Disabled on all 14 tables | PASS (state observed; policy posture still needs design) | `pg_class.relforcerowsecurity` |
| Live public RLS policies | No policies | PASS as observed state; blocks ordinary RLS-enforced access | `pg_policies` |
| `anon` and `authenticated` table privileges | No effective table privileges | PASS | Effective privilege SELECT across all public tables |
| Explicit PUBLIC table ACL entries | None | PASS | `aclexplode` SELECT |
| `postgres` and `service_role` RLS bypass | Both have `BYPASSRLS` | PASS | `pg_roles` |
| Actual configured FastAPI database role | `postgres` on the inspected connection | FAIL for least privilege | `current_user`; this role owns all public tables and bypasses RLS |
| Separate Alembic migration role | None configured; both layers use the same URL | FAIL | `app/db/session.py`, `migrations/env.py` |
| Actual runtime/migration effective privileges | Current principal has SELECT/INSERT/UPDATE/DELETE/TRUNCATE on all tables, schema CREATE, database CREATE | FAIL for least privilege; sufficient but excessive for migration | Read-only effective privilege queries |
| `0002_guest_sync`: Alembic parent revision | Current revision is `0001_initial` | UNKNOWN | SQL section 14 |
| `0002_guest_sync`: `device_installations` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0002_guest_sync`: `saved_places` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0002_guest_sync`: `hazard_reports` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0002_guest_sync`: `sync_events` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0002_guest_sync`: `device_installations.token_hash` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0002_guest_sync`: `saved_places.version` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0002_guest_sync`: `hazard_reports.source` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0002_guest_sync`: `hazard_reports.idempotency_key` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0002_guest_sync`: `sync_events.client_event_id` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0002_guest_sync`: `uq_hazard_reports_device_idempotency` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0002_guest_sync`: `ix_hazard_reports_device_submitted` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0002_guest_sync`: `uq_sync_events_device_client_event` constraint | Constraint name is absent from `sync_events` | UNKNOWN | SQL sections 04 and 14 |
| `0002_guest_sync`: `uq_sync_events_device_client_event` index | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0002_guest_sync`: `ix_sync_events_device_pending` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0002_guest_sync`: data/default compatibility | Existing rows can accept `saved_places.version DEFAULT 1` and `hazard_reports.source DEFAULT 'community'`; verify any pre-existing columns/data have not been manually added with incompatible definitions | UNKNOWN | SQL sections 03 and 04 |
| `0003_preference_tombstones`: Alembic parent revision | Current revision is `0002_guest_sync` immediately before this revision; UNKNOWN until `0002` is applied and verified | UNKNOWN | SQL section 14 |
| `0003_preference_tombstones`: `user_preferences` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0003_preference_tombstones`: `user_preferences.deleted_at` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0004_device_token_lifecycle`: `device_installations` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0004_device_token_lifecycle`: `place_categories` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0004_device_token_lifecycle`: `saved_places` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0004_device_token_lifecycle`: `hazard_status_history` exists | Table exists in `public` | UNKNOWN | SQL section 14 |
| `0004_device_token_lifecycle`: Alembic parent revision | Current revision is `0003_preference_tombstones` immediately before this revision; UNKNOWN until `0003` is applied and verified | UNKNOWN | SQL section 14 |
| `0004_device_token_lifecycle`: `device_installations.token_hash` | Column from `0002` must exist by the time `0004` runs; UNKNOWN before its parent revision is reached | UNKNOWN | SQL sections 03 and 14 |
| `0004_device_token_lifecycle`: `device_installations.token_expires_at` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0004_device_token_lifecycle`: `saved_places.deleted_at` | Column from `0001` exists | UNKNOWN | SQL sections 03 and 14 |
| `0004_device_token_lifecycle`: `saved_places_check` | Exact name exists, validated; tombstone predicate present | PASS | Catalog `pg_constraint` |
| `0004_device_token_lifecycle`: three FK indexes | Present, correct definitions, valid and ready | PASS | Catalog `pg_index` |
| Three other ORM check names/definitions | Live names and expressions match ORM expectations | PASS for inspected connection | Catalog `pg_constraint`; contradicts the supplied mismatch statement |
| `0005_device_recovery_hash`: Alembic parent revision | Current revision is `0004_device_token_lifecycle` immediately before this revision | PASS | Live revision + local history graph |
| `0005_device_recovery_hash`: `device_installations` and `sync_events` | Both tables exist in `public` | PASS | Read-only catalog |
| `0005_device_recovery_hash`: `device_installations.recovery_token_hash` | Column is absent | PASS | Read-only `information_schema.columns` check |
| `0005_device_recovery_hash`: `sync_events.request_hash` | Column is absent | PASS | Read-only `information_schema.columns` check |
| Schema object consistency through 0004 | All constraints/FKs and indexes match reviewed definitions; 33 indexes valid and ready | PASS for inspected connection | Read-only catalogs; user should confirm connection target identity |
| RLS posture | RLS enabled, FORCE disabled, no policies across all public tables including `alembic_version` | PASS as observed state; runtime architecture FAIL/PENDING | Read-only catalogs |
| Ownership and privileges | Runtime and migration have separate least-privilege principals | FAIL | Same `postgres` principal; owns all public tables and bypasses RLS |
| Data and operational readiness | Backup/restore point verified; lock impact and window accepted | PENDING | Operator evidence/sign-off |

### Conditions for each migration

The live database is already recorded at `0004_device_token_lifecycle`; therefore the `0002`–`0004` parent/absence checks below are historical descriptions, not instructions to rerun those revisions. The only pending local revision is `0005_device_recovery_hash`, whose parent is the live revision. Use the top-level Phase 3 assessment as the current gate.

#### `0002_guest_sync` — local parent `0001_initial`

PASS only when all `0002` table/column/object rows in SQL section 14 pass, the revision is exactly `0001_initial`, and catalog inspection shows no incompatible pre-existing objects. The migration adds columns and indexes/constraints. The nullable additions preserve rows; `saved_places.version` and `hazard_reports.source` get defaults. Its downgrade drops these fields and loses values written after upgrade; do not use it as a production rollback plan.

#### `0003_preference_tombstones` — local parent `0002_guest_sync`

PASS only when the current revision is `0002_guest_sync`, `user_preferences` exists, and `public.user_preferences.deleted_at` is absent before applying `0003`. At revision `0001_initial`, its parent-revision gate is UNKNOWN/deferred. If the column already exists through manual change or another migration, stop and reconcile history/schema instead of re-running `ADD COLUMN`.

#### `0004_device_token_lifecycle` — local parent `0003_preference_tombstones`

PASS only when the current revision is `0003_preference_tombstones`; `token_hash` and `saved_places.deleted_at` exist; `token_expires_at` and the three index names are absent; and the exact `saved_places_check` constraint meets its guard. At revisions `0001_initial` or `0002_guest_sync`, its parent-revision and `token_hash` checks are UNKNOWN/deferred. If the check is missing, differently named, or has another definition, the migration raises an exception. Do not remove its guard to force execution.

## Local migration/model findings (not production verification)

The local chain is linear:

`0001_initial` → `0002_guest_sync` → `0003_preference_tombstones` → `0004_device_token_lifecycle` → `0005_device_recovery_hash`

The SQLAlchemy model describes the expected post-`0005` fields. The following five foreign-key columns are not covered by an index in the local `0001` baseline and are addressed by `0002`/`0004`:

| FK column | Expected index |
|---|---|
| `hazard_reports.device_id` | `ix_hazard_reports_device_submitted(device_id, submitted_at)` (`0002`) |
| `sync_events.device_id` | `ix_sync_events_device_pending(device_id, processed_at, created_at)` (`0002`) |
| `place_categories.parent_id` | `ix_place_categories_parent_id(parent_id)` (`0004`) |
| `saved_places.place_id` | `ix_saved_places_place_id(place_id)` (`0004`) |
| `hazard_status_history.hazard_id` | `ix_hazard_status_history_hazard_id(hazard_id)` (`0004`) |

Other local FK columns are covered by a primary key or a leading index column: `places.category_id`, `saved_places.device_id`, `user_preferences.device_id`, and `sync_events.device_id` after `0002`. Verify actual production definitions/validity using SQL section 05; matching names alone are insufficient.

### ORM vs migration-generated check constraints

Local `0001` creates unnamed check constraints for:

- `emergency_facilities.verification_status`
- `hazard_reports.status`
- `data_import_runs.status`

PostgreSQL derives names for these inline checks from the table and column names: `emergency_facilities_verification_status_check`, `hazard_reports_status_check`, and `data_import_runs_status_check`. The ORM uses those same names, and a local regression test pins the mapping. A read-only catalog query through the configured workspace connection returned these exact names and matching definitions. This conflicts with the earlier supplied mismatch finding; verify that the configured connection is the intended project. `saved_places_check` is also present and validated with the required tombstone predicate. No rename migration or ORM correction is indicated by the observed catalog.

`0004` separately relies on the exact name `saved_places_check`. Its predicate only permits deletion tombstones without a place/location after the new constraint is active.

## Role, RLS, and privilege review

For the API role:

- Confirm the role is the actual runtime database principal, not the Android/Supabase public client role.
- Verify effective table `SELECT` across API-read tables and only the required `INSERT`/`UPDATE` operations for devices, preferences, saved places, hazards, status history, and sync events.
- Confirm public schema `USAGE`, database `CONNECT`, and the intended RLS behavior. Table grants do not bypass RLS.
- Avoid granting `BYPASSRLS` or superuser merely to make API calls work. A narrowly scoped owner/bypass design must be explicitly reviewed.

For the migration role:

- Confirm identity and ownership/membership for the target application tables. PostgreSQL table `ALTER` and index creation generally require ownership or an appropriate owner role; ordinary table DML grants alone are not sufficient.
- Confirm public schema `USAGE`/`CREATE`, database `CONNECT`, and permissions to update existing device rows during the `0004` backfill.
- Compare owner, role membership, `SET` ability, `BYPASSRLS`, and superuser attributes in sections 06 and 08–13. A role that owns the tables may bypass RLS unless FORCE RLS applies; superuser and `BYPASSRLS` roles bypass RLS.
- The script reports explicit ACL grants, including PUBLIC, and effective role privileges. Section 10's ACL entries and sections 11–13's effective checks answer different questions; review both.

The migrations `0002`–`0004` do not modify RLS, policies, grants, or role attributes. Local `0001` enables RLS on 13 application tables, while the inspected live state has RLS enabled on all 14 public tables including `alembic_version`; FORCE RLS is false on each. There are no policies. Do not reconcile this difference by altering RLS as part of this migration preflight.

## Application-level risks and blockers

### Expired guest device-token recovery — local correction implemented; production still blocked

`0004` assigns existing hashed tokens an expiry of 90 days from migration execution where the expiry is null. The Phase 2 local code adds a client-generated recovery credential (only its hash is stored) and `POST /devices/{device_id}/token/recover`, which can issue a new access token after expiry. Existing devices have no recovery hash until the client enrolls one while its current access token is still valid. The new `0005` migration has not been applied to any database in this work.

**Next step:** Review the recovery-secret contract and implement secure Android storage/registration in the separately approved integration phase. Do not accept the device UUID alone as proof of ownership. Verify the migration preconditions and explicitly approve deployment before applying `0005`.

### Reused `client_event_id` with different payload — correctness/security blocker

Phase 2 adds a canonical request hash in local code and migration `0005`. Matching hashes are duplicates; mismatched hashes return a conflict. Existing sync events cannot be safely backfilled because their original request payloads were not stored, so their hashes remain NULL and retries are treated as unverifiable conflicts.

**Next step:** Verify migration prerequisites, coordinate deployment to avoid old and new sync handlers processing the same event IDs during rollout, and ensure the Android client retries changed events with new IDs. Do not weaken the unique constraint.

### Registration and rotation behavior — needs explicit product/security decision

- Initial registration accepts a client-supplied device UUID and is unauthenticated; the first request to claim an unused UUID creates it and receives a token. If an attacker learns a target UUID first, they can preclaim it and deny the legitimate device registration. UUID entropy reduces guessing but does not prevent preclaim after disclosure.
- A repeated registration for a live device returns no token; clients must retain the recovery credential securely to restore access if the access token expires.
- Rotation is authenticated by the existing token, replaces its hash atomically, and returns the new token once with `Cache-Control: no-store`; concurrent rotations should result in one successful update and a conflict for a stale credential.
- Revocation clears the token hash and prevents re-registration of that installation ID.

**Next step:** Decide whether preclaim risk is acceptable. Consider rate limiting, registration challenge/attestation, and a secure recovery mechanism. Specify client behavior if rotation succeeds server-side but the response is lost; without recovery, the client can be locked out.

## Production blockers and next steps

Do not apply `0005` until the following are complete:

1. Confirm this workspace connection identifies the intended Supabase project; its version, PostGIS, and revision matched the supplied fingerprint, but no host/project reference was printed.
2. Resolve the **FAIL** entries for the runtime principal and role separation. The inspected connection is `postgres`, which owns every public table and has BYPASSRLS, table TRUNCATE, schema CREATE, and database CREATE. Both FastAPI and Alembic currently use the same setting.
3. Design a dedicated non-owner, non-BYPASSRLS API role with narrowly scoped grants and reviewed device-scoped policies, plus a separate controlled migration role. Do not execute grants or policy changes in this audit.
4. Review the Phase 2 recovery and payload-binding implementation and deploy compatible client behavior before enabling access-token expiry. Drain old sync handlers during rollout; old handlers do not compare request hashes.
5. Resolve the registration-preclaim policy; the recovery secret does not prove ownership of a device UUID at initial registration.
6. Verify a restorable backup and stage the migration against PostgreSQL/PostGIS with production-equivalent roles/RLS. Assess the brief ACCESS EXCLUSIVE locks for the two nullable-column additions.
7. Request explicit approval before any database write. This checklist authorizes no migration, SQL DDL, RLS change, or grant change.

## Final status

**NO-GO for production migration at this stage.** The inspected schema through `0004` matches the local model/migration expectation, the two `0005` columns are absent, all 33 indexes are valid/ready, and the saved-place tombstone check is present. The configured runtime is `postgres` with table ownership and BYPASSRLS, and FastAPI/Alembic do not have separate credentials. A least-privilege runtime/RLS design, role separation, staging rehearsal, Android recovery-secret handling, and registration-preclaim policy remain outstanding. The catalog query did not reproduce the supplied claim that three check names differ; it returned names/definitions matching ORM on the configured connection.
