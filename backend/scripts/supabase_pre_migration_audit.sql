-- ContextRoute AI: read-only Supabase pre-migration audit.
-- Run in Supabase SQL Editor using an authorized read-only session.
-- This file contains SELECT statements only. Do not paste credentials here.
--
-- Before running: replace the two role-name placeholders in the "ROLE INPUT"
-- CTE below with the actual backend API and Alembic migration role names.
-- Use role names only; never paste passwords, connection strings, or tokens.
-- If the session is connected as either role, current_user/session_user are
-- also included automatically.

-- 00. Session/database identity. Does not expose connection credentials.
SELECT current_database() AS database_name,
       current_user AS current_role,
       session_user AS session_role,
       current_setting('server_version') AS postgres_version,
       to_regclass('public.alembic_version') AS alembic_version_relation;

-- 00b. PostGIS extension and installed version.
SELECT e.extname AS extension_name,
       e.extversion AS extension_version,
       n.nspname AS extension_schema
FROM pg_extension AS e
JOIN pg_namespace AS n ON n.oid = e.extnamespace
WHERE e.extname = 'postgis';

-- 01. Alembic revision. Expected pre-migration value is 0001_initial.
SELECT version_num
FROM public.alembic_version;

-- 02. Public tables and views currently present.
SELECT table_name, table_type
FROM information_schema.tables
WHERE table_schema = 'public'
ORDER BY table_name;

-- 03. All current public columns, types, nullability, defaults, and identity.
SELECT table_name,
       ordinal_position,
       column_name,
       data_type,
       udt_name,
       is_nullable,
       column_default,
       is_identity,
       identity_generation,
       is_generated,
       generation_expression
FROM information_schema.columns
WHERE table_schema = 'public'
ORDER BY table_name, ordinal_position;

-- 04. Primary keys, unique, check, and foreign-key constraints.
SELECT c.conrelid::regclass AS table_name,
       c.conname AS constraint_name,
       CASE c.contype
           WHEN 'p' THEN 'PRIMARY KEY'
           WHEN 'u' THEN 'UNIQUE'
           WHEN 'c' THEN 'CHECK'
           WHEN 'f' THEN 'FOREIGN KEY'
           WHEN 'x' THEN 'EXCLUSION'
           ELSE c.contype::text
       END AS constraint_type,
       c.convalidated AS is_validated,
       c.condeferrable AS is_deferrable,
       c.condeferred AS initially_deferred,
       CASE WHEN c.contype = 'f' THEN c.confrelid::regclass::text END
           AS referenced_table,
       pg_get_constraintdef(c.oid, true) AS definition
FROM pg_constraint AS c
JOIN pg_namespace AS n ON n.oid = c.connamespace
WHERE n.nspname = 'public'
ORDER BY c.conrelid::regclass::text, c.conname;

-- 05. Every public index, including ordered keys, predicates, and validity.
SELECT t.relname AS table_name,
       i.relname AS index_name,
       am.amname AS access_method,
       x.indisprimary AS is_primary,
       x.indisunique AS is_unique,
       x.indisvalid AS is_valid,
       x.indisready AS is_ready,
       pg_get_indexdef(x.indexrelid) AS definition,
       pg_get_expr(x.indpred, x.indrelid) AS partial_predicate
FROM pg_index AS x
JOIN pg_class AS i ON i.oid = x.indexrelid
JOIN pg_class AS t ON t.oid = x.indrelid
JOIN pg_namespace AS n ON n.oid = t.relnamespace
JOIN pg_am AS am ON am.oid = i.relam
WHERE n.nspname = 'public'
ORDER BY t.relname, i.relname;

-- 06. RLS and table ownership for every public table/partition.
SELECT n.nspname AS schema_name,
       c.relname AS table_name,
       pg_get_userbyid(c.relowner) AS table_owner,
       c.relrowsecurity AS rls_enabled,
       c.relforcerowsecurity AS force_rls
FROM pg_class AS c
JOIN pg_namespace AS n ON n.oid = c.relnamespace
WHERE n.nspname = 'public'
  AND c.relkind IN ('r', 'p')
ORDER BY c.relname;

-- 07. Every public RLS policy, including command, roles, USING, and CHECK.
SELECT schemaname,
       tablename,
       policyname,
       permissive,
       roles,
       cmd,
       qual AS using_expression,
       with_check AS with_check_expression
FROM pg_policies
WHERE schemaname = 'public'
ORDER BY tablename, policyname;

-- 08. Role attributes for standard Supabase roles, session identities,
-- and the configured API/migration roles. Password fields are not selected.
WITH role_names(role_name) AS (
    VALUES ('anon'::text),
           ('authenticated'::text),
           ('service_role'::text),
           (current_user::text),
           (session_user::text),
           ('REPLACE_WITH_BACKEND_API_ROLE'::text),
           ('REPLACE_WITH_ALEMBIC_MIGRATION_ROLE'::text)
)
SELECT DISTINCT r.rolname AS role_name,
       r.rolcanlogin AS can_login,
       r.rolsuper AS is_superuser,
       r.rolbypassrls AS bypass_rls,
       r.rolinherit AS inherits_role_privileges,
       r.rolcreaterole AS can_create_roles,
       r.rolcreatedb AS can_create_databases,
       r.rolreplication AS can_replicate,
       r.rolvaliduntil AS valid_until
FROM role_names AS wanted
JOIN pg_roles AS r ON r.rolname = wanted.role_name
ORDER BY r.rolname;

-- 09. Role membership edges involving the roles named above.
-- A migration role must be able to act as the table owner (or otherwise have
-- suitable ownership); membership and SET OPTION inform that review.
WITH role_names(role_name) AS (
    VALUES ('anon'::text),
           ('authenticated'::text),
           ('service_role'::text),
           (current_user::text),
           (session_user::text),
           ('REPLACE_WITH_BACKEND_API_ROLE'::text),
           ('REPLACE_WITH_ALEMBIC_MIGRATION_ROLE'::text)
),
selected_roles AS (
    SELECT DISTINCT r.oid, r.rolname
    FROM role_names AS wanted
    JOIN pg_roles AS r ON r.rolname = wanted.role_name
)
SELECT granted.rolname AS granted_role,
       member.rolname AS member_role,
       m.admin_option,
       m.inherit_option,
       m.set_option
FROM pg_auth_members AS m
JOIN pg_roles AS granted ON granted.oid = m.roleid
JOIN pg_roles AS member ON member.oid = m.member
WHERE EXISTS (SELECT 1 FROM selected_roles s WHERE s.oid = m.roleid)
   OR EXISTS (SELECT 1 FROM selected_roles s WHERE s.oid = m.member)
ORDER BY granted.rolname, member.rolname;

-- 10. Explicit table/sequence ACL entries, including PUBLIC (grantee_oid 0).
-- NULL ACLs are expanded to PostgreSQL's object-type defaults.
SELECT object_type,
       object_name,
       grantor,
       CASE WHEN acl.grantee = 0 THEN 'PUBLIC'
            ELSE pg_get_userbyid(acl.grantee)
       END AS grantee,
       acl.privilege_type,
       acl.is_grantable
FROM (
    SELECT 'TABLE'::text AS object_type,
           c.oid AS object_oid,
           format('%I.%I', n.nspname, c.relname) AS object_name,
           c.relowner AS owner_oid,
           c.relacl AS object_acl,
           'r'::"char" AS acl_type
    FROM pg_class AS c
    JOIN pg_namespace AS n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind IN ('r', 'p')
    UNION ALL
    SELECT 'SEQUENCE'::text,
           c.oid,
           format('%I.%I', n.nspname, c.relname),
           c.relowner,
           c.relacl,
           'S'::"char"
    FROM pg_class AS c
    JOIN pg_namespace AS n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind = 'S'
) AS objects
CROSS JOIN LATERAL aclexplode(
    COALESCE(objects.object_acl, acldefault(objects.acl_type, objects.owner_oid))
) AS acl
ORDER BY object_type, object_name, grantee, acl.privilege_type;

-- 11. Effective table privileges for existing named roles.
-- Replace both role placeholders above before relying on this section.
WITH role_names(role_name) AS (
    VALUES ('anon'::text),
           ('authenticated'::text),
           ('service_role'::text),
           (current_user::text),
           (session_user::text),
           ('REPLACE_WITH_BACKEND_API_ROLE'::text),
           ('REPLACE_WITH_ALEMBIC_MIGRATION_ROLE'::text)
),
selected_roles AS (
    SELECT DISTINCT r.rolname
    FROM role_names AS wanted
    JOIN pg_roles AS r ON r.rolname = wanted.role_name
),
public_tables AS (
    SELECT c.oid,
           c.relowner AS owner_oid,
           format('%I.%I', n.nspname, c.relname) AS table_name
    FROM pg_class AS c
    JOIN pg_namespace AS n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind IN ('r', 'p')
)
SELECT roles.rolname AS role_name,
       tables.table_name,
       pg_get_userbyid(tables.owner_oid) AS table_owner,
       pg_has_role(roles.rolname, tables.owner_oid, 'MEMBER')
           AS is_member_of_table_owner_role,
       has_table_privilege(roles.rolname, tables.oid, 'SELECT') AS can_select,
       has_table_privilege(roles.rolname, tables.oid, 'INSERT') AS can_insert,
       has_table_privilege(roles.rolname, tables.oid, 'UPDATE') AS can_update,
       has_table_privilege(roles.rolname, tables.oid, 'DELETE') AS can_delete,
       has_table_privilege(roles.rolname, tables.oid, 'TRUNCATE') AS can_truncate,
       has_table_privilege(roles.rolname, tables.oid, 'REFERENCES') AS can_reference,
       has_table_privilege(roles.rolname, tables.oid, 'TRIGGER') AS can_create_trigger
FROM selected_roles AS roles
CROSS JOIN public_tables AS tables
ORDER BY roles.rolname, tables.table_name;

-- 12. Effective sequence privileges for existing named roles.
WITH role_names(role_name) AS (
    VALUES ('anon'::text),
           ('authenticated'::text),
           ('service_role'::text),
           (current_user::text),
           (session_user::text),
           ('REPLACE_WITH_BACKEND_API_ROLE'::text),
           ('REPLACE_WITH_ALEMBIC_MIGRATION_ROLE'::text)
),
selected_roles AS (
    SELECT DISTINCT r.rolname
    FROM role_names AS wanted
    JOIN pg_roles AS r ON r.rolname = wanted.role_name
),
public_sequences AS (
    SELECT c.oid, format('%I.%I', n.nspname, c.relname) AS sequence_name
    FROM pg_class AS c
    JOIN pg_namespace AS n ON n.oid = c.relnamespace
    WHERE n.nspname = 'public'
      AND c.relkind = 'S'
)
SELECT roles.rolname AS role_name,
       sequences.sequence_name,
       has_sequence_privilege(roles.rolname, sequences.oid, 'USAGE') AS can_use,
       has_sequence_privilege(roles.rolname, sequences.oid, 'SELECT') AS can_select,
       has_sequence_privilege(roles.rolname, sequences.oid, 'UPDATE') AS can_update
FROM selected_roles AS roles
CROSS JOIN public_sequences AS sequences
ORDER BY roles.rolname, sequences.sequence_name;

-- 13. Schema/database privileges for the same roles.
WITH role_names(role_name) AS (
    VALUES ('anon'::text),
           ('authenticated'::text),
           ('service_role'::text),
           (current_user::text),
           (session_user::text),
           ('REPLACE_WITH_BACKEND_API_ROLE'::text),
           ('REPLACE_WITH_ALEMBIC_MIGRATION_ROLE'::text)
),
selected_roles AS (
    SELECT DISTINCT r.rolname
    FROM role_names AS wanted
    JOIN pg_roles AS r ON r.rolname = wanted.role_name
)
SELECT roles.rolname AS role_name,
       has_schema_privilege(roles.rolname, 'public', 'USAGE') AS public_schema_usage,
       has_schema_privilege(roles.rolname, 'public', 'CREATE') AS public_schema_create,
       has_database_privilege(roles.rolname, current_database(), 'CONNECT') AS database_connect,
       has_database_privilege(roles.rolname, current_database(), 'CREATE') AS database_create,
       has_database_privilege(roles.rolname, current_database(), 'TEMP') AS database_temp
FROM selected_roles AS roles
ORDER BY roles.rolname;

-- 14. Migration preconditions: PASS means an expected object state matches.
-- A FAIL means stop before applying that revision. UNKNOWN means the revision
-- has not reached that predecessor stage yet (deferred), or the state is
-- otherwise not safely established; re-run after the parent revision is met.
WITH prerequisites(revision, prerequisite, object_kind, table_name, object_name) AS (
    VALUES
      ('0002_guest_sync', 'Alembic is at parent revision 0001_initial', 'REVISION_PARENT', NULL, '0001_initial'),
      ('0002_guest_sync', 'device_installations exists', 'TABLE_EXISTS', 'device_installations', NULL),
      ('0002_guest_sync', 'saved_places exists', 'TABLE_EXISTS', 'saved_places', NULL),
      ('0002_guest_sync', 'hazard_reports exists', 'TABLE_EXISTS', 'hazard_reports', NULL),
      ('0002_guest_sync', 'sync_events exists', 'TABLE_EXISTS', 'sync_events', NULL),
      ('0002_guest_sync', 'device_installations.token_hash is absent', 'COLUMN_ABSENT', 'device_installations', 'token_hash'),
      ('0002_guest_sync', 'saved_places.version is absent', 'COLUMN_ABSENT', 'saved_places', 'version'),
      ('0002_guest_sync', 'hazard_reports.source is absent', 'COLUMN_ABSENT', 'hazard_reports', 'source'),
      ('0002_guest_sync', 'hazard_reports.idempotency_key is absent', 'COLUMN_ABSENT', 'hazard_reports', 'idempotency_key'),
      ('0002_guest_sync', 'sync_events.client_event_id is absent', 'COLUMN_ABSENT', 'sync_events', 'client_event_id'),
      ('0002_guest_sync', 'hazard idempotency index name is unused', 'INDEX_ABSENT', 'hazard_reports', 'uq_hazard_reports_device_idempotency'),
      ('0002_guest_sync', 'hazard submission index name is unused', 'INDEX_ABSENT', 'hazard_reports', 'ix_hazard_reports_device_submitted'),
      ('0002_guest_sync', 'sync event unique constraint name is unused', 'CONSTRAINT_ABSENT', 'sync_events', 'uq_sync_events_device_client_event'),
      ('0002_guest_sync', 'sync event unique index name is unused', 'INDEX_ABSENT', 'sync_events', 'uq_sync_events_device_client_event'),
      ('0002_guest_sync', 'sync pending index name is unused', 'INDEX_ABSENT', 'sync_events', 'ix_sync_events_device_pending'),
      ('0003_preference_tombstones', 'Alembic is at parent revision 0002_guest_sync', 'REVISION_PARENT', NULL, '0002_guest_sync'),
      ('0003_preference_tombstones', 'user_preferences exists', 'TABLE_EXISTS', 'user_preferences', NULL),
      ('0003_preference_tombstones', 'user_preferences.deleted_at is absent', 'COLUMN_ABSENT', 'user_preferences', 'deleted_at'),
      ('0004_device_token_lifecycle', 'Alembic is at parent revision 0003_preference_tombstones', 'REVISION_PARENT', NULL, '0003_preference_tombstones'),
      ('0004_device_token_lifecycle', 'device_installations exists', 'TABLE_EXISTS', 'device_installations', NULL),
      ('0004_device_token_lifecycle', 'place_categories exists', 'TABLE_EXISTS', 'place_categories', NULL),
      ('0004_device_token_lifecycle', 'saved_places exists', 'TABLE_EXISTS', 'saved_places', NULL),
      ('0004_device_token_lifecycle', 'hazard_status_history exists', 'TABLE_EXISTS', 'hazard_status_history', NULL),
      ('0004_device_token_lifecycle', 'device_installations.token_hash exists after 0002', 'COLUMN_EXISTS_AFTER_PARENT', 'device_installations', 'token_hash'),
      ('0004_device_token_lifecycle', 'device_installations.token_expires_at is absent', 'COLUMN_ABSENT', 'device_installations', 'token_expires_at'),
      ('0004_device_token_lifecycle', 'saved_places.deleted_at exists from 0001', 'COLUMN_EXISTS', 'saved_places', 'deleted_at'),
      ('0004_device_token_lifecycle', 'place_categories index name is unused', 'INDEX_ABSENT', 'place_categories', 'ix_place_categories_parent_id'),
      ('0004_device_token_lifecycle', 'saved_places index name is unused', 'INDEX_ABSENT', 'saved_places', 'ix_saved_places_place_id'),
      ('0004_device_token_lifecycle', 'hazard history index name is unused', 'INDEX_ABSENT', 'hazard_status_history', 'ix_hazard_status_history_hazard_id'),
      ('0004_device_token_lifecycle', 'saved_places_check matches a supported migration definition', 'CHECK_SUPPORTED', 'saved_places', 'saved_places_check'),
      ('0005_device_recovery_payload_hash', 'Alembic is at parent revision 0004_device_token_lifecycle', 'REVISION_PARENT', NULL, '0004_device_token_lifecycle'),
      ('0005_device_recovery_payload_hash', 'device_installations exists', 'TABLE_EXISTS', 'device_installations', NULL),
      ('0005_device_recovery_payload_hash', 'sync_events exists', 'TABLE_EXISTS', 'sync_events', NULL),
      ('0005_device_recovery_payload_hash', 'device_installations.recovery_token_hash is absent', 'COLUMN_ABSENT', 'device_installations', 'recovery_token_hash'),
      ('0005_device_recovery_payload_hash', 'sync_events.request_hash is absent', 'COLUMN_ABSENT', 'sync_events', 'request_hash')
),
constraint_definitions AS (
    SELECT c.conname,
           c.conrelid,
           regexp_replace(
               lower(pg_get_constraintdef(c.oid)),
               '[()[:space:]]',
               '',
               'g'
           ) AS normalized_definition
    FROM pg_constraint AS c
    JOIN pg_namespace AS n ON n.oid = c.connamespace
    WHERE n.nspname = 'public'
      AND c.contype = 'c'
)
SELECT p.revision,
       p.prerequisite,
       CASE p.object_kind
           WHEN 'REVISION_PARENT' THEN
               CASE
                   WHEN (SELECT count(*) FROM public.alembic_version) <> 1
                       THEN 'FAIL'
                   WHEN (SELECT version_num FROM public.alembic_version LIMIT 1) = p.object_name
                       THEN 'PASS'
                   WHEN p.revision = '0003_preference_tombstones'
                        AND (SELECT version_num FROM public.alembic_version LIMIT 1) = '0001_initial'
                       THEN 'UNKNOWN'
                   WHEN p.revision = '0004_device_token_lifecycle'
                        AND (SELECT version_num FROM public.alembic_version LIMIT 1)
                            IN ('0001_initial', '0002_guest_sync')
                       THEN 'UNKNOWN'
                   WHEN p.revision = '0005_device_recovery_payload_hash'
                        AND (SELECT version_num FROM public.alembic_version LIMIT 1)
                            IN ('0001_initial', '0002_guest_sync', '0003_preference_tombstones')
                       THEN 'UNKNOWN'
                   ELSE 'FAIL'
               END
           WHEN 'TABLE_EXISTS' THEN
               CASE WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NOT NULL
                    THEN 'PASS' ELSE 'FAIL' END
           WHEN 'COLUMN_ABSENT' THEN
               CASE WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NULL
                    THEN 'FAIL'
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM information_schema.columns AS col
                        WHERE col.table_schema = 'public'
                          AND col.table_name = p.table_name
                          AND col.column_name = p.object_name
                    )
                    THEN 'PASS' ELSE 'FAIL' END
           WHEN 'COLUMN_EXISTS' THEN
               CASE WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NOT NULL
                          AND EXISTS (
                              SELECT 1
                              FROM information_schema.columns AS col
                              WHERE col.table_schema = 'public'
                                AND col.table_name = p.table_name
                                AND col.column_name = p.object_name
                          )
                    THEN 'PASS' ELSE 'FAIL' END
           WHEN 'COLUMN_EXISTS_AFTER_PARENT' THEN
               CASE
                   WHEN (SELECT version_num FROM public.alembic_version LIMIT 1)
                        IN ('0001_initial', '0002_guest_sync')
                       THEN 'UNKNOWN'
                   WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NOT NULL
                        AND EXISTS (
                            SELECT 1
                            FROM information_schema.columns AS col
                            WHERE col.table_schema = 'public'
                              AND col.table_name = p.table_name
                              AND col.column_name = p.object_name
                        )
                       THEN 'PASS'
                   ELSE 'FAIL'
               END
           WHEN 'INDEX_ABSENT' THEN
               CASE WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NULL
                    THEN 'FAIL'
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM pg_class AS idx
                        JOIN pg_namespace AS ns ON ns.oid = idx.relnamespace
                        WHERE ns.nspname = 'public'
                          AND idx.relname = p.object_name
                          AND idx.relkind IN ('i', 'I')
                    )
                    THEN 'PASS' ELSE 'FAIL' END
           WHEN 'CONSTRAINT_ABSENT' THEN
               CASE WHEN to_regclass('public.' || quote_ident(p.table_name)) IS NULL
                    THEN 'FAIL'
                    WHEN NOT EXISTS (
                        SELECT 1
                        FROM pg_constraint AS con
                        JOIN pg_class AS tbl ON tbl.oid = con.conrelid
                        JOIN pg_namespace AS ns ON ns.oid = tbl.relnamespace
                        WHERE ns.nspname = 'public'
                          AND tbl.relname = p.table_name
                          AND con.conname = p.object_name
                    )
                    THEN 'PASS' ELSE 'FAIL' END
           WHEN 'CHECK_SUPPORTED' THEN
               CASE WHEN EXISTS (
                        SELECT 1
                        FROM constraint_definitions AS def
                        WHERE def.conname = p.object_name
                          AND def.conrelid = to_regclass('public.' || quote_ident(p.table_name))
                          AND def.normalized_definition IN (
                              'checkplace_idisnotnullorcustom_locationisnotnull',
                              'checkplace_idisnotnullorcustom_locationisnotnullordeleted_atisnotnull'
                          )
                    )
                    THEN 'PASS' ELSE 'FAIL' END
           ELSE 'UNKNOWN'
       END AS status
FROM prerequisites AS p
ORDER BY p.revision, p.prerequisite;

-- 15. Baseline revision prerequisite. Expected before the chain is 0001_initial.
SELECT CASE
           WHEN to_regclass('public.alembic_version') IS NULL THEN 'FAIL'
           WHEN (SELECT count(*) FROM public.alembic_version) <> 1 THEN 'FAIL'
           WHEN (SELECT version_num FROM public.alembic_version LIMIT 1) = '0001_initial'
               THEN 'PASS'
           ELSE 'FAIL'
       END AS status,
       CASE
           WHEN to_regclass('public.alembic_version') IS NULL
               THEN 'public.alembic_version is missing'
           ELSE (SELECT string_agg(version_num, ', ' ORDER BY version_num)
                 FROM public.alembic_version)
       END AS observed_revision,
       'Expected exactly one revision row at 0001_initial before applying 0002-0005'
           AS expected_state;

-- 16. Explicitly report check constraints and physical names compared with
-- local 0001/ORM expectations. Review all returned definitions before release.
SELECT c.conrelid::regclass AS table_name,
       c.conname AS actual_constraint_name,
       pg_get_constraintdef(c.oid, true) AS actual_definition,
       CASE
           WHEN c.conrelid = 'public.emergency_facilities'::regclass
                AND c.contype = 'c'
               THEN 'ORM expects emergency_facilities_verification_status_check'
           WHEN c.conrelid = 'public.hazard_reports'::regclass
                AND c.contype = 'c'
               THEN 'ORM expects hazard_reports_status_check'
           WHEN c.conrelid = 'public.data_import_runs'::regclass
                AND c.contype = 'c'
               THEN 'ORM expects data_import_runs_status_check'
           WHEN c.conrelid = 'public.saved_places'::regclass
                AND c.contype = 'c'
               THEN '0004 requires saved_places_check'
           ELSE NULL
       END AS local_name_expectation
FROM pg_constraint AS c
WHERE c.connamespace = 'public'::regnamespace
  AND c.contype = 'c'
ORDER BY table_name, actual_constraint_name;
