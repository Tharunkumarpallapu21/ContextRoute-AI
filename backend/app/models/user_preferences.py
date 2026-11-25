import uuid
from typing import Any, List, Optional
from sqlalchemy import DateTime, ForeignKey, String, JSON
from sqlalchemy.dialects.postgresql import JSONB, UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class UserTravelPreferences(Base):
    __tablename__ = "user_preferences"

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    session_id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="CASCADE"), unique=True, nullable=False)

    selected_purpose: Mapped[Optional[str]] = mapped_column(String(50), nullable=True)
    travelling_with: Mapped[List[Any]] = mapped_column(JSON().with_variant(JSONB, "postgresql"), default=list, nullable=False)
    assistance_requirements: Mapped[List[Any]] = mapped_column(JSON().with_variant(JSONB, "postgresql"), default=list, nullable=False)
    selected_vehicle: Mapped[Optional[str]] = mapped_column(String(50), nullable=True)
    route_preferences: Mapped[List[Any]] = mapped_column(JSON().with_variant(JSONB, "postgresql"), default=list, nullable=False)

    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    updated_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, onupdate=utc_now, nullable=False)

    session: Mapped["GuestDeviceSession"] = relationship("GuestDeviceSession", back_populates="preferences")
