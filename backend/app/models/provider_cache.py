import uuid
from typing import Any
from sqlalchemy import DateTime, String, JSON
from sqlalchemy.dialects.postgresql import JSONB, UUID
from sqlalchemy.orm import Mapped, mapped_column
from app.db.base import Base
from app.models.utils import generate_uuid, utc_now

class ProviderCacheEntry(Base):
    __tablename__ = "provider_cache_entries"

    id: Mapped[uuid.UUID] = mapped_column(UUID(as_uuid=True), primary_key=True, default=generate_uuid)
    cache_key: Mapped[str] = mapped_column(String(255), unique=True, index=True, nullable=False)
    provider_name: Mapped[str] = mapped_column(String(50), index=True, nullable=False)
    endpoint_type: Mapped[str] = mapped_column(String(50), nullable=False)
    response_payload: Mapped[Any] = mapped_column(JSON().with_variant(JSONB, "postgresql"), nullable=False)

    created_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), default=utc_now, nullable=False)
    expires_at: Mapped[DateTime] = mapped_column(DateTime(timezone=True), index=True, nullable=False)
