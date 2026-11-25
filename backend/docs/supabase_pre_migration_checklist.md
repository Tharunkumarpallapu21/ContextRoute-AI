# Supabase pre-migration verification checklist

**Scope:** Read-only preflight for applying `0002_guest_sync`, `0003_preference_tombstones`, `0004_device_token_lifecycle`, and `0005_device_recovery_payload_hash` to ContextRoute AI's Supabase PostgreSQL database.

**Safety:** The accompanying [`supabase_pre_migration_audit.sql`](../scripts/supabase_pre_migration_audit.sql) is intended for Supabase SQL Editor and contains `SELECT` statements only. It does not connect to the database, modify data, change permissions, or apply migrations. Do not run Alembic upgrade commands as part of this verification.

## Run and record the inspection

1. Confirm this is the intended Supabase project using the SQL Editor UI; do not copy credentials or connection strings into the script or report.
2. In `supabase_pre_migration_audit.sql`, replace `REPLACE_WITH_BACKEND_API_ROLE` and `REPLACE_WITH_ALEMBIC_MIGRATION_ROLE` with the actual role names. Role names are not secrets. If either role is the current SQL Editor role, the script also reports `current_user` and `session_user`.
3. Paste/run the complete script in SQL Editor. Each numbered comment labels the next result set. Save/export results without including secrets.
4. Record the observed results below. A missing result, an unknown role, or a query that could not be run is **UNKNOWN**, not PASS. For prerequisites whose parent migration is not yet applied, UNKNOWN means "deferred"; re-run the relevant checks after verifying the parent revision. Section 15 is the initial `0001_initial` gate and should not be treated as a post-upgrade gate.
5. Do not proceed to a database write based only on the local code review. Resolve every FAIL and UNKNOWN and obtain explicit deployment approval.

## Production precondition assessment

**Assessment at audit preparation: all Supabase-specific values are UNKNOWN.** No Supabase connection or SQL query was made. Results supplied in prior conversation are context only and have not been independently revalidated here.

Use the status criteria below when recording SQL result sets:

- **PASS** — observed state exactly matches the expected condition.
- **FAIL** — observed state conflicts with the condition or a required object/permission is missing.
- **UNKNOWN** — not queried, result is ambiguous, role identity is unresolved, or access prevents verification.
- Any **FAIL** or non-deferred **UNKNOWN** blocks the applicable revision. A parent-stage UNKNOWN means defer that revision until its parent has been applied and verified, then rerun the read-only checks.

| Migration / prerequisite | Expected pre-migration state | Assessment | Evidence / result to record |
|---|---|---:|---|
| Current Alembic revision before starting the chain | Exactly one row, `0001_initial`; do not stamp or infer this from repository history | UNKNOWN | SQL sections 01 and 15 |
| PostGIS prerequisite | `postgis` extension is installed and available in the target database | UNKNOWN | SQL section 00b |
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
| `0004_device_token_lifecycle`: `saved_places_check` | Exact name exists; expression matches either supported normalized definition | UNKNOWN | SQL sections 04 and 14 |
| `0004_device_token_lifecycle`: `ix_place_categories_parent_id` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0004_device_token_lifecycle`: `ix_saved_places_place_id` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0004_device_token_lifecycle`: `ix_hazard_status_history_hazard_id` | Conflicting index name is absent | UNKNOWN | SQL sections 05 and 14 |
| `0005_device_recovery_payload_hash`: Alembic parent revision | Current revision is `0004_device_token_lifecycle` immediately before this revision | UNKNOWN | SQL section 14 |
| `0005_device_recovery_payload_hash`: `device_installations` and `sync_events` | Both tables exist in `public` | UNKNOWN | SQL section 14 |
| `0005_device_recovery_payload_hash`: `device_installations.recovery_token_hash` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| `0005_device_recovery_payload_hash`: `sync_events.request_hash` | Column is absent | UNKNOWN | SQL sections 03 and 14 |
| Schema object consistency | All deployed constraints, FKs, and indexes match the reviewed definitions; all expected indexes are valid and ready | UNKNOWN | SQL sections 04 and 05 |
| RLS posture | RLS enabled/forced state and policies are understood for all public tables, including `alembic_version` | UNKNOWN | SQL sections 06 and 07 |
| Ownership and privileges | Actual API and migration roles are identified; API access is compatible with RLS; migration role can perform required DDL and data backfill | UNKNOWN | SQL sections 08–13 |
| Data and operational readiness | Backup/restore point verified; lock impact and table size accepted; window agreed for update, check replacement, and non-concurrent index builds | UNKNOWN | Backup/monitoring evidence and operator sign-off |

### Conditions for each migration

#### `0002_guest_sync` — local parent `0001_initial`

PASS only when all `0002` table/column/object rows in SQL section 14 pass, the revision is exactly `0001_initial`, and catalog inspection shows no incompatible pre-existing objects. The migration adds columns and indexes/constraints. The nullable additions preserve rows; `saved_places.version` and `hazard_reports.source` get defaults. Its downgrade drops these fields and loses values written after upgrade; do not use it as a production rollback plan.

#### `0003_preference_tombstones` — local parent `0002_guest_sync`

PASS only when the current revision is `0002_guest_sync`, `user_preferences` exists, and `public.user_preferences.deleted_at` is absent before applying `0003`. At revision `0001_initial`, its parent-revision gate is UNKNOWN/deferred. If the column already exists through manual change or another migration, stop and reconcile history/schema instead of re-running `ADD COLUMN`.

#### `0004_device_token_lifecycle` — local parent `0003_preference_tombstones`

PASS only when the current revision is `0003_preference_tombstones`; `token_hash` and `saved_places.deleted_at` exist; `token_expires_at` and the three index names are absent; and the exact `saved_places_check` constraint meets its guard. At revisions `0001_initial` or `0002_guest_sync`, its parent-revision and `token_hash` checks are UNKNOWN/deferred. If the check is missing, differently named, or has another definition, the migration raises an exception. Do not remove its guard to force execution.

## Local migration/model findings (not production verification)

The local chain is linear:

`0001_initial` → `0002_guest_sync` → `0003_preference_tombstones` → `0004_device_token_lifecycle` → `0005_device_recovery_payload_hash`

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

PostgreSQL derives names for these inline checks from the table and column names: `emergency_facilities_verification_status_check`, `hazard_reports_status_check`, and `data_import_runs_status_check`. The ORM uses those same names, and a local regression test pins the mapping. `saved_places_check` is the unnamed table-level check and is also explicitly named in the ORM. This establishes local expectation only; SQL sections 04 and 16 must still be reviewed for actual production names and definitions. Resolve any live drift only through a separately reviewed forward migration; never rewrite an applied migration.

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

The migrations `0002`–`0004` do not modify RLS, policies, grants, or role attributes. The local `0001` enables RLS on the 13 application tables, not `alembic_version`. Any actual production difference must be resolved separately; this audit proposes no policies or permission changes.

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

Do not apply these migrations until the following are complete:

1. Run the SELECT-only script in the correct project and attach all labeled results; never send credentials, tokens, or database URLs.
2. Resolve every **FAIL** and **UNKNOWN** in the assessment table. Reconcile any pre-existing added columns/indexes/constraints with a reviewed forward-only history plan; do not stamp or edit applied revisions.
3. Confirm `0004`'s exact check name/definition and index names. Assess table sizes and lock impact of regular `CREATE INDEX`, check replacement, and the token backfill.
4. Review API and migration role ownership, grants, memberships, and RLS behavior. Do not make permission changes as part of this read-only audit.
5. Review the Phase 2 recovery and payload-binding implementation and deploy compatible client behavior before enabling access-token expiry.
6. Resolve the registration-preclaim policy; the recovery secret does not prove ownership of a device UUID at initial registration.
7. Verify a restorable backup and stage the full migration sequence against a PostgreSQL/PostGIS environment using production-equivalent roles/RLS.
8. Request explicit approval before any database write. This checklist itself authorizes no migration, SQL DDL, RLS change, or grant change.

## Final status

**NO-GO / UNKNOWN for production migration at this stage.** Phase 2 recovery and payload-bound deduplication are implemented locally and tested, but `0005` has not been applied and production compatibility has not been verified. All Supabase-specific preconditions remain **UNKNOWN** until the read-only script is run and reviewed. Android recovery-secret handling and registration-preclaim policy remain outstanding.
