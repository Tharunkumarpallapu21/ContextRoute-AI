"""Create persistent provider response cache table.

Revision ID: 0006_provider_cache_entries
Revises: 0005_device_recovery_hash
"""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql


revision = "0006_provider_cache_entries"
down_revision = "0005_device_recovery_hash"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.create_table(
        "provider_cache_entries",
        sa.Column(
            "id",
            postgresql.UUID(as_uuid=True),
            primary_key=True,
            server_default=sa.text("gen_random_uuid()"),
        ),
        sa.Column("cache_key", sa.String(length=255), nullable=False),
        sa.Column("provider_name", sa.String(length=50), nullable=False),
        sa.Column("endpoint_type", sa.String(length=50), nullable=False),
        sa.Column("response_payload", postgresql.JSONB(astext_type=sa.Text()), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), server_default=sa.text("NOW()"), nullable=False),
        sa.Column("expires_at", sa.DateTime(timezone=True), nullable=False),
    )
    op.create_index(
        "ix_provider_cache_entries_cache_key",
        "provider_cache_entries",
        ["cache_key"],
        unique=True,
    )
    op.create_index(
        "ix_provider_cache_entries_provider_name",
        "provider_cache_entries",
        ["provider_name"],
    )
    op.create_index(
        "ix_provider_cache_entries_expires_at",
        "provider_cache_entries",
        ["expires_at"],
    )


def downgrade() -> None:
    raise RuntimeError(
        "Provider response cache is part of active geocoding reliability; "
        "review and plan a forward correction instead of dropping cache data."
    )
