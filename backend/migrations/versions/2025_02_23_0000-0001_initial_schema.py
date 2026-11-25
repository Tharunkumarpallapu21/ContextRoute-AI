"""Initial Database Schema with PostGIS Support

Revision ID: 0001_initial_schema
Revises:
Create Date: 2025-02-23 00:00:00.000000

"""
from typing import Sequence, Union
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql
import geoalchemy2

# revision identifiers, used by Alembic.
revision: str = '0001_initial_schema'
down_revision: Union[str, None] = None
branch_labels: Union[str, Sequence[str], None] = None
depends_on: Union[str, Sequence[str], None] = None


def upgrade() -> None:
    # Safely enable PostGIS extension
    op.execute("CREATE EXTENSION IF NOT EXISTS postgis;")

    # 1. Guest Device Sessions
    op.create_table(
        'guest_sessions',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('installation_id', sa.String(length=255), nullable=False),
        sa.Column('recovery_secret_hash', sa.String(length=255), nullable=False),
        sa.Column('device_info', sa.String(length=255), nullable=True),
        sa.Column('app_version', sa.String(length=50), nullable=True),
        sa.Column('is_revoked', sa.Boolean(), nullable=False, server_default='false'),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('last_active_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('expires_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_guest_sessions')),
        sa.UniqueConstraint('installation_id', name=op.f('uq_guest_sessions_installation_id'))
    )
    op.create_index(op.f('ix_guest_sessions_installation_id'), 'guest_sessions', ['installation_id'], unique=True)
    op.create_index(op.f('ix_guest_sessions_is_revoked'), 'guest_sessions', ['is_revoked'], unique=False)

    # 2. Guest Device Session Tokens
    op.create_table(
        'guest_session_tokens',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('token_hash', sa.String(length=64), nullable=False),
        sa.Column('is_active', sa.Boolean(), nullable=False, server_default='true'),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('expires_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('revoked_at', sa.DateTime(timezone=True), nullable=True),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_guest_session_tokens_session_id_guest_sessions'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_guest_session_tokens')),
        sa.UniqueConstraint('token_hash', name=op.f('uq_guest_session_tokens_token_hash'))
    )
    op.create_index(op.f('ix_guest_session_tokens_is_active'), 'guest_session_tokens', ['is_active'], unique=False)
    op.create_index(op.f('ix_guest_session_tokens_session_id'), 'guest_session_tokens', ['session_id'], unique=False)
    op.create_index(op.f('ix_guest_session_tokens_token_hash'), 'guest_session_tokens', ['token_hash'], unique=True)

    # 3. User Travel Preferences
    op.create_table(
        'user_preferences',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('selected_purpose', sa.String(length=50), nullable=True),
        sa.Column('travelling_with', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('assistance_requirements', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('selected_vehicle', sa.String(length=50), nullable=True),
        sa.Column('route_preferences', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_user_preferences_session_id_guest_sessions'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_user_preferences')),
        sa.UniqueConstraint('session_id', name=op.f('uq_user_preferences_session_id'))
    )

    # 4. Saved Places
    op.create_table(
        'saved_places',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('destination_id', sa.String(length=100), nullable=False),
        sa.Column('user_note', sa.Text(), nullable=True),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_saved_places_session_id_guest_sessions'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_saved_places')),
        sa.UniqueConstraint('session_id', 'destination_id', name='uq_saved_places_session_destination')
    )
    op.create_index(op.f('ix_saved_places_session_id'), 'saved_places', ['session_id'], unique=False)

    # 5. Recent Searches
    op.create_table(
        'recent_searches',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('entry_id', sa.String(length=100), nullable=False),
        sa.Column('kind', sa.String(length=30), nullable=False),
        sa.Column('primary_label', sa.String(length=255), nullable=False),
        sa.Column('secondary_label', sa.String(length=255), nullable=False),
        sa.Column('latitude', sa.Float(), nullable=True),
        sa.Column('longitude', sa.Float(), nullable=True),
        sa.Column('start_label', sa.String(length=255), nullable=True),
        sa.Column('start_lat', sa.Float(), nullable=True),
        sa.Column('start_lon', sa.Float(), nullable=True),
        sa.Column('destination_id', sa.String(length=100), nullable=True),
        sa.Column('timestamp_millis', sa.BigInteger(), nullable=False),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.CheckConstraint("kind IN ('START_LOCATION', 'DESTINATION', 'ROUTE_PAIR')", name='ck_recent_searches_kind'),
        sa.CheckConstraint('latitude IS NULL OR (latitude >= -90.0 AND latitude <= 90.0)', name='ck_recent_searches_latitude'),
        sa.CheckConstraint('longitude IS NULL OR (longitude >= -180.0 AND longitude <= 180.0)', name='ck_recent_searches_longitude'),
        sa.CheckConstraint('start_lat IS NULL OR (start_lat >= -90.0 AND start_lat <= 90.0)', name='ck_recent_searches_start_lat'),
        sa.CheckConstraint('start_lon IS NULL OR (start_lon >= -180.0 AND start_lon <= 180.0)', name='ck_recent_searches_start_lon'),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_recent_searches_session_id_guest_sessions'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_recent_searches')),
        sa.UniqueConstraint('entry_id', name=op.f('uq_recent_searches_entry_id'))
    )
    op.create_index(op.f('ix_recent_searches_entry_id'), 'recent_searches', ['entry_id'], unique=True)
    op.create_index(op.f('ix_recent_searches_session_id'), 'recent_searches', ['session_id'], unique=False)
    op.create_index(op.f('ix_recent_searches_timestamp_millis'), 'recent_searches', ['timestamp_millis'], unique=False)

    # 6. Hazard Reports
    op.create_table(
        'hazard_reports',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('report_id', sa.String(length=50), nullable=False),
        sa.Column('client_report_id', sa.String(length=100), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=True),
        sa.Column('hazard_type', sa.String(length=50), nullable=False),
        sa.Column('description', sa.Text(), nullable=False),
        sa.Column('latitude', sa.Float(), nullable=False),
        sa.Column('longitude', sa.Float(), nullable=False),
        sa.Column('geom', geoalchemy2.types.Geography(geometry_type='POINT', srid=4326, spatial_index=True), nullable=True),
        sa.Column('location_name', sa.String(length=255), nullable=False),
        sa.Column('photo_path', sa.String(length=500), nullable=True),
        sa.Column('status', sa.String(length=20), nullable=False, server_default='ACTIVE'),
        sa.Column('sync_status_label', sa.String(length=100), nullable=False, server_default='Community-reported'),
        sa.Column('created_at_millis', sa.BigInteger(), nullable=False),
        sa.Column('resolved_at_millis', sa.BigInteger(), nullable=True),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.CheckConstraint('latitude >= -90.0 AND latitude <= 90.0', name='ck_hazard_reports_latitude'),
        sa.CheckConstraint('longitude >= -180.0 AND longitude <= 180.0', name='ck_hazard_reports_longitude'),
        sa.CheckConstraint("status IN ('ACTIVE', 'RESOLVED', 'DISMISSED')", name='ck_hazard_reports_status'),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_hazard_reports_session_id_guest_sessions'), ondelete='SET NULL'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_hazard_reports')),
        sa.UniqueConstraint('client_report_id', name=op.f('uq_hazard_reports_client_report_id')),
        sa.UniqueConstraint('report_id', name=op.f('uq_hazard_reports_report_id'))
    )
    op.create_index(op.f('ix_hazard_reports_client_report_id'), 'hazard_reports', ['client_report_id'], unique=True)
    op.create_index(op.f('ix_hazard_reports_created_at_millis'), 'hazard_reports', ['created_at_millis'], unique=False)
    op.create_index(op.f('ix_hazard_reports_hazard_type'), 'hazard_reports', ['hazard_type'], unique=False)
    op.create_index(op.f('ix_hazard_reports_report_id'), 'hazard_reports', ['report_id'], unique=True)
    op.create_index(op.f('ix_hazard_reports_session_id'), 'hazard_reports', ['session_id'], unique=False)

    # 7. Hazard Status History
    op.create_table(
        'hazard_status_history',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('hazard_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('changed_by_session_id', postgresql.UUID(as_uuid=True), nullable=True),
        sa.Column('previous_status', sa.String(length=20), nullable=True),
        sa.Column('new_status', sa.String(length=20), nullable=False),
        sa.Column('reason', sa.String(length=255), nullable=True),
        sa.Column('changed_at', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['changed_by_session_id'], ['guest_sessions.id'], name=op.f('fk_hazard_status_history_changed_by_session_id_guest_sessions'), ondelete='SET NULL'),
        sa.ForeignKeyConstraint(['hazard_id'], ['hazard_reports.id'], name=op.f('fk_hazard_status_history_hazard_id_hazard_reports'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_hazard_status_history'))
    )
    op.create_index(op.f('ix_hazard_status_history_hazard_id'), 'hazard_status_history', ['hazard_id'], unique=False)

    # 8. Offline Sync Records
    op.create_table(
        'offline_sync_records',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('session_id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('client_report_id', sa.String(length=100), nullable=False),
        sa.Column('entity_type', sa.String(length=50), nullable=False, server_default='hazard_report'),
        sa.Column('server_entity_id', sa.String(length=100), nullable=False),
        sa.Column('sync_status', sa.String(length=30), nullable=False, server_default='SYNCED'),
        sa.Column('synced_at', sa.DateTime(timezone=True), nullable=False),
        sa.ForeignKeyConstraint(['session_id'], ['guest_sessions.id'], name=op.f('fk_offline_sync_records_session_id_guest_sessions'), ondelete='CASCADE'),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_offline_sync_records')),
        sa.UniqueConstraint('session_id', 'entity_type', 'client_report_id', name='uq_offline_sync_records_session_entity_client')
    )
    op.create_index(op.f('ix_offline_sync_records_session_id'), 'offline_sync_records', ['session_id'], unique=False)

    # 9. Catalog: Destinations
    op.create_table(
        'destinations',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('destination_id', sa.String(length=100), nullable=False),
        sa.Column('destination_name', sa.String(length=255), nullable=False),
        sa.Column('category_id', sa.String(length=50), nullable=False),
        sa.Column('additional_categories', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('city', sa.String(length=100), nullable=False),
        sa.Column('state', sa.String(length=100), nullable=False),
        sa.Column('region', sa.String(length=50), nullable=False),
        sa.Column('short_introduction', sa.Text(), nullable=False),
        sa.Column('description', sa.Text(), nullable=False),
        sa.Column('highlights', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('latitude', sa.Float(), nullable=False),
        sa.Column('longitude', sa.Float(), nullable=False),
        sa.Column('geom', geoalchemy2.types.Geography(geometry_type='POINT', srid=4326, spatial_index=True), nullable=True),
        sa.Column('nearby_attractions', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('travel_notes', sa.Text(), nullable=True),
        sa.Column('is_featured', sa.Boolean(), nullable=False, server_default='false'),
        sa.Column('is_family_friendly', sa.Boolean(), nullable=False, server_default='false'),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('updated_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_destinations')),
        sa.UniqueConstraint('destination_id', name=op.f('uq_destinations_destination_id'))
    )
    op.create_index(op.f('ix_destinations_category_id'), 'destinations', ['category_id'], unique=False)
    op.create_index(op.f('ix_destinations_destination_id'), 'destinations', ['destination_id'], unique=True)
    op.create_index(op.f('ix_destinations_is_featured'), 'destinations', ['is_featured'], unique=False)

    # 10. Catalog: Nearby Places
    op.create_table(
        'nearby_places',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('place_id', sa.String(length=100), nullable=False),
        sa.Column('name', sa.String(length=255), nullable=False),
        sa.Column('category', sa.String(length=50), nullable=False),
        sa.Column('address', sa.String(length=255), nullable=False),
        sa.Column('city', sa.String(length=100), nullable=False),
        sa.Column('state', sa.String(length=100), nullable=False),
        sa.Column('latitude', sa.Float(), nullable=False),
        sa.Column('longitude', sa.Float(), nullable=False),
        sa.Column('geom', geoalchemy2.types.Geography(geometry_type='POINT', srid=4326, spatial_index=True), nullable=True),
        sa.Column('linked_destination_id', sa.String(length=100), nullable=True),
        sa.Column('facility_note', sa.String(length=255), nullable=True),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_nearby_places')),
        sa.UniqueConstraint('place_id', name=op.f('uq_nearby_places_place_id'))
    )
    op.create_index(op.f('ix_nearby_places_category'), 'nearby_places', ['category'], unique=False)
    op.create_index(op.f('ix_nearby_places_place_id'), 'nearby_places', ['place_id'], unique=True)

    # 11. Catalog: Emergency Facilities
    op.create_table(
        'emergency_facilities',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('facility_id', sa.String(length=100), nullable=False),
        sa.Column('name', sa.String(length=255), nullable=False),
        sa.Column('type', sa.String(length=50), nullable=False),
        sa.Column('address', sa.String(length=255), nullable=False),
        sa.Column('city', sa.String(length=100), nullable=False),
        sa.Column('state', sa.String(length=100), nullable=False),
        sa.Column('latitude', sa.Float(), nullable=False),
        sa.Column('longitude', sa.Float(), nullable=False),
        sa.Column('geom', geoalchemy2.types.Geography(geometry_type='POINT', srid=4326, spatial_index=True), nullable=True),
        sa.Column('phone_number', sa.String(length=50), nullable=True),
        sa.Column('operating_hours_note', sa.String(length=255), nullable=True),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_emergency_facilities')),
        sa.UniqueConstraint('facility_id', name=op.f('uq_emergency_facilities_facility_id'))
    )
    op.create_index(op.f('ix_emergency_facilities_city'), 'emergency_facilities', ['city'], unique=False)
    op.create_index(op.f('ix_emergency_facilities_facility_id'), 'emergency_facilities', ['facility_id'], unique=True)
    op.create_index(op.f('ix_emergency_facilities_type'), 'emergency_facilities', ['type'], unique=False)

    # 12. Provider Cache Entries
    op.create_table(
        'provider_cache_entries',
        sa.Column('id', postgresql.UUID(as_uuid=True), nullable=False),
        sa.Column('cache_key', sa.String(length=255), nullable=False),
        sa.Column('provider_name', sa.String(length=50), nullable=False),
        sa.Column('endpoint_type', sa.String(length=50), nullable=False),
        sa.Column('response_payload', sa.JSON().with_variant(postgresql.JSONB(), 'postgresql'), nullable=False),
        sa.Column('created_at', sa.DateTime(timezone=True), nullable=False),
        sa.Column('expires_at', sa.DateTime(timezone=True), nullable=False),
        sa.PrimaryKeyConstraint('id', name=op.f('pk_provider_cache_entries')),
        sa.UniqueConstraint('cache_key', name=op.f('uq_provider_cache_entries_cache_key'))
    )
    op.create_index(op.f('ix_provider_cache_entries_cache_key'), 'provider_cache_entries', ['cache_key'], unique=True)
    op.create_index(op.f('ix_provider_cache_entries_expires_at'), 'provider_cache_entries', ['expires_at'], unique=False)
    op.create_index(op.f('ix_provider_cache_entries_provider_name'), 'provider_cache_entries', ['provider_name'], unique=False)


def downgrade() -> None:
    op.drop_index(op.f('ix_provider_cache_entries_provider_name'), table_name='provider_cache_entries')
    op.drop_index(op.f('ix_provider_cache_entries_expires_at'), table_name='provider_cache_entries')
    op.drop_index(op.f('ix_provider_cache_entries_cache_key'), table_name='provider_cache_entries')
    op.drop_table('provider_cache_entries')

    op.drop_index(op.f('ix_emergency_facilities_type'), table_name='emergency_facilities')
    op.drop_index(op.f('ix_emergency_facilities_facility_id'), table_name='emergency_facilities')
    op.drop_index(op.f('ix_emergency_facilities_city'), table_name='emergency_facilities')
    op.drop_table('emergency_facilities')

    op.drop_index(op.f('ix_nearby_places_place_id'), table_name='nearby_places')
    op.drop_index(op.f('ix_nearby_places_category'), table_name='nearby_places')
    op.drop_table('nearby_places')

    op.drop_index(op.f('ix_destinations_is_featured'), table_name='destinations')
    op.drop_index(op.f('ix_destinations_destination_id'), table_name='destinations')
    op.drop_index(op.f('ix_destinations_category_id'), table_name='destinations')
    op.drop_table('destinations')

    op.drop_index(op.f('ix_offline_sync_records_session_id'), table_name='offline_sync_records')
    op.drop_table('offline_sync_records')

    op.drop_index(op.f('ix_hazard_status_history_hazard_id'), table_name='hazard_status_history')
    op.drop_table('hazard_status_history')

    op.drop_index(op.f('ix_hazard_reports_session_id'), table_name='hazard_reports')
    op.drop_index(op.f('ix_hazard_reports_report_id'), table_name='hazard_reports')
    op.drop_index(op.f('ix_hazard_reports_hazard_type'), table_name='hazard_reports')
    op.drop_index(op.f('ix_hazard_reports_created_at_millis'), table_name='hazard_reports')
    op.drop_index(op.f('ix_hazard_reports_client_report_id'), table_name='hazard_reports')
    op.drop_table('hazard_reports')

    op.drop_index(op.f('ix_recent_searches_timestamp_millis'), table_name='recent_searches')
    op.drop_index(op.f('ix_recent_searches_session_id'), table_name='recent_searches')
    op.drop_index(op.f('ix_recent_searches_entry_id'), table_name='recent_searches')
    op.drop_table('recent_searches')

    op.drop_index(op.f('ix_saved_places_session_id'), table_name='saved_places')
    op.drop_table('saved_places')

    op.drop_table('user_preferences')

    op.drop_index(op.f('ix_guest_session_tokens_token_hash'), table_name='guest_session_tokens')
    op.drop_index(op.f('ix_guest_session_tokens_session_id'), table_name='guest_session_tokens')
    op.drop_index(op.f('ix_guest_session_tokens_is_active'), table_name='guest_session_tokens')
    op.drop_table('guest_session_tokens')

    op.drop_index(op.f('ix_guest_sessions_is_revoked'), table_name='guest_sessions')
    op.drop_index(op.f('ix_guest_sessions_installation_id'), table_name='guest_sessions')
    op.drop_table('guest_sessions')
