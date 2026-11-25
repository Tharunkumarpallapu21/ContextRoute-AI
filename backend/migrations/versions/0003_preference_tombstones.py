"""Preserve guest preference versions after deletes.

Revision ID: 0003_preference_tombstones
Revises: 0002_guest_sync
"""
from alembic import op
import sqlalchemy as sa

revision = "0003_preference_tombstones"
down_revision = "0002_guest_sync"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "user_preferences",
        sa.Column("deleted_at", sa.DateTime(timezone=True), nullable=True),
    )


def downgrade() -> None:
    op.drop_column("user_preferences", "deleted_at")
