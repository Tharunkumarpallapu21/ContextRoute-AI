"""Add guest token expiration and indexes for foreign-key lookups.

Revision ID: 0004_device_token_lifecycle
Revises: 0003_preference_tombstones
"""
from alembic import op
import sqlalchemy as sa


revision = "0004_device_token_lifecycle"
down_revision = "0003_preference_tombstones"
branch_labels = None
depends_on = None


def upgrade() -> None:
    op.add_column(
        "device_installations",
        sa.Column("token_expires_at", sa.DateTime(timezone=True), nullable=True),
    )
    op.execute(
        "UPDATE device_installations "
        "SET token_expires_at = NOW() + INTERVAL '90 days' "
        "WHERE token_hash IS NOT NULL AND token_expires_at IS NULL"
    )
    op.execute(
        """
        DO $migration$
        DECLARE
            existing_check text;
            normalized_check text;
        BEGIN
            SELECT pg_get_constraintdef(oid)
            INTO existing_check
            FROM pg_constraint
            WHERE conrelid = 'public.saved_places'::regclass
              AND conname = 'saved_places_check'
              AND contype = 'c';

            IF existing_check IS NULL THEN
                RAISE EXCEPTION
                    'Expected public.saved_places_check was not found; inspect schema before upgrading';
            END IF;

            normalized_check := regexp_replace(
                lower(existing_check),
                '[()[:space:]]',
                '',
                'g'
            );

            IF normalized_check NOT IN (
                'checkplace_idisnotnullorcustom_locationisnotnull',
                'checkplace_idisnotnullorcustom_locationisnotnullordeleted_atisnotnull'
            ) THEN
                RAISE EXCEPTION
                    'public.saved_places_check differs from the expected baseline; inspect schema before upgrading';
            END IF;

            IF normalized_check = 'checkplace_idisnotnullorcustom_locationisnotnull' THEN
                ALTER TABLE public.saved_places
                    DROP CONSTRAINT saved_places_check;
                ALTER TABLE public.saved_places
                    ADD CONSTRAINT saved_places_check
                    CHECK (
                        place_id IS NOT NULL
                        OR custom_location IS NOT NULL
                        OR deleted_at IS NOT NULL
                    );
            END IF;
        END
        $migration$
        """
    )
    op.create_index(
        "ix_place_categories_parent_id",
        "place_categories",
        ["parent_id"],
    )
    op.create_index(
        "ix_saved_places_place_id",
        "saved_places",
        ["place_id"],
    )
    op.create_index(
        "ix_hazard_status_history_hazard_id",
        "hazard_status_history",
        ["hazard_id"],
    )


def downgrade() -> None:
    raise RuntimeError(
        "This forward-only migration contains guest token expiry state; "
        "review and plan a forward correction instead of downgrading."
    )
