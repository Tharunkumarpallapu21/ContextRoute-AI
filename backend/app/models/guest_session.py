import uuid
from typing import List, Optional
from sqlalchemy import Boolean, DateTime, ForeignKey, String
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class GuestDeviceSession(Base):
    __tablename__ = "guest_sessions"

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    installation_id: Mapped[str] = mapped_column(String(255), unique=True, index=True, nullable=False)
    recovery_secret_hash: Mapped[str] = mapped_column(String(255), nullable=False)
    device_info: Mapped[Optional[str]] = mapped_column(String(255), nullable=True)
    app_version: Mapped[Optional[str]] = mapped_column(String(50), nullable=True)
    is_revoked: Mapped[bool] = mapped_column(Boolean, default=False, index=True, nullable=False)

    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    updated_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, onupdate=utc_now, nullable=False)
    last_active_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    expires_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), nullable=False)

    tokens: Mapped[List["GuestSessionToken"]] = relationship("GuestSessionToken", back_populates="session", cascade="all, delete-orphan")
    preferences: Mapped[Optional["UserTravelPreferences"]] = relationship("UserTravelPreferences", back_populates="session", uselist=False, cascade="all, delete-orphan")
    saved_places: Mapped[List["SavedPlace"]] = relationship("SavedPlace", back_populates="session", cascade="all, delete-orphan")
    recent_searches: Mapped[List["RecentSearch"]] = relationship("RecentSearch", back_populates="session", cascade="all, delete-orphan")
    hazard_reports: Mapped[List["HazardReport"]] = relationship("HazardReport", back_populates="session")
    offline_sync_records: Mapped[List["OfflineSyncRecord"]] = relationship("OfflineSyncRecord", back_populates="session", cascade="all, delete-orphan")


class GuestSessionToken(Base):
    __tablename__ = "guest_session_tokens"

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    session_id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="CASCADE"), index=True, nullable=False)
    token_hash: Mapped[str] = mapped_column(String(64), unique=True, index=True, nullable=False)
    is_active: Mapped[bool] = mapped_column(Boolean, default=True, index=True, nullable=False)

    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    expires_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), nullable=False)
    revoked_at: Mapped[Optional[DateTime]] = mapped_column(DateTime(timezone=True), nullable=True)

    session: Mapped["GuestDeviceSession"] = relationship("GuestDeviceSession", back_populates="tokens")
