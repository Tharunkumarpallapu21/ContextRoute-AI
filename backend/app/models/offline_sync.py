import uuid
from sqlalchemy import DateTime, ForeignKey, String, UniqueConstraint
from sqlalchemy.dialects.postgresql import UUID
from sqlalchemy.orm import Mapped, mapped_column, relationship
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class OfflineSyncRecord(Base):
    __tablename__ = "offline_sync_records"
    __table_args__ = (
        UniqueConstraint("session_id", "entity_type", "client_report_id", name="uq_offline_sync_records_session_entity_client"),
    )

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    session_id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), ForeignKey("guest_sessions.id", ondelete="CASCADE"), index=True, nullable=False)
    client_report_id: Mapped[str] = mapped_column(String(100), nullable=False)
    entity_type: Mapped[str] = mapped_column(String(50), default="hazard_report", nullable=False)
    server_entity_id: Mapped[str] = mapped_column(String(100), nullable=False)
    sync_status: Mapped[str] = mapped_column(String(30), default="SYNCED", nullable=False)

    synced_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)

    session: Mapped["GuestDeviceSession"] = relationship("GuestDeviceSession", back_populates="offline_sync_records")
