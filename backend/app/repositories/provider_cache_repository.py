from datetime import timedelta
from typing import Any, Optional

from sqlalchemy import delete, select
from sqlalchemy.dialects.postgresql import insert as pg_insert
from sqlalchemy.orm import Session

from app.db.models import ProviderCacheEntry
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
        """Atomically upsert a cache entry so concurrent route requests cannot race on the unique key."""
        now = utc_now()
        stmt = pg_insert(ProviderCacheEntry).values(
            cache_key=cache_key,
            provider_name=provider_name,
            endpoint_type=endpoint_type,
            response_payload=payload,
            created_at=now,
            expires_at=now + timedelta(seconds=ttl_seconds),
        )
        stmt = stmt.on_conflict_do_update(
            index_elements=[ProviderCacheEntry.cache_key],
            set_={
                "provider_name": provider_name,
                "endpoint_type": endpoint_type,
                "response_payload": payload,
                "created_at": now,
                "expires_at": now + timedelta(seconds=ttl_seconds),
            },
        )
        db.execute(stmt)
        db.commit()

    @staticmethod
    def cleanup_expired(db: Session) -> int:
        now = utc_now()
        stmt = delete(ProviderCacheEntry).where(ProviderCacheEntry.expires_at <= now)
        result = db.execute(stmt)
        db.commit()
        return result.rowcount or 0
