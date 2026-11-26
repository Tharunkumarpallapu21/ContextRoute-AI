"""Initial PostGIS-backed ContextRoute schema."""
from alembic import op

revision = "0001_initial_schema"
down_revision = None
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.execute("CREATE EXTENSION IF NOT EXISTS postgis")
    op.execute("""CREATE TABLE place_categories (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), slug VARCHAR(80) UNIQUE NOT NULL,
        name VARCHAR(160) NOT NULL, parent_id UUID REFERENCES place_categories(id),
        icon_key VARCHAR(100), is_active BOOLEAN NOT NULL DEFAULT TRUE,
        sort_order INTEGER NOT NULL DEFAULT 0, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())""")
    op.execute("""CREATE TABLE places (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), source VARCHAR(80) NOT NULL,
        source_id VARCHAR(180) NOT NULL, name TEXT NOT NULL, description TEXT,
        category_id UUID REFERENCES place_categories(id), location GEOGRAPHY(POINT,4326) NOT NULL,
        address JSONB NOT NULL DEFAULT '{}'::jsonb, phone VARCHAR(80), website TEXT,
        properties JSONB NOT NULL DEFAULT '{}'::jsonb, is_active BOOLEAN NOT NULL DEFAULT TRUE,
        source_updated_at TIMESTAMPTZ, imported_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        UNIQUE(source,source_id))""")
    op.execute("CREATE INDEX ix_places_location ON places USING GIST(location)")
    op.execute("CREATE INDEX ix_places_category_active ON places(category_id,is_active)")
    op.execute("""CREATE TABLE emergency_facilities (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), source VARCHAR(80) NOT NULL,
        source_id VARCHAR(180) NOT NULL, name TEXT NOT NULL, facility_type VARCHAR(80) NOT NULL,
        location GEOGRAPHY(POINT,4326) NOT NULL, address JSONB NOT NULL DEFAULT '{}'::jsonb,
        phone VARCHAR(80), verification_status VARCHAR(32) NOT NULL DEFAULT 'unverified'
          CHECK(verification_status IN ('unverified','pending','verified','rejected')),
        last_verified_at TIMESTAMPTZ, source_updated_at TIMESTAMPTZ,
        imported_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), UNIQUE(source,source_id))""")
    op.execute("CREATE INDEX ix_emergency_facilities_location ON emergency_facilities USING GIST(location)")
    op.execute("""CREATE TABLE device_installations (
        id UUID PRIMARY KEY, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        last_seen_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), app_version VARCHAR(40),
        platform VARCHAR(30) NOT NULL DEFAULT 'android', revoked_at TIMESTAMPTZ)""")
    op.execute("""CREATE TABLE saved_places (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
        device_id UUID NOT NULL REFERENCES device_installations(id) ON DELETE CASCADE,
        place_id UUID REFERENCES places(id) ON DELETE SET NULL, custom_name TEXT,
        custom_location GEOGRAPHY(POINT,4326), created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), deleted_at TIMESTAMPTZ,
        CHECK(place_id IS NOT NULL OR custom_location IS NOT NULL))""")
    op.execute("CREATE INDEX ix_saved_places_device ON saved_places(device_id,updated_at)")
    op.execute("""CREATE TABLE user_preferences (
        device_id UUID PRIMARY KEY REFERENCES device_installations(id) ON DELETE CASCADE,
        preferences JSONB NOT NULL DEFAULT '{}'::jsonb, version BIGINT NOT NULL DEFAULT 1,
        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())""")
    op.execute("""CREATE TABLE hazard_reports (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
        device_id UUID REFERENCES device_installations(id) ON DELETE SET NULL,
        hazard_type VARCHAR(80) NOT NULL, description TEXT,
        location GEOGRAPHY(POINT,4326) NOT NULL, direction_of_travel VARCHAR(40),
        severity_reported VARCHAR(24), status VARCHAR(32) NOT NULL DEFAULT 'pending_review'
          CHECK(status IN ('submitted','pending_review','verified','rejected','resolved','expired')),
        submitted_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), expires_at TIMESTAMPTZ,
        updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())""")
    op.execute("CREATE INDEX ix_hazard_reports_location ON hazard_reports USING GIST(location)")
    op.execute("CREATE INDEX ix_hazard_reports_status_time ON hazard_reports(status,submitted_at DESC)")
    op.execute("""CREATE TABLE hazard_status_history (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
        hazard_id UUID NOT NULL REFERENCES hazard_reports(id) ON DELETE CASCADE,
        old_status VARCHAR(32), new_status VARCHAR(32) NOT NULL,
        changed_by VARCHAR(80) NOT NULL, reason TEXT, changed_at TIMESTAMPTZ NOT NULL DEFAULT NOW())""")
    op.execute("""CREATE TABLE provider_metadata (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), provider_key VARCHAR(100) UNIQUE NOT NULL,
        provider_type VARCHAR(60) NOT NULL, enabled BOOLEAN NOT NULL DEFAULT FALSE,
        configuration_ref VARCHAR(180), last_success_at TIMESTAMPTZ, last_error_at TIMESTAMPTZ,
        last_error_code VARCHAR(80), updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW())""")
    op.execute("""CREATE TABLE data_import_runs (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), provider_key VARCHAR(100) NOT NULL,
        region_code VARCHAR(40) NOT NULL, source_timestamp TIMESTAMPTZ,
        started_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), completed_at TIMESTAMPTZ,
        status VARCHAR(24) NOT NULL DEFAULT 'running'
          CHECK(status IN ('running','succeeded','failed','cancelled')),
        records_inserted BIGINT NOT NULL DEFAULT 0, records_updated BIGINT NOT NULL DEFAULT 0,
        records_rejected BIGINT NOT NULL DEFAULT 0, details JSONB NOT NULL DEFAULT '{}'::jsonb)""")
    op.execute("""CREATE TABLE traffic_observations (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), provider_key VARCHAR(100) NOT NULL,
        source_id VARCHAR(180), location GEOGRAPHY(POINT,4326), road_reference VARCHAR(180),
        congestion_level VARCHAR(32), speed_kph NUMERIC(7,2), observed_at TIMESTAMPTZ NOT NULL,
        retrieved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(), expires_at TIMESTAMPTZ,
        raw_attributes JSONB NOT NULL DEFAULT '{}'::jsonb)""")
    op.execute("CREATE INDEX ix_traffic_location ON traffic_observations USING GIST(location)")
    op.execute("""CREATE TABLE road_condition_reports (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(), source VARCHAR(80) NOT NULL,
        source_id VARCHAR(180), condition_type VARCHAR(80) NOT NULL, description TEXT,
        location GEOGRAPHY(POINT,4326) NOT NULL, status VARCHAR(32) NOT NULL DEFAULT 'unverified',
        observed_at TIMESTAMPTZ, retrieved_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        expires_at TIMESTAMPTZ, properties JSONB NOT NULL DEFAULT '{}'::jsonb)""")
    op.execute("CREATE INDEX ix_road_conditions_location ON road_condition_reports USING GIST(location)")
    op.execute("""CREATE TABLE sync_events (
        id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
        device_id UUID NOT NULL REFERENCES device_installations(id) ON DELETE CASCADE,
        entity_type VARCHAR(80) NOT NULL, entity_id UUID NOT NULL, operation VARCHAR(24) NOT NULL,
        client_version BIGINT, server_version BIGINT, created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
        processed_at TIMESTAMPTZ)""")


    # Protect public tables from direct Supabase Data API access.
    # FastAPI uses the trusted backend database connection.
    for table in (
        "place_categories",
        "places",
        "emergency_facilities",
        "device_installations",
        "saved_places",
        "user_preferences",
        "hazard_reports",
        "hazard_status_history",
        "provider_metadata",
        "data_import_runs",
        "traffic_observations",
        "road_condition_reports",
        "sync_events",
    ):
        op.execute(f"ALTER TABLE {table} ENABLE ROW LEVEL SECURITY")


def downgrade() -> None:
    for table in (
        "sync_events", "road_condition_reports", "traffic_observations", "data_import_runs",
        "provider_metadata", "hazard_status_history", "hazard_reports", "user_preferences",
        "saved_places", "device_installations", "emergency_facilities", "places", "place_categories"
    ):
        op.execute(f"DROP TABLE IF EXISTS {table}")
    # Keep PostGIS enabled because other schemas may depend on it.
