

## Route cache identity (current Valhalla contract)

The existing `provider_cache_entries` table is reused; no new migration is required for the Valhalla route-cache implementation. Its `cache_key` is a SHA-256 identity over provider, Valhalla endpoint, engine version, graph version, origin/destination, costing request, alternatives and canonicalized travel-context preferences. `expires_at` enforces TTL. `force_refresh=true` bypasses persistent and in-process route cache reads and replaces the entry after a successful provider response. A graph refresh must use a new `CONTEXTROUTE_VALHALLA_GRAPH_VERSION`; old graph entries cannot match the new key.
# ContextRoute AI — Database Schema Specification

This document provides a comprehensive overview of the PostgreSQL database schema for the **ContextRoute AI** backend, incorporating the PostGIS extension for spatial queries.

---

## 1. Architectural Overview & PostGIS Spatial Design

- **RDBMS Engine:** PostgreSQL 15+ (Hosted on Supabase).
- **Spatial Extension:** PostGIS (`CREATE EXTENSION IF NOT EXISTS postgis;`).
- **Spatial Coordinate Reference System (SRID):** `SRID 4326` (WGS 84 GPS latitude/longitude format).
- **Spatial Data Type:** `Geography(POINT, 4326)` for native spatial index support and geodesic distance calculations in meters/kilometers.
- **Naming Conventions:** Explicit `MetaData` naming rules (`pk_*`, `fk_*`, `uq_*`, `ck_*`, `ix_*`).
- **Primary Keys:** UUID v4 (`uuid_generate_v4()`).

---

## 2. Table Specifications & Relationships

```
+------------------------+        +--------------------------+
|     guest_sessions     | <----- |   guest_session_tokens   |
+------------------------+        +--------------------------+
  |    |    |    |    |
  |    |    |    |    +---------> |     user_preferences     |
  |    |    |    |
  |    |    |    +--------------> |       saved_places       |
  |    |    |
  |    |    +-------------------> |     recent_searches      |
  |    |
  |    +------------------------> |      hazard_reports      |
  |                               +--------------------------+
  |                                            |
  |                                            v
  |                               +--------------------------+
  |                               |  hazard_status_history   |
  |                               +--------------------------+
  |
  +-----------------------------> |   offline_sync_records   |
                                  +--------------------------+
```

### 2.1 Guest Session & Auth Tables
- **`guest_sessions`**: Tracks anonymous guest device installations.
  - Columns: `id` (UUID PK), `installation_id` (VARCHAR UNIQUE), `recovery_secret_hash` (VARCHAR), `device_info`, `app_version`, `is_revoked`, `created_at`, `updated_at`, `last_active_at`, `expires_at`.
- **`guest_session_tokens`**: Stores active and historical guest token hashes for session security and token rotation.
  - Columns: `id` (UUID PK), `session_id` (FK `guest_sessions.id` CASCADE), `token_hash` (VARCHAR(64) UNIQUE), `is_active`, `created_at`, `expires_at`, `revoked_at`.

### 2.2 User Preference & Saved Places
- **`user_preferences`**: One-to-one travel preferences per guest session.
  - Columns: `id` (UUID PK), `session_id` (FK `guest_sessions.id` CASCADE UNIQUE), `selected_purpose`, `travelling_with` (JSONB), `assistance_requirements` (JSONB), `selected_vehicle`, `route_preferences` (JSONB), `created_at`, `updated_at`.
  - *Privacy Rule:* No user names, phone numbers, or emergency contacts are stored in this table or anywhere on the backend.
- **`saved_places`**: User's saved travel destinations with optional notes.
  - Columns: `id` (UUID PK), `session_id` (FK `guest_sessions.id` CASCADE), `destination_id` (VARCHAR), `user_note` (TEXT), `created_at`, `updated_at`.
  - *Constraint:* `UNIQUE(session_id, destination_id)`.

### 2.3 Search & Hazard Reporting Tables
- **`recent_searches`**: Search history log.
  - Columns: `id` (UUID PK), `session_id` (FK CASCADE), `entry_id` (VARCHAR UNIQUE), `kind` (CHECK in `START_LOCATION`, `DESTINATION`, `ROUTE_PAIR`), `primary_label`, `secondary_label`, `latitude`, `longitude`, `start_label`, `start_lat`, `start_lon`, `destination_id`, `timestamp_millis`, `created_at`.
- **`hazard_reports`**: Crowd-sourced road hazard reports.
  - Columns: `id` (UUID PK), `report_id` (VARCHAR UNIQUE), `client_report_id` (VARCHAR UNIQUE), `session_id` (FK SET NULL), `hazard_type`, `description`, `latitude`, `longitude`, `geom` (`Geography(POINT, 4326)` GIST Indexed), `location_name`, `photo_path`, `status` (CHECK in `ACTIVE`, `RESOLVED`, `DISMISSED`), `sync_status_label`, `created_at_millis`, `resolved_at_millis`, `created_at`, `updated_at`.
- **`hazard_status_history`**: Audit trail of hazard status transitions.
  - Columns: `id` (UUID PK), `hazard_id` (FK CASCADE), `changed_by_session_id` (FK SET NULL), `previous_status`, `new_status`, `reason`, `changed_at`.
- **`offline_sync_records`**: Idempotency tracker for batch offline hazard report synchronization.
  - Columns: `id` (UUID PK), `session_id` (FK CASCADE), `client_report_id`, `entity_type`, `server_entity_id`, `sync_status`, `synced_at`.
  - *Constraint:* `UNIQUE(session_id, entity_type, client_report_id)`.

### 2.4 Catalog Reference & Cache Tables
- **`destinations`**: Indian travel landmark directory.
  - Columns: `id` (UUID PK), `destination_id` (VARCHAR UNIQUE), `destination_name`, `category_id`, `additional_categories` (JSONB), `city`, `state`, `region`, `short_introduction`, `description`, `highlights` (JSONB), `latitude`, `longitude`, `geom` (`Geography(POINT, 4326)` GIST Indexed), `nearby_attractions` (JSONB), `travel_notes`, `is_featured`, `is_family_friendly`, `created_at`, `updated_at`.
- **`nearby_places`**: Essential facilities (Hospitals, Food, Fuel, Parking, Attractions).
  - Columns: `id` (UUID PK), `place_id` (VARCHAR UNIQUE), `name`, `category`, `address`, `city`, `state`, `latitude`, `longitude`, `geom` (`Geography(POINT, 4326)` GIST Indexed), `linked_destination_id`, `facility_note`, `created_at`.
- **`emergency_facilities`**: Verified emergency facilities (Hospitals, Police, First Aid).
  - Columns: `id` (UUID PK), `facility_id` (VARCHAR UNIQUE), `name`, `type`, `address`, `city`, `state`, `latitude`, `longitude`, `geom` (`Geography(POINT, 4326)` GIST Indexed), `phone_number`, `operating_hours_note`, `created_at`.
- **`provider_cache_entries`**: Cache layer for third-party OSRM / Nominatim provider responses.
  - Columns: `id` (UUID PK), `cache_key` (VARCHAR UNIQUE), `provider_name`, `endpoint_type`, `response_payload` (JSONB), `created_at`, `expires_at`.

---
*End of Database Schema Specification.*


## Route cache identity (current Valhalla contract)

The existing `provider_cache_entries` table from migration `0006_provider_cache_entries` is reused; the route cache requires migration 0006 to be applied. Its SHA-256 `cache_key` includes provider, Valhalla endpoint, engine version, graph version, origin/destination, costing request, alternatives and canonicalized travel-context preferences. `expires_at` enforces TTL. `force_refresh=true` bypasses persistent and in-process route cache reads and replaces the entry after a successful provider response. A graph refresh must use a new `CONTEXTROUTE_VALHALLA_GRAPH_VERSION`; old graph entries cannot match the new key. Migration 0007 also adds the runtime guest/hazard/search schema used by current repositories.
