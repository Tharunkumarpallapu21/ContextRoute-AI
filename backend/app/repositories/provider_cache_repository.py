from datetime import timedelta
from typing import Any, Optional
from sqlalchemy import delete, select
from sqlalchemy.orm import Session

from app.models.provider_cache import ProviderCacheEntry
from app.models.utils import utc_now

class ProviderCacheRepository:
    @staticmethod
    def get_cached_payload(db: Session, cache_key: str) -> Optional[Any]:
        now = utc_now()
        stmt = select(ProviderCacheEntry).where(
            ProviderCacheEntry.cache_key == cache_key,
            ProviderCacheEntry.expires_at > now,
        )
        entry = db.execute(stmt).scalar_one_or_none()
        return entry.response_payload if entry else None

    @staticmethod
    def set_cached_payload(
        db: Session,
        cache_key: str,
        provider_name: str,
        endpoint_type: str,
        payload: Any,
        ttl_seconds: int = 3600,
    ) -> None:
        now = utc_now()
        expires_at = now + timedelta(seconds=ttl_seconds)

        stmt = select(ProviderCacheEntry).where(ProviderCacheEntry.cache_key == cache_key)
        existing = db.execute(stmt).scalar_one_or_none()

        if existing:
            existing.response_payload = payload
            existing.expires_at = expires_at
        else:
            entry = ProviderCacheEntry(
                cache_key=cache_key,
                provider_name=provider_name,
                endpoint_type=endpoint_type,
                response_payload=payload,
                created_at=now,
                expires_at=expires_at,
            )
            db.add(entry)

        db.commit()

    @staticmethod
    def cleanup_expired(db: Session) -> int:
        now = utc_now()
        stmt = delete(ProviderCacheEntry).where(ProviderCacheEntry.expires_at <= now)
        result = db.execute(stmt)
        db.commit()
        return result.rowcount
