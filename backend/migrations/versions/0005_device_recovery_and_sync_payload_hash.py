"""Add device recovery hashes and payload-bound sync event deduplication.

Revision ID: 0005_device_recovery_payload_hash
Revises: 0004_device_token_lifecycle
"""
from alembic import op
import sqlalchemy as sa


revision = "0005_device_recovery_payload_hash"
down_revision = "0004_device_token_lifecycle"
branch_labels = None
depends_on = None


def upgrade() -> None:
    # Existing rows cannot be assigned recovery credentials or payload hashes
    # without client-provided secrets and the original event payloads.
    op.add_column(
        "device_installations",
        sa.Column("recovery_token_hash", sa.String(length=64), nullable=True),
    )
    op.add_column(
        "sync_events",
        sa.Column("request_hash", sa.String(length=64), nullable=True),
    )


def downgrade() -> None:
    raise RuntimeError(
        "This migration establishes device recovery and payload-bound idempotency; "
        "review and plan a forward correction instead of downgrading."
    )
