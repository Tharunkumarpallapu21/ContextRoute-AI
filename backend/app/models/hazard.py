import uuid
from typing import Any, List, Optional
from geoalchemy2 import Geography
from sqlalchemy import BigInteger, CheckConstraint, DateTime, Float, ForeignKey, String, Text
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class HazardReport(Base):
    __tablename__ = "hazard_reports"
    __table_args__ = (
        CheckConstraint("latitude >= -90.0 AND latitude <= 90.0", name="latitude"),
        CheckConstraint("longitude >= -180.0 AND longitude <= 180.0", name="longitude"),
        CheckConstraint("status IN ('ACTIVE', 'RESOLVED', 'DISMISSED')", name="status"),
    )

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    report_id: Mapped[str] = mapped_column(String(50), unique=True, index=True, nullable=False)
    client_report_id: Mapped[str] = mapped_column(String(100), unique=True, index=True, nullable=False)
    session_id: Mapped[Optional[uuid.UUID]] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="SET NULL"), index=True, nullable=True)

    hazard_type: Mapped[str] = mapped_column(String(50), index=True, nullable=False)
    description: Mapped[str] = mapped_column(Text, nullable=False)
    latitude: Mapped[float] = mapped_column(Float, nullable=False)
    longitude: Mapped[float] = mapped_column(Float, nullable=False)
    geom: Mapped[Any] = mapped_column(Geography(geometry_type="POINT", srid=4326, spatial_index=True), nullable=True)

    location_name: Mapped[str] = mapped_column(String(255), nullable=False)
    photo_path: Mapped[Optional[str]] = mapped_column(String(500), nullable=True)
    status: Mapped[str] = mapped_column(String(20), default="ACTIVE", nullable=False)
    sync_status_label: Mapped[str] = mapped_column(String(100), default="Community-reported", nullable=False)

    created_at_millis: Mapped[int] = mapped_column(BigInteger, index=True, nullable=False)
    resolved_at_millis: Mapped[Optional[int]] = mapped_column(BigInteger, nullable=True)
    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    updated_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, onupdate=utc_now, nullable=False)

    session: Mapped[Optional["GuestDeviceSession"]] = relationship("GuestDeviceSession", back_populates="hazard_reports")
    status_history: Mapped[List["HazardStatusHistory"]] = relationship("HazardStatusHistory", back_populates="hazard", cascade="all, delete-orphan")


class HazardStatusHistory(Base):
    __tablename__ = "hazard_status_history"

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    hazard_id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), ForeignKey("hazard_reports.id", ondelete="CASCADE"), index=True, nullable=False)
    changed_by_session_id: Mapped[Optional[uuid.UUID]] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="SET NULL"), nullable=True)

    previous_status: Mapped[Optional[str]] = mapped_column(String(20), nullable=True)
    new_status: Mapped[str] = mapped_column(String(20), nullable=False)
    reason: Mapped[Optional[str]] = mapped_column(String(255), nullable=True)
    changed_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)

    hazard: Mapped["HazardReport"] = relationship("HazardReport", back_populates="status_history")
