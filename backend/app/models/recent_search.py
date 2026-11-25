import uuid
from typing import Optional
from sqlalchemy import BigInteger, CheckConstraint, DateTime, Float, ForeignKey, String
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class RecentSearch(Base):
    __tablename__ = "recent_searches"
    __table_args__ = (
        CheckConstraint("kind IN ('START_LOCATION', 'DESTINATION', 'ROUTE_PAIR')", name="kind"),
        CheckConstraint("latitude IS NULL OR (latitude >= -90.0 AND latitude <= 90.0)", name="latitude"),
        CheckConstraint("longitude IS NULL OR (longitude >= -180.0 AND longitude <= 180.0)", name="longitude"),
        CheckConstraint("start_lat IS NULL OR (start_lat >= -90.0 AND start_lat <= 90.0)", name="start_lat"),
        CheckConstraint("start_lon IS NULL OR (start_lon >= -180.0 AND start_lon <= 180.0)", name="start_lon"),
    )

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    session_id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="CASCADE"), index=True, nullable=False)
    entry_id: Mapped[str] = mapped_column(String(100), unique=True, index=True, nullable=False)
    kind: Mapped[str] = mapped_column(String(30), nullable=False)

    primary_label: Mapped[str] = mapped_column(String(255), nullable=False)
    secondary_label: Mapped[str] = mapped_column(String(255), nullable=False)
    latitude: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    longitude: Mapped[Optional[float]] = mapped_column(Float, nullable=True)

    start_label: Mapped[Optional[str]] = mapped_column(String(255), nullable=True)
    start_lat: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    start_lon: Mapped[Optional[float]] = mapped_column(Float, nullable=True)
    destination_id: Mapped[Optional[str]] = mapped_column(String(100), nullable=True)

    timestamp_millis: Mapped[int] = mapped_column(BigInteger, index=True, nullable=False)
    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)

    session: Mapped["GuestDeviceSession"] = relationship("GuestDeviceSession", back_populates="recent_searches")
