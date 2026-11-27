# Live read-only update — 2026-11-28

A fresh read-only Supabase connector inspection found **two active ContextRoute projects**. The repository's `backend/.env.example` references `idtcbgpujqiyimdvtpgg`, but a second active project `bwjvewoprbebaaeoeozn` also exists. No project was modified.

| Field | `idtcbgpujqiyimdvtpgg` (ContextRouteaAi) | `bwjvewoprbebaaeoeozn` (ContextRoute-AI) |
|---|---:|---:|
| Region | ap-south-1 | ap-southeast-1 |
| Status | ACTIVE_HEALTHY | ACTIVE_HEALTHY |
| PostgreSQL / PostGIS | 17.12 / 3.3.7 | 17.12 / 3.3.7 |
| Alembic revision | `0005_device_recovery_hash` | `0005_device_recovery_hash` |
| `provider_cache_entries` | absent | absent |
| `guest_sessions` / `recent_searches` | absent / absent | absent / absent |
| Public tables / RLS-enabled | 14 / 13 | 14 / 14 |
| Public RLS policies | 0 | 0 |
| Device installations | 5 | 2 |
| Hazard reports | 0 | 2 |
| Places / emergency facilities | 0 / 0 | 0 / 0 |

Both connections currently report `current_user=session_user=postgres`, `rolbypassrls=true`, `rolcreatedb=true`, `rolcreaterole=true`, database CREATE and public-schema CREATE. This is not an acceptable least-privilege runtime/migration separation. The repository sample URL points to the first project, but the second live project makes target selection ambiguous.

The current code migration head is `0007_runtime_model_compatibility`; both live projects are still at 0005. Migration 0006 is required for `provider_cache_entries`; migration 0007 adds `guest_sessions`, `guest_session_tokens`, `recent_searches`, and runtime hazard/saved-place compatibility columns including `geom`. These are not present in either live schema.

**Decision: NO DDL/DML/migration was executed.** Do not apply 0006/0007 until the user explicitly confirms the target project and the runtime/migration role and RLS architecture are resolved. This is necessary to avoid altering the wrong active project and to avoid expanding an already overprivileged `postgres` runtime. CI PostgreSQL/PostGIS migration tests remain the safe verification environment for this branch.

---

# ContextRoute AI — Phase 3 Supabase Pre-Migration Reconciliation

**Status:** Read-only reconciliation; stop before production migration  
**As-of:** 2026-11-25  
**Live facts:** Read-only catalog inspection through the configured workspace connection; version/revision matched the user-supplied fingerprint  
**Safety:** SELECT-only catalog queries were run. No DDL, DML, privilege change, migration, reset, or stamp was performed. No URL or credential was printed.

## Executive summary

The configured connection reported PostgreSQL 17.12, PostGIS 3.3.7, and Alembic revision `0004_device_token_lifecycle`, matching the user-supplied live fingerprint. The local Alembic graph is linear through `0005_device_recovery_hash`, and `0005` directly names `0004_device_token_lifecycle` as its parent. The live `saved_places_check` has the expected soft-delete condition.

This is **not a production GO**. The configured connection is `postgres`, which owns every public table, has `BYPASSRLS`, all table privileges including `TRUNCATE`, `CREATE` on schema/database, and is used by both FastAPI and Alembic in local configuration. No separate migration credential/role exists in source. This is a material least-privilege blocker.

RLS is enabled on all 14 public tables; FORCE RLS is false on all 14; there are no policies. `anon` and `authenticated` have no effective table privileges, and no explicit PUBLIC table grants were found. `service_role` and `postgres` have `BYPASSRLS`. A backend role that is neither owner nor bypass role would be denied by RLS without policies even if granted table privileges. The current `postgres` runtime bypasses these controls and has owner-level rights, so RLS does not contain application mistakes.

## PASS / FAIL / UNKNOWN / PENDING matrix

| Area | Status | Evidence / interpretation |
|---|---|---|
| PostgreSQL version | **PASS** (read-only query) | PostgreSQL 17.12 |
| PostGIS version | **PASS** (read-only query) | PostGIS 3.3.7 |
| Current Alembic revision | **PASS** (read-only query) | `0004_device_token_lifecycle` |
| Local revision graph | **PASS** (verified locally) | `0001_initial` → `0002_guest_sync` → `0003_preference_tombstones` → `0004_device_token_lifecycle` → `0005_device_recovery_hash` |
| `0005` parent revision | **PASS** (verified locally) | `down_revision = "0004_device_token_lifecycle"`, matching the supplied live revision |
| `saved_places_check` soft-delete predicate | **PASS** (read-only query) | Exact name, validated constraint, predicate includes `deleted_at IS NOT NULL`. |
| Three disputed check names and expressions | **PASS** (read-only query) | Live names and definitions match the ORM declarations. This contradicts the supplied mismatch statement; the mismatch was not reproduced on the configured connection. |
| App tables/columns through 0004 vs ORM | **PASS** with expected 0005 delta | 13/13 application tables match. Columns, nullability, defaults, and non-spatial types match except the two columns expected from pending 0005. Six geography columns are `geography(Point,4326)` as modeled. |
| `0005` recovery/request-hash columns are absent | **PASS** (read-only query) | Both columns are absent from live schema; no conflicting column names found. |
| Foreign-key indexes expected by 0002/0004 | **PASS** (read-only query) | Five expected indexes are present, valid, ready, and have expected keys/predicate. |
| RLS enabled on all 14 public tables | **PASS** (read-only query) | All enabled. |
| FORCE RLS state | **PASS** (read-only query) | False on all 14 tables. |
| Public-schema RLS policies | **PASS** as observed state | Zero policies. Default-deny affects non-owner/non-BYPASSRLS roles. |
| `anon` / `authenticated` table privileges | **PASS** (read-only query) | No effective table privileges; no explicit PUBLIC ACL grants found. |
| `postgres` / `service_role` BYPASSRLS | **PASS** (read-only query) | Both bypass RLS; postgres owns all 14 tables. |
| Actual configured FastAPI role | **FAIL** for least privilege | `current_user` and `session_user` are `postgres`; it owns all public tables, has BYPASSRLS, and broad DDL/DML privileges. |
| Separate Alembic migration role | **FAIL** | No separate URL/role in source; Alembic also uses `CONTEXTROUTE_DATABASE_URL` and is currently `postgres`. |
| Required migration privileges | **PASS**, but overprivileged | Current postgres principal can perform required DDL, but is not acceptably separated from runtime and has excessive powers. |
| RLS-compatible least-privilege runtime design | **PENDING** | Must select and validate a non-owner, non-BYPASSRLS runtime plus policies, or explicitly approve a trusted-service bypass architecture. |
| Safe production migration readiness | **FAIL / NO-GO** | Runtime role, role separation, RLS architecture, and release compatibility are unresolved despite schema preconditions passing. |

`PASS` rows are from read-only queries through the configured workspace connection, except where labeled local. Target identity was matched by server version, PostGIS version, and Alembic revision; no project identifier/host was printed. `PENDING` means a decision or validation step remains. Do not treat unknown or pending rows as pass.

## Revision and migration review

### Complete local Alembic graph

| Revision | Parent | Purpose |
|---|---|---|
| `0001_initial` | base | Initial PostGIS schema |
| `0002_guest_sync` | `0001_initial` | Guest token hash, saved-place version, hazard provenance/idempotency, sync event idempotency |
| `0003_preference_tombstones` | `0002_guest_sync` | Adds `user_preferences.deleted_at` |
| `0004_device_token_lifecycle` | `0003_preference_tombstones` | Token expiry/backfill, guarded saved-place check change, three FK indexes |
| `0005_device_recovery_hash` | `0004_device_token_lifecycle` | Nullable recovery-token hash and sync request hash |

Local `alembic heads` reports a single head, `0005_device_recovery_hash`. Local `alembic history --verbose` confirms the parent relationship. Live Alembic is reported at 0004, so `0005` is the next local revision. No upgrade command was run.

### `0004_device_token_lifecycle`

The migration adds nullable `token_expires_at`, assigns existing non-null token hashes a 90-day expiration when absent, verifies the exact `saved_places_check` name and one of two normalized expressions, expands the check to allow tombstones, then creates three ordinary non-concurrent indexes. Downgrade intentionally raises.

The live `saved_places_check` condition is expected. Since live revision is already 0004, the migration is historical, not a pending operation. All three 0004 indexes are present and valid. No attempt should be made to rerun 0004.

### `0005_device_recovery_hash`

The migration adds two nullable `VARCHAR(64)` columns, without defaults or row updates:

- `device_installations.recovery_token_hash`
- `sync_events.request_hash`

**Locking:** PostgreSQL takes an `ACCESS EXCLUSIVE` table lock for each `ALTER TABLE`. On PostgreSQL 17, adding nullable columns with no default is metadata-only and does not rewrite existing heap rows. The lock is usually brief once acquired, but can wait behind long transactions and then queue/block other requests. Measure table activity and schedule the migration appropriately.

**Upgrade data loss:** No existing rows are deleted or rewritten. Existing devices receive no recovery hash; they must enroll one during an authenticated rotation after this revision is installed. Existing sync events receive no request hash because their original event payloads were not stored. New code treats a NULL legacy hash as unverifiable and returns conflict on replay rather than claiming it is identical.

**Compatibility:** Old code ignores the new columns and can continue operating against the expanded schema. It does not compare request hashes, however. To guarantee payload-bound replay behavior, deploy the migration first, then drain old backend handlers before enabling the new behavior. New code requires both columns and must not be deployed before the migration. Android does not yet securely provision or persist the recovery token.

**Rollback:** `downgrade()` intentionally raises. Removing either column later would discard recovery enrollment or request-hash history. Use a separately reviewed forward correction if needed; do not downgrade.

**Operational status:** Offline rendering verifies SQL shape only. It does not prove runtime-role DDL rights, production lock duration, live column absence, or migration success.

## ORM and physical constraint names

The three local checks are declared in `0001_initial` inline on one column each:

- `emergency_facilities.verification_status`
- `hazard_reports.status`
- `data_import_runs.status`

The supplied finding that names differ was not reproduced: the configured connection returned `emergency_facilities_verification_status_check`, `hazard_reports_status_check`, and `data_import_runs_status_check`, with expressions matching ORM metadata. No schema rename or metadata correction is indicated. These physical names are generated from the column-level checks in `0001`. `saved_places_check` is also present and validated with the required tombstone predicate.

## Database identity, grants, and RLS

### What source establishes

- FastAPI creates its SQLAlchemy engine from `settings.database_url`.
- Alembic `env.py` also uses `settings.database_url`.
- The settings field is sourced from `CONTEXTROUTE_DATABASE_URL`.
- There is no separate `CONTEXTROUTE_MIGRATION_DATABASE_URL` or migration-specific role setting in the inspected source.
- The configured workspace connection returned `current_user = session_user = postgres`. No credential, URL, or host was printed. Verify that this is the intended production principal before relying on this result for another deployment.

Thus, local configuration currently couples runtime and migration identity. The role used by the inspected workspace configuration is **postgres** for both FastAPI and Alembic; a distinct migration role is **not configured locally**.

The inspected principal is `rolsuper = false`, `rolbypassrls = true`, `rolcanlogin = true`; all public tables are owned by `postgres`. It has SELECT/INSERT/UPDATE/DELETE/TRUNCATE on all 14 public tables, `public` schema USAGE and CREATE, database CONNECT, CREATE, and TEMP. This principal is far more powerful than required for request serving.

### Least-privilege architecture recommendation

1. Keep Supabase Data API roles `anon` and `authenticated` without direct application-table grants, preserving the reported API boundary.
2. Create separate credentials/principals for:
   - a runtime API role with only required table/schema/database rights and no DDL;
   - a migration role with temporary/controlled ownership or DDL rights, not used by request handlers.
3. Do not use `postgres` or a broad `service_role` BYPASSRLS credential as the routine guest API role unless a consciously approved trusted-service architecture accepts database-enforced tenant isolation being bypassed. Their bypass means RLS alone will not contain a missing device predicate.
4. For a database-enforced guest boundary, use a runtime role that is not owner and does not have `BYPASSRLS`, plus reviewed RLS policies. After validating the guest bearer token, the API can set a transaction-local device context and policies can compare row ownership to that context. Ensure every request transaction initializes it, do not persist a session-scoped value in the pool, and treat this as defense in depth: a role able to set arbitrary custom context can spoof it if SQL injection or arbitrary SQL is available.
5. Grant only the operations needed by API routes. Catalog data should be read-only. Guest state should be constrained to the authenticated device. Hazard status moderation should use a separately controlled path/role or approved database function, not unrestricted guest `UPDATE`.
6. If a deliberately trusted backend uses a BYPASSRLS role instead, explicitly record that row isolation is entirely application-enforced, harden parameterized SQL/access reviews, and keep that secret exclusively server-side. Do not assume `service_role` is least privilege.
7. Leave migration RLS/grants unchanged pending separate approved SQL. This report proposes architecture only; it creates no policies or grants.

The existing no-policy RLS posture is fail-closed for ordinary non-owner/non-bypass roles. It blocks direct Data API access for anon/authenticated, as intended. It is incompatible with ordinary FastAPI table access unless the role owns tables, has BYPASSRLS, or later receives suitable policies. Current FastAPI access succeeds by using the table owner/BYPASSRLS role; replace this with an explicitly designed runtime principal before release.

## Remaining verification before a migration decision

The configured connection has already been queried read-only. Before treating those results as production approval, independently confirm the target project and resolve the remaining role/design gates:

1. Confirm the deployment project is the same one as the configured workspace connection. The matching PostgreSQL/PostGIS versions and Alembic revision are not a unique project identifier.
2. Identify the intended production runtime and migration principals. The inspected principal was `postgres`; local source configures both FastAPI and Alembic through the same URL setting, and no separate migration principal is configured.
3. Design and approve the least-privilege runtime and migration roles and the guest-scoped RLS architecture. Validate effective privileges and ownership for the intended principals before changing configuration or grants.
4. Re-run the SELECT-only audit script against the explicitly confirmed target and review all result sections, including table/sequence ACLs, constraints, indexes, RLS/FORCE RLS, policies, revision, and the 0005 preconditions.
5. Separately verify backup/restore readiness, acceptable lock window, staging rehearsal, and client/server rollout compatibility.

The companion [pre-migration checklist](supabase_pre_migration_checklist.md) is updated with live query results and remaining UNKNOWNs. The repository's full SELECT-only audit script was not executed; equivalent read-only catalog SELECTs were run through the configured workspace connection.

## Local validation

Run locally without connecting to a database:

- Alembic graph: passed; one head `0005_device_recovery_hash`, parent `0004_device_token_lifecycle`.
- Offline SQL generation from `0001_initial` through head: passed. This is static SQL rendering, not production verification.
- Backend tests: **53 passed**, one Starlette/httpx deprecation warning.
- `mypy app`: passed, no issues in 28 source files; `pip check` and Python compilation passed.
- Alembic offline SQL generation from `0001_initial` through `0005_device_recovery_hash`: passed; no migration was executed.
- `git diff --check`: passed.

## Decision

**NO-GO / PENDING for production migration.** The inspected schema through 0004 matches local migration/model expectations, the two 0005 columns are absent, and the 0004 FK indexes/check preconditions are present. However, FastAPI and Alembic currently share the `postgres` owner/BYPASSRLS principal, no separate migration identity exists, and the no-policy RLS posture does not provide row isolation to that principal. Choose and validate a least-privilege runtime/migration architecture and deployment sequence before migration. No production migration or database change was performed.
