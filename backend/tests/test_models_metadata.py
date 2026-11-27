import pytest
from app.db.base import Base
from app.models import (
    Destination,
    EmergencyFacility,
    GuestDeviceSession,
    GuestSessionToken,
    HazardReport,
    HazardStatusHistory,
    NearbyPlace,
    OfflineSyncRecord,
    ProviderCacheEntry,
    RecentSearch,
    SavedPlace,
    UserTravelPreferences,
)

def test_orm_models_registered_in_metadata():
    """Verifies all required database tables are registered on Base.metadata."""
    table_names = set(Base.metadata.tables.keys())
    expected_tables = {
        "guest_sessions",
        "guest_session_tokens",
        "user_preferences",
        "saved_places",
        "recent_searches",
        "hazard_reports",
        "hazard_status_history",
        "offline_sync_records",
        "destinations",
        "nearby_places",
        "emergency_facilities",
        "provider_cache_entries",
    }
    assert expected_tables.issubset(table_names), f"Missing tables: {expected_tables - table_names}"

def test_guest_session_model_constraints():
    """Verifies GuestDeviceSession model columns and relationships."""
    table = Base.metadata.tables["guest_sessions"]
    assert "installation_id" in table.columns
    assert table.columns["installation_id"].unique is True
    assert table.columns["recovery_secret_hash"].nullable is False

def test_recent_search_check_constraints():
    """Verifies CheckConstraints on RecentSearch model."""
    table = Base.metadata.tables["recent_searches"]
    constraints = [c.name for c in table.constraints if hasattr(c, "name")]
    assert "ck_recent_searches_kind" in constraints
    assert "ck_recent_searches_latitude" in constraints
    assert "ck_recent_searches_longitude" in constraints

def test_hazard_report_check_constraints_and_spatial_column():
    """Verifies HazardReport spatial column and check constraints."""
    table = Base.metadata.tables["hazard_reports"]
    assert "geom" in table.columns
    assert "client_report_id" in table.columns
    assert table.columns["client_report_id"].unique is True
    constraints = [c.name for c in table.constraints if hasattr(c, "name")]
    assert "ck_hazard_reports_latitude" in constraints
    assert "ck_hazard_reports_longitude" in constraints
    assert "ck_hazard_reports_status" in constraints

def test_unique_constraints_saved_places_and_offline_sync():
    """Verifies multi-column unique constraints on saved_places and offline_sync_records."""
    saved_places_table = Base.metadata.tables["saved_places"]
    saved_uqs = [c.name for c in saved_places_table.constraints if hasattr(c, "name")]
    assert "uq_saved_places_session_destination" in saved_uqs

    offline_sync_table = Base.metadata.tables["offline_sync_records"]
    sync_uqs = [c.name for c in offline_sync_table.constraints if hasattr(c, "name")]
    assert "uq_offline_sync_records_session_entity_client" in sync_uqs
