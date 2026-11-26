"""Add guest credentials, mutation idempotency and sync versions.

Revision ID: 0002_guest_sync
Revises: 0001_initial
"""
from alembic import op
import sqlalchemy as sa

revision = "0002_guest_sync"
down_revision = "0001_initial_schema"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "device_installations",
        sa.Column("token_hash", sa.String(length=64), nullable=True),
    )
    op.add_column(
        "saved_places",
        sa.Column("version", sa.BigInteger(), server_default=sa.text("1"), nullable=False),
    )
    op.add_column(
        "hazard_reports",
        sa.Column(
            "source",
            sa.String(length=32),
            server_default=sa.text("'community'"),
            nullable=False,
        ),
    )
    op.add_column(
        "hazard_reports",
        sa.Column("idempotency_key", sa.UUID(), nullable=True),
    )
    op.create_index(
        "uq_hazard_reports_device_idempotency",
        "hazard_reports",
        ["device_id", "idempotency_key"],
        unique=True,
        postgresql_where=sa.text(
            "device_id IS NOT NULL AND idempotency_key IS NOT NULL"
        ),
    )
    op.create_index(
        "ix_hazard_reports_device_submitted",
        "hazard_reports",
        ["device_id", "submitted_at"],
    )
    op.add_column(
        "sync_events",
        sa.Column("client_event_id", sa.UUID(), nullable=True),
    )
    op.create_unique_constraint(
        "uq_sync_events_device_client_event",
        "sync_events",
        ["device_id", "client_event_id"],
    )
    op.create_index(
        "ix_sync_events_device_pending",
        "sync_events",
        ["device_id", "processed_at", "created_at"],
    )


def downgrade() -> None:
    op.drop_constraint(
        "uq_sync_events_device_client_event",
        "sync_events",
        type_="unique",
    )
    op.drop_index("ix_sync_events_device_pending", table_name="sync_events")
    op.drop_column("sync_events", "client_event_id")
    op.drop_index("ix_hazard_reports_device_submitted", table_name="hazard_reports")
    op.drop_index(
        "uq_hazard_reports_device_idempotency",
        table_name="hazard_reports",
    )
    op.drop_column("hazard_reports", "idempotency_key")
    op.drop_column("hazard_reports", "source")
    op.drop_column("saved_places", "version")
    op.drop_column("device_installations", "token_hash")
