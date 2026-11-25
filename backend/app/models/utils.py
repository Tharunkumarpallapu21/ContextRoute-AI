from datetime import datetime, timezone
import uuid

def utc_now() -> datetime:
    """Returns the current timezone-aware UTC datetime."""
    return datetime.now(timezone.utc)

def generate_uuid() -> uuid.UUID:
    """Generates a random UUID4."""
    return uuid.uuid4()
