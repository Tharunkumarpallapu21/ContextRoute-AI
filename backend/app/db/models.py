from datetime import datetime
from typing import Any
from uuid import UUID

from sqlalchemy import (
    BigInteger,
    Boolean,
    CheckConstraint,
    DateTime,
    ForeignKey,
    Index,
    Integer,
    Numeric,
    String,
    Text,
    UniqueConstraint,
    text,
)
from sqlalchemy.dialects.postgresql import JSONB, UUID as PostgreSQLUUID
from sqlalchemy.orm import DeclarativeBase, Mapped, mapped_column, relationship
from sqlalchemy.types import UserDefinedType


class GeographyPoint(UserDefinedType[Any]):
    cache_ok = True

    def get_col_spec(self, **kw: Any) -> str:
        return "GEOGRAPHY(POINT,4326)"


class Base(DeclarativeBase):
    pass


class PlaceCategory(Base):
    __tablename__ = "place_categories"
    __table_args__ = (
        Index("ix_place_categories_parent_id", "parent_id"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    slug: Mapped[str] = mapped_column(String(80), unique=True)
    name: Mapped[str] = mapped_column(String(160))
    parent_id: Mapped[UUID | None] = mapped_column(ForeignKey("place_categories.id"))
    icon_key: Mapped[str | None] = mapped_column(String(100))
    is_active: Mapped[bool] = mapped_column(Boolean, server_default=text("TRUE"))
    sort_order: Mapped[int] = mapped_column(Integer, server_default=text("0"))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))


class Place(Base):
    __tablename__ = "places"
    __table_args__ = (
        UniqueConstraint("source", "source_id"),
        Index("ix_places_location", "location", postgresql_using="gist"),
        Index("ix_places_category_active", "category_id", "is_active"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    source: Mapped[str] = mapped_column(String(80))
    source_id: Mapped[str] = mapped_column(String(180))
    name: Mapped[str] = mapped_column(Text)
    description: Mapped[str | None] = mapped_column(Text)
    category_id: Mapped[UUID | None] = mapped_column(ForeignKey("place_categories.id"))
    location: Mapped[Any] = mapped_column(GeographyPoint())
    address: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))
    phone: Mapped[str | None] = mapped_column(String(80))
    website: Mapped[str | None] = mapped_column(Text)
    properties: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))
    is_active: Mapped[bool] = mapped_column(Boolean, server_default=text("TRUE"))
    source_updated_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    imported_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    category: Mapped[PlaceCategory | None] = relationship()


class EmergencyFacility(Base):
    __tablename__ = "emergency_facilities"
    __table_args__ = (
        UniqueConstraint("source", "source_id"),
        CheckConstraint(
            "verification_status IN ('unverified','pending','verified','rejected')",
            name="emergency_facilities_verification_status_check",
        ),
        Index("ix_emergency_facilities_location", "location", postgresql_using="gist"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    source: Mapped[str] = mapped_column(String(80))
    source_id: Mapped[str] = mapped_column(String(180))
    name: Mapped[str] = mapped_column(Text)
    facility_type: Mapped[str] = mapped_column(String(80))
    location: Mapped[Any] = mapped_column(GeographyPoint())
    address: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))
    phone: Mapped[str | None] = mapped_column(String(80))
    verification_status: Mapped[str] = mapped_column(String(32), server_default=text("'unverified'"))
    last_verified_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    source_updated_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    imported_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))


class DeviceInstallation(Base):
    __tablename__ = "device_installations"

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True)
    token_hash: Mapped[str | None] = mapped_column(String(64))
    recovery_token_hash: Mapped[str | None] = mapped_column(String(64))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    last_seen_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    app_version: Mapped[str | None] = mapped_column(String(40))
    platform: Mapped[str] = mapped_column(String(30), server_default=text("'android'"))
    revoked_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    token_expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))


class SavedPlace(Base):
    __tablename__ = "saved_places"
    __table_args__ = (
        CheckConstraint(
            "place_id IS NOT NULL OR custom_location IS NOT NULL OR deleted_at IS NOT NULL",
            name="saved_places_check",
        ),
        Index("ix_saved_places_device", "device_id", "updated_at"),
        Index("ix_saved_places_place_id", "place_id"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    device_id: Mapped[UUID] = mapped_column(ForeignKey("device_installations.id", ondelete="CASCADE"))
    place_id: Mapped[UUID | None] = mapped_column(ForeignKey("places.id", ondelete="SET NULL"))
    custom_name: Mapped[str | None] = mapped_column(Text)
    custom_location: Mapped[Any | None] = mapped_column(GeographyPoint())
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    deleted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    version: Mapped[int] = mapped_column(BigInteger, server_default=text("1"))


class UserPreference(Base):
    __tablename__ = "user_preferences"

    device_id: Mapped[UUID] = mapped_column(ForeignKey("device_installations.id", ondelete="CASCADE"), primary_key=True)
    preferences: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))
    version: Mapped[int] = mapped_column(BigInteger, server_default=text("1"))
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    deleted_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))


class HazardReport(Base):
    __tablename__ = "hazard_reports"
    __table_args__ = (
        CheckConstraint(
            "status IN ('submitted','pending_review','verified','rejected','resolved','expired')",
            name="hazard_reports_status_check",
        ),
        Index("ix_hazard_reports_location", "location", postgresql_using="gist"),
        Index("ix_hazard_reports_status_time", "status", text("submitted_at DESC")),
        Index(
            "uq_hazard_reports_device_idempotency",
            "device_id",
            "idempotency_key",
            unique=True,
            postgresql_where=text("device_id IS NOT NULL AND idempotency_key IS NOT NULL"),
        ),
        Index(
            "ix_hazard_reports_device_submitted",
            "device_id",
            "submitted_at",
        ),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    device_id: Mapped[UUID | None] = mapped_column(ForeignKey("device_installations.id", ondelete="SET NULL"))
    hazard_type: Mapped[str] = mapped_column(String(80))
    description: Mapped[str | None] = mapped_column(Text)
    location: Mapped[Any] = mapped_column(GeographyPoint())
    direction_of_travel: Mapped[str | None] = mapped_column(String(40))
    severity_reported: Mapped[str | None] = mapped_column(String(24))
    status: Mapped[str] = mapped_column(String(32), server_default=text("'pending_review'"))
    submitted_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    source: Mapped[str] = mapped_column(String(32), server_default=text("'community'"))
    idempotency_key: Mapped[UUID | None] = mapped_column(PostgreSQLUUID(as_uuid=True))


class HazardStatusHistory(Base):
    __tablename__ = "hazard_status_history"
    __table_args__ = (
        Index("ix_hazard_status_history_hazard_id", "hazard_id"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    hazard_id: Mapped[UUID] = mapped_column(ForeignKey("hazard_reports.id", ondelete="CASCADE"))
    old_status: Mapped[str | None] = mapped_column(String(32))
    new_status: Mapped[str] = mapped_column(String(32))
    changed_by: Mapped[str] = mapped_column(String(80))
    reason: Mapped[str | None] = mapped_column(Text)
    changed_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))


class ProviderMetadata(Base):
    __tablename__ = "provider_metadata"

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    provider_key: Mapped[str] = mapped_column(String(100), unique=True)
    provider_type: Mapped[str] = mapped_column(String(60))
    enabled: Mapped[bool] = mapped_column(Boolean, server_default=text("FALSE"))
    configuration_ref: Mapped[str | None] = mapped_column(String(180))
    last_success_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    last_error_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    last_error_code: Mapped[str | None] = mapped_column(String(80))
    updated_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))


class DataImportRun(Base):
    __tablename__ = "data_import_runs"
    __table_args__ = (
        CheckConstraint(
            "status IN ('running','succeeded','failed','cancelled')",
            name="data_import_runs_status_check",
        ),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    provider_key: Mapped[str] = mapped_column(String(100))
    region_code: Mapped[str] = mapped_column(String(40))
    source_timestamp: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    started_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    completed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    status: Mapped[str] = mapped_column(String(24), server_default=text("'running'"))
    records_inserted: Mapped[int] = mapped_column(BigInteger, server_default=text("0"))
    records_updated: Mapped[int] = mapped_column(BigInteger, server_default=text("0"))
    records_rejected: Mapped[int] = mapped_column(BigInteger, server_default=text("0"))
    details: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))


class TrafficObservation(Base):
    __tablename__ = "traffic_observations"
    __table_args__ = (Index("ix_traffic_location", "location", postgresql_using="gist"),)

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    provider_key: Mapped[str] = mapped_column(String(100))
    source_id: Mapped[str | None] = mapped_column(String(180))
    location: Mapped[Any | None] = mapped_column(GeographyPoint())
    road_reference: Mapped[str | None] = mapped_column(String(180))
    congestion_level: Mapped[str | None] = mapped_column(String(32))
    speed_kph: Mapped[float | None] = mapped_column(Numeric(7, 2))
    observed_at: Mapped[datetime] = mapped_column(DateTime(timezone=True))
    retrieved_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    raw_attributes: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))


class RoadConditionReport(Base):
    __tablename__ = "road_condition_reports"
    __table_args__ = (Index("ix_road_conditions_location", "location", postgresql_using="gist"),)

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    source: Mapped[str] = mapped_column(String(80))
    source_id: Mapped[str | None] = mapped_column(String(180))
    condition_type: Mapped[str] = mapped_column(String(80))
    description: Mapped[str | None] = mapped_column(Text)
    location: Mapped[Any] = mapped_column(GeographyPoint())
    status: Mapped[str] = mapped_column(String(32), server_default=text("'unverified'"))
    observed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    retrieved_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    expires_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
    properties: Mapped[dict[str, Any]] = mapped_column(JSONB, server_default=text("'{}'::jsonb"))


class ProviderCacheEntry(Base):
    __tablename__ = "provider_cache_entries"
    __table_args__ = (
        Index("ix_provider_cache_entries_cache_key", "cache_key", unique=True),
        Index("ix_provider_cache_entries_provider_name", "provider_name"),
        Index("ix_provider_cache_entries_expires_at", "expires_at"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    cache_key: Mapped[str] = mapped_column(String(255))
    provider_name: Mapped[str] = mapped_column(String(50))
    endpoint_type: Mapped[str] = mapped_column(String(50))
    response_payload: Mapped[Any] = mapped_column(JSONB)
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    expires_at: Mapped[datetime] = mapped_column(DateTime(timezone=True))


class SyncEvent(Base):
    __tablename__ = "sync_events"
    __table_args__ = (
        UniqueConstraint(
            "device_id",
            "client_event_id",
            name="uq_sync_events_device_client_event",
        ),
        Index("ix_sync_events_device_pending", "device_id", "processed_at", "created_at"),
    )

    id: Mapped[UUID] = mapped_column(PostgreSQLUUID(as_uuid=True), primary_key=True, server_default=text("gen_random_uuid()"))
    device_id: Mapped[UUID] = mapped_column(ForeignKey("device_installations.id", ondelete="CASCADE"))
    client_event_id: Mapped[UUID | None] = mapped_column(PostgreSQLUUID(as_uuid=True))
    entity_type: Mapped[str] = mapped_column(String(80))
    entity_id: Mapped[UUID]
    operation: Mapped[str] = mapped_column(String(24))
    client_version: Mapped[int | None] = mapped_column(BigInteger)
    server_version: Mapped[int | None] = mapped_column(BigInteger)
    request_hash: Mapped[str | None] = mapped_column(String(64))
    created_at: Mapped[datetime] = mapped_column(DateTime(timezone=True), server_default=text("NOW()"))
    processed_at: Mapped[datetime | None] = mapped_column(DateTime(timezone=True))
