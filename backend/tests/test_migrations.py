from pathlib import Path

from alembic.config import Config
from alembic.script import ScriptDirectory
from sqlalchemy.dialects import postgresql
from sqlalchemy.orm import configure_mappers
from sqlalchemy.schema import CreateTable

from app.db.models import Base


def test_migration_graph_has_a_follow_up_to_initial_schema():
    backend_dir = Path(__file__).resolve().parents[1]
    config = Config(str(backend_dir / "alembic.ini"))
    config.set_main_option("script_location", str(backend_dir / "migrations"))
    scripts = ScriptDirectory.from_config(config)

    head = scripts.get_current_head()
    assert head == "0007_runtime_model_compatibility"
    assert scripts.get_revision(head).down_revision == "0006_provider_cache_entries"

    rev1 = scripts.get_revision("0001_initial_schema")
    assert rev1 is not None
    assert rev1.down_revision is None

    rev2 = scripts.get_revision("0002_guest_sync")
    assert rev2.down_revision == "0001_initial_schema"


def test_guest_sync_migration_is_reversible_and_only_alters_existing_tables():
    migration_file = Path(__file__).resolve().parents[1] / "migrations/versions/0002_guest_sync_and_provenance.py"
    source = migration_file.read_text()

    assert "def upgrade()" in source
    assert "def downgrade()" in source
    assert "CREATE TABLE" not in source.upper()
    assert "DROP TABLE" not in source.upper()


def test_preference_tombstone_migration_is_reversible_and_only_adds_a_column():
    migration_file = (
        Path(__file__).resolve().parents[1]
        / "migrations/versions/0003_preference_tombstones.py"
    )
    source = migration_file.read_text()

    assert 'revision = "0003_preference_tombstones"' in source
    assert 'down_revision = "0002_guest_sync"' in source
    assert 'sa.Column("deleted_at", sa.DateTime(timezone=True), nullable=True)' in source
    assert 'op.drop_column("user_preferences", "deleted_at")' in source


def test_forward_migration_adds_token_expiry_and_only_uncovered_foreign_key_indexes():
    migration_file = (
        Path(__file__).resolve().parents[1]
        / "migrations/versions/0004_device_token_lifecycle_and_fk_indexes.py"
    )
    source = migration_file.read_text()

    assert 'revision = "0004_device_token_lifecycle"' in source
    assert 'down_revision = "0003_preference_tombstones"' in source
    assert '"token_expires_at"' in source
    assert "WHERE token_hash IS NOT NULL AND token_expires_at IS NULL" in source
    assert '"ix_place_categories_parent_id"' in source
    assert '"ix_saved_places_place_id"' in source
    assert '"ix_hazard_status_history_hazard_id"' in source
    assert "normalized_check" in source
    assert "deleted_at IS NOT NULL" in source
    assert '"ix_hazard_reports_device_submitted"' not in source
    assert '"ix_sync_events_device_pending"' not in source
    assert "DROP TABLE" not in source.upper()


def test_forward_migration_adds_recovery_and_payload_hashes_without_guessing_legacy_values():
    migration_file = (
        Path(__file__).resolve().parents[1]
        / "migrations/versions/0005_device_recovery_hash.py"
    )
    source = migration_file.read_text()

    assert 'revision = "0005_device_recovery_hash"' in source
    assert 'down_revision = "0004_device_token_lifecycle"' in source
    assert '"recovery_token_hash"' in source
    assert '"request_hash"' in source
    assert "nullable=True" in source
    assert "UPDATE " not in source.upper()
    assert "DROP TABLE" not in source.upper()
    assert "raise RuntimeError" in source


def test_provider_cache_migration_adds_cache_table_and_expiry_indexes():
    migration_file = (
        Path(__file__).resolve().parents[1]
        / "migrations/versions/0006_provider_cache_entries.py"
    )
    source = migration_file.read_text()

    assert 'revision = "0006_provider_cache_entries"' in source
    assert 'down_revision = "0005_device_recovery_hash"' in source
    assert '"provider_cache_entries"' in source
    assert '"ix_provider_cache_entries_cache_key"' in source
    assert '"ix_provider_cache_entries_provider_name"' in source
    assert '"ix_provider_cache_entries_expires_at"' in source
    assert "DROP TABLE" not in source.upper()
    assert "raise RuntimeError" in source


def test_orm_mappings_match_the_existing_database_tables():
    expected_tables = {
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
        "provider_cache_entries",
    }

    configure_mappers()
    assert set(Base.metadata.tables) == expected_tables
    for table in Base.metadata.sorted_tables:
        assert "CREATE TABLE" in str(CreateTable(table).compile(dialect=postgresql.dialect()))


def test_orm_metadata_includes_existing_integrity_constraints():
    saved_place_constraints = {
        constraint.name for constraint in Base.metadata.tables["saved_places"].constraints
    }
    expected_checks = {
        "emergency_facilities": (
            "emergency_facilities_verification_status_check",
            "verification_status IN ('unverified','pending','verified','rejected')",
        ),
        "hazard_reports": (
            "hazard_reports_status_check",
            "status IN ('submitted','pending_review','verified','rejected','resolved','expired')",
        ),
        "data_import_runs": (
            "data_import_runs_status_check",
            "status IN ('running','succeeded','failed','cancelled')",
        ),
    }

    for table_name, (constraint_name, expression) in expected_checks.items():
        checks = [
            constraint
            for constraint in Base.metadata.tables[table_name].constraints
            if constraint.__class__.__name__ == "CheckConstraint"
        ]
        assert len(checks) == 1
        assert checks[0].name == constraint_name
        assert str(checks[0].sqltext) == expression

    assert "saved_places_check" in saved_place_constraints
    assert Base.metadata.tables["user_preferences"].c.deleted_at.nullable
    assert Base.metadata.tables["device_installations"].c.token_expires_at.nullable
    assert Base.metadata.tables["device_installations"].c.recovery_token_hash.nullable
    assert Base.metadata.tables["sync_events"].c.request_hash.nullable
    assert {
        "ix_place_categories_parent_id"
    } <= {index.name for index in Base.metadata.tables["place_categories"].indexes}
    assert {
        "ix_saved_places_place_id"
    } <= {index.name for index in Base.metadata.tables["saved_places"].indexes}
    assert {
        "ix_hazard_status_history_hazard_id"
    } <= {index.name for index in Base.metadata.tables["hazard_status_history"].indexes}
    assert {
        "ix_provider_cache_entries_cache_key",
        "ix_provider_cache_entries_provider_name",
        "ix_provider_cache_entries_expires_at",
    } <= {index.name for index in Base.metadata.tables["provider_cache_entries"].indexes}
