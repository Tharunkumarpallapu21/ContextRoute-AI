from datetime import datetime, timezone

from app.schemas.common import Freshness


def freshness_for(
    observed_at: datetime | None,
    expires_at: datetime | None,
    stale_after_seconds: int,
    *,
    provider_is_live: bool = False,
) -> Freshness:
    if observed_at is None:
        return "unavailable"
    now = datetime.now(timezone.utc)
    if observed_at.tzinfo is None:
        observed_at = observed_at.replace(tzinfo=timezone.utc)
    if expires_at is not None:
        if expires_at.tzinfo is None:
            expires_at = expires_at.replace(tzinfo=timezone.utc)
        if expires_at <= now:
            return "stale"
    age_seconds = (now - observed_at).total_seconds()
    if age_seconds > stale_after_seconds or age_seconds < -300:
        return "stale"
    return "live" if provider_is_live and age_seconds <= 300 else "recently_refreshed"
