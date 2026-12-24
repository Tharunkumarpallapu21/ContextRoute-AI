"""Index the active places name search and sorted catalog results.

Revision ID: 0006_active_place_search
Revises: 0005_device_recovery_hash
"""
from alembic import op

revision = "0006_active_place_search"
down_revision = "0005_device_recovery_hash"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Run only against staging after checking pg_trgm privileges and existing indexes.
    op.execute("CREATE EXTENSION IF NOT EXISTS pg_trgm")
    op.execute("CREATE INDEX ix_places_active_name_id ON places (name, id) WHERE is_active = TRUE")
    op.execute("CREATE INDEX ix_places_active_name_trgm ON places USING gin (name gin_trgm_ops) WHERE is_active = TRUE")


def downgrade() -> None:
    op.drop_index("ix_places_active_name_trgm", table_name="places")
    op.drop_index("ix_places_active_name_id", table_name="places")
    # Do not drop an extension potentially shared by other applications.
