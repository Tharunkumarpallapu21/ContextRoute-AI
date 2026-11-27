"""Bridge the legacy database schema to the active app.models ORM contract.

The API repositories use app.models.* while the original Alembic metadata described
an older app.db.models schema. Preserve legacy columns/data and add the runtime
contract explicitly rather than dropping tables or silently skipping integration tests.
"""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql
from geoalchemy2 import Geography


revision = "0007_runtime_model_compatibility"
down_revision = "0006_provider_cache_entries"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Guest-first runtime session lifecycle.
    op.create_table(
        "guest_sessions",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("installation_id", sa.String(255), nullable=False),
        sa.Column("recovery_secret_hash", sa.String(255), nullable=False),
        sa.Column("device_info", sa.String(255)),
        sa.Column("app_version", sa.String(50)),
        sa.Column("is_revoked", sa.Boolean(), nullable=False, server_default=sa.text("FALSE")),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("NOW()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("NOW()")),
        sa.Column("last_active_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("NOW()")),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.UniqueConstraint("installation_id", name="uq_guest_sessions_installation_id"),
    )
    op.create_index("ix_guest_sessions_installation_id", "guest_sessions", ["installation_id"], unique=True)
    op.create_index("ix_guest_sessions_is_revoked", "guest_sessions", ["is_revoked"])

    op.create_table(
        "guest_session_tokens",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("session_id", postgresql.UUID(as_uuid=True), sa.ForeignKey("guest_sessions.id", ondelete="CASCADE"), nullable=False),
        sa.Column("token_hash", sa.String(64), nullable=False),
        sa.Column("is_active", sa.Boolean(), nullable=False, server_default=sa.text("TRUE")),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("NOW()")),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
        sa.Column("revoked_at", sa.DateTime(timezone=True)),
        sa.UniqueConstraint("token_hash", name="uq_guest_session_tokens_token_hash"),
    )
    op.create_index("ix_guest_session_tokens_session_id", "guest_session_tokens", ["session_id"])
    op.create_index("ix_guest_session_tokens_token_hash", "guest_session_tokens", ["token_hash"], unique=True)
    op.create_index("ix_guest_session_tokens_is_active", "guest_session_tokens", ["is_active"])

    # Existing saved_places is retained for device-installation records. The new
    # nullable session columns support the active guest-session repository contract.
    op.alter_column("saved_places", "device_id", existing_type=postgresql.UUID(as_uuid=True), nullable=True)
    op.add_column("saved_places", sa.Column("session_id", postgresql.UUID(as_uuid=True), nullable=True))
    op.add_column("saved_places", sa.Column("destination_id", sa.String(100), nullable=True))
    op.add_column("saved_places", sa.Column("user_note", sa.Text(), nullable=True))
    op.create_foreign_key(
        "fk_saved_places_session_id_guest_sessions",
        "saved_places", "guest_sessions", ["session_id"], ["id"], ondelete="CASCADE",
    )
    op.drop_constraint("saved_places_check", "saved_places", type_="check")
    op.create_check_constraint(
        "ck_saved_places_runtime_or_legacy_reference",
        "saved_places",
        "destination_id IS NOT NULL OR place_id IS NOT NULL OR custom_location IS NOT NULL OR deleted_at IS NOT NULL",
    )
    op.create_unique_constraint(
        "uq_saved_places_session_destination",
        "saved_places",
        ["session_id", "destination_id"],
    )
    op.create_index("ix_saved_places_session_id", "saved_places", ["session_id"])

    # Migrate preferences to a surrogate primary key while preserving legacy
    # device_id/preferences columns and all existing rows.
    op.add_column(
        "user_preferences",
        sa.Column("id", postgresql.UUID(as_uuid=True), server_default=sa.text("gen_random_uuid()"), nullable=False),
    )
    op.drop_constraint("user_preferences_pkey", "user_preferences", type_="primary")
    op.alter_column("user_preferences", "device_id", existing_type=postgresql.UUID(as_uuid=True), nullable=True)
    op.create_primary_key("pk_user_preferences_runtime", "user_preferences", ["id"])
    op.add_column("user_preferences", sa.Column("session_id", postgresql.UUID(as_uuid=True), nullable=True))
    op.add_column("user_preferences", sa.Column("selected_purpose", sa.String(50), nullable=True))
    op.add_column("user_preferences", sa.Column("travelling_with", postgresql.JSONB(astext_type=sa.Text()), server_default=sa.text("'[]'::jsonb"), nullable=False))
    op.add_column("user_preferences", sa.Column("assistance_requirements", postgresql.JSONB(astext_type=sa.Text()), server_default=sa.text("'[]'::jsonb"), nullable=False))
    op.add_column("user_preferences", sa.Column("selected_vehicle", sa.String(50), nullable=True))
    op.add_column("user_preferences", sa.Column("route_preferences", postgresql.JSONB(astext_type=sa.Text()), server_default=sa.text("'[]'::jsonb"), nullable=False))
    op.add_column("user_preferences", sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False))
    op.create_foreign_key(
        "fk_user_preferences_session_id_guest_sessions",
        "user_preferences", "guest_sessions", ["session_id"], ["id"], ondelete="CASCADE",
    )
    op.create_unique_constraint("uq_user_preferences_session_id", "user_preferences", ["session_id"])

    # Current hazard ORM uses point coordinates + geom and client-generated IDs;
    # keep the previous PostGIS location and device fields for compatibility.
    op.add_column("hazard_reports", sa.Column("report_id", sa.String(50), nullable=True))
    op.add_column("hazard_reports", sa.Column("client_report_id", sa.String(100), nullable=True))
    op.add_column("hazard_reports", sa.Column("session_id", postgresql.UUID(as_uuid=True), nullable=True))
    op.add_column("hazard_reports", sa.Column("latitude", sa.Float(), nullable=True))
    op.add_column("hazard_reports", sa.Column("longitude", sa.Float(), nullable=True))
    op.add_column("hazard_reports", sa.Column("geom", Geography(geometry_type="POINT", srid=4326), nullable=True))
    op.add_column("hazard_reports", sa.Column("location_name", sa.String(255), server_default="", nullable=False))
    op.add_column("hazard_reports", sa.Column("photo_path", sa.String(500), nullable=True))
    op.add_column("hazard_reports", sa.Column("sync_status_label", sa.String(100), server_default="Community-reported", nullable=False))
    op.add_column("hazard_reports", sa.Column("created_at_millis", sa.BigInteger(), server_default=sa.text("(EXTRACT(EPOCH FROM NOW()) * 1000)::bigint"), nullable=False))
    op.add_column("hazard_reports", sa.Column("resolved_at_millis", sa.BigInteger(), nullable=True))
    op.add_column("hazard_reports", sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False))
    op.alter_column("hazard_reports", "location", existing_type=Geography(geometry_type="POINT", srid=4326), nullable=True)
    op.create_foreign_key(
        "fk_hazard_reports_session_id_guest_sessions",
        "hazard_reports", "guest_sessions", ["session_id"], ["id"], ondelete="SET NULL",
    )
    op.drop_constraint("hazard_reports_status_check", "hazard_reports", type_="check")
    op.create_check_constraint(
        "ck_hazard_reports_status_runtime_and_legacy",
        "hazard_reports",
        "status IN ('submitted','pending_review','verified','rejected','resolved','expired','ACTIVE','RESOLVED','DISMISSED')",
    )
    op.create_unique_constraint("uq_hazard_reports_report_id", "hazard_reports", ["report_id"])
    op.create_unique_constraint("uq_hazard_reports_client_report_id", "hazard_reports", ["client_report_id"])
    op.create_index("ix_hazard_reports_report_id", "hazard_reports", ["report_id"], unique=True)
    op.create_index("ix_hazard_reports_client_report_id", "hazard_reports", ["client_report_id"], unique=True)
    op.create_index("ix_hazard_reports_session_id", "hazard_reports", ["session_id"])
    op.create_index("ix_hazard_reports_geom", "hazard_reports", ["geom"], postgresql_using="gist")

    op.add_column("hazard_status_history", sa.Column("changed_by_session_id", postgresql.UUID(as_uuid=True), nullable=True))
    op.add_column("hazard_status_history", sa.Column("previous_status", sa.String(20), nullable=True))
    op.alter_column("hazard_status_history", "changed_by", server_default="system", existing_type=sa.String(80))
    op.create_foreign_key(
        "fk_hazard_status_history_changed_by_session_id_guest_sessions",
        "hazard_status_history", "guest_sessions", ["changed_by_session_id"], ["id"], ondelete="SET NULL",
    )

    op.create_table(
        "recent_searches",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("session_id", postgresql.UUID(as_uuid=True), sa.ForeignKey("guest_sessions.id", ondelete="CASCADE"), nullable=False),
        sa.Column("entry_id", sa.String(100), nullable=False, unique=True),
        sa.Column("kind", sa.String(30), nullable=False),
        sa.Column("primary_label", sa.String(255), nullable=False),
        sa.Column("secondary_label", sa.String(255), nullable=False),
        sa.Column("latitude", sa.Float(), nullable=True),
        sa.Column("longitude", sa.Float(), nullable=True),
        sa.Column("start_label", sa.String(255), nullable=True),
        sa.Column("start_lat", sa.Float(), nullable=True),
        sa.Column("start_lon", sa.Float(), nullable=True),
        sa.Column("destination_id", sa.String(100), nullable=True),
        sa.Column("timestamp_millis", sa.BigInteger(), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
        sa.CheckConstraint("kind IN ('START_LOCATION','DESTINATION','ROUTE_PAIR')", name="ck_recent_searches_kind"),
        sa.CheckConstraint("latitude IS NULL OR (latitude >= -90 AND latitude <= 90)", name="ck_recent_searches_latitude"),
        sa.CheckConstraint("longitude IS NULL OR (longitude >= -180 AND longitude <= 180)", name="ck_recent_searches_longitude"),
        sa.CheckConstraint("start_lat IS NULL OR (start_lat >= -90 AND start_lat <= 90)", name="ck_recent_searches_start_lat"),
        sa.CheckConstraint("start_lon IS NULL OR (start_lon >= -180 AND start_lon <= 180)", name="ck_recent_searches_start_lon"),
    )
    op.create_index("ix_recent_searches_session_id", "recent_searches", ["session_id"])
    op.create_index("ix_recent_searches_entry_id", "recent_searches", ["entry_id"], unique=True)
    op.create_index("ix_recent_searches_timestamp_millis", "recent_searches", ["timestamp_millis"])

    op.create_table(
        "offline_sync_records",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("session_id", postgresql.UUID(as_uuid=True), sa.ForeignKey("guest_sessions.id", ondelete="CASCADE"), nullable=False),
        sa.Column("client_report_id", sa.String(100), nullable=False),
        sa.Column("entity_type", sa.String(50), nullable=False, server_default="hazard_report"),
        sa.Column("server_entity_id", sa.String(100), nullable=False),
        sa.Column("sync_status", sa.String(30), nullable=False, server_default="SYNCED"),
        sa.Column("synced_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
        sa.UniqueConstraint("session_id", "entity_type", "client_report_id", name="uq_offline_sync_records_session_entity_client"),
    )
    op.create_index("ix_offline_sync_records_session_id", "offline_sync_records", ["session_id"])

    # Runtime destination and nearby catalogue tables.
    op.create_table(
        "destinations",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("destination_id", sa.String(100), nullable=False, unique=True),
        sa.Column("destination_name", sa.String(255), nullable=False),
        sa.Column("category_id", sa.String(50), nullable=False),
        sa.Column("additional_categories", postgresql.JSONB(astext_type=sa.Text()), server_default=sa.text("'[]'::jsonb"), nullable=False),
        sa.Column("city", sa.String(100), nullable=False),
        sa.Column("state", sa.String(100), nullable=False),
        sa.Column("region", sa.String(50), nullable=False),
        sa.Column("short_introduction", sa.Text(), nullable=False),
        sa.Column("description", sa.Text(), nullable=False),
        sa.Column("latitude", sa.Float(), nullable=False),
        sa.Column("longitude", sa.Float(), nullable=False),
        sa.Column("geom", Geography(geometry_type="POINT", srid=4326), nullable=True),
        sa.Column("nearby_attractions", postgresql.JSONB(astext_type=sa.Text()), server_default=sa.text("'[]'::jsonb"), nullable=False),
        sa.Column("travel_notes", sa.Text(), nullable=True),
        sa.Column("is_featured", sa.Boolean(), server_default=sa.text("FALSE"), nullable=False),
        sa.Column("is_family_friendly", sa.Boolean(), server_default=sa.text("FALSE"), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
        sa.Column("updated_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
    )
    op.create_index("ix_destinations_destination_id", "destinations", ["destination_id"], unique=True)
    op.create_index("ix_destinations_category_id", "destinations", ["category_id"])
    op.create_index("ix_destinations_is_featured", "destinations", ["is_featured"])
    op.create_index("ix_destinations_geom", "destinations", ["geom"], postgresql_using="gist")

    op.create_table(
        "nearby_places",
        sa.Column("id", postgresql.UUID(as_uuid=True), primary_key=True, server_default=sa.text("gen_random_uuid()")),
        sa.Column("place_id", sa.String(100), nullable=False, unique=True),
        sa.Column("name", sa.String(255), nullable=False),
        sa.Column("category", sa.String(50), nullable=False),
        sa.Column("address", sa.String(255), nullable=False),
        sa.Column("city", sa.String(100), nullable=False),
        sa.Column("state", sa.String(100), nullable=False),
        sa.Column("latitude", sa.Float(), nullable=False),
        sa.Column("longitude", sa.Float(), nullable=False),
        sa.Column("geom", Geography(geometry_type="POINT", srid=4326), nullable=True),
        sa.Column("linked_destination_id", sa.String(100), nullable=True),
        sa.Column("facility_note", sa.String(255), nullable=True),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
    )
    op.create_index("ix_nearby_places_place_id", "nearby_places", ["place_id"], unique=True)
    op.create_index("ix_nearby_places_category", "nearby_places", ["category"])
    op.create_index("ix_nearby_places_geom", "nearby_places", ["geom"], postgresql_using="gist")

    # Keep the verified/source-aware facility columns and add the current app's
    # catalogue contract. No facility rows are fabricated by this migration.
    op.add_column("emergency_facilities", sa.Column("facility_id", sa.String(100), nullable=True))
    op.add_column("emergency_facilities", sa.Column("type", sa.String(50), nullable=True))
    op.add_column("emergency_facilities", sa.Column("city", sa.String(100), nullable=True))
    op.add_column("emergency_facilities", sa.Column("state", sa.String(100), nullable=True))
    op.add_column("emergency_facilities", sa.Column("latitude", sa.Float(), nullable=True))
    op.add_column("emergency_facilities", sa.Column("longitude", sa.Float(), nullable=True))
    op.add_column("emergency_facilities", sa.Column("geom", Geography(geometry_type="POINT", srid=4326), nullable=True))
    op.add_column("emergency_facilities", sa.Column("phone_number", sa.String(50), nullable=True))
    op.add_column("emergency_facilities", sa.Column("operating_hours_note", sa.String(255), nullable=True))
    op.add_column("emergency_facilities", sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False))
    op.create_unique_constraint("uq_emergency_facilities_facility_id", "emergency_facilities", ["facility_id"])
    op.create_index("ix_emergency_facilities_facility_id", "emergency_facilities", ["facility_id"], unique=True)
    op.create_index("ix_emergency_facilities_type", "emergency_facilities", ["type"])
    op.create_index("ix_emergency_facilities_city", "emergency_facilities", ["city"])
    op.create_index("ix_emergency_facilities_geom", "emergency_facilities", ["geom"], postgresql_using="gist")

    # Prevent direct public Data API access to new runtime tables.
    for table in (
        "guest_sessions", "guest_session_tokens", "recent_searches",
        "offline_sync_records", "destinations", "nearby_places",
    ):
        op.execute(f"ALTER TABLE {table} ENABLE ROW LEVEL SECURITY")


def downgrade() -> None:
    raise RuntimeError(
        "Runtime schema compatibility is a forward-only data-preserving migration; "
        "write a reviewed forward correction rather than dropping guest/session data."
    )
