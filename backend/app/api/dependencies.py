from typing import Generator, Optional
from fastapi import Depends, Header
from sqlalchemy.orm import Session

from app.core.exceptions import UnauthorizedError
from app.core.security import hash_token
from app.db.session import get_db
from app.models.guest_session import GuestDeviceSession
from app.repositories.guest_session_repository import GuestSessionRepository

def get_db_session() -> Generator[Session, None, None]:
    """Dependency for injecting a database session."""
    yield from get_db()

def get_required_guest_token(
    x_guest_token: Optional[str] = Header(None, alias="X-Guest-Token")
) -> str:
    """Extracts required X-Guest-Token header or raises 401 UnauthorizedError."""
    if not x_guest_token or not x_guest_token.strip():
        raise UnauthorizedError("X-Guest-Token header is required for this operation.")
    return x_guest_token.strip()

def get_current_guest_session(
    db: Session = Depends(get_db_session),
    x_guest_token: Optional[str] = Header(None, alias="X-Guest-Token")
) -> GuestDeviceSession:
    """Extracts required X-Guest-Token header, hashes it, and resolves active non-expired session."""
    if not x_guest_token or not x_guest_token.strip():
        raise UnauthorizedError("X-Guest-Token header is required for this operation.")

    raw_token = x_guest_token.strip()
    token_hash = hash_token(raw_token)

    token_record = GuestSessionRepository.get_active_token_record_by_hash(db, token_hash)
    if not token_record or not token_record.session or token_record.session.is_revoked:
        raise UnauthorizedError("Guest session token is invalid or expired.")

    GuestSessionRepository.touch_last_active(db, token_record.session)
    return token_record.session

def get_optional_guest_session(
    db: Session = Depends(get_db_session),
    x_guest_token: Optional[str] = Header(None, alias="X-Guest-Token")
) -> Optional[GuestDeviceSession]:
    """Returns None if X-Guest-Token is omitted; validates strictly if provided."""
    if not x_guest_token or not x_guest_token.strip():
        return None

    return get_current_guest_session(db=db, x_guest_token=x_guest_token)
