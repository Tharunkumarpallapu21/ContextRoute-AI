import hashlib
import hmac
from collections.abc import Generator
from typing import Annotated
from uuid import UUID

from fastapi import Depends, Header, HTTPException, status
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.core.config import settings
from app.db.session import SessionLocal


def get_db() -> Generator[Session, None, None]:
    session = SessionLocal()
    try:
        yield session
    finally:
        session.close()


def require_guest_device(
    authorization: Annotated[str | None, Header()] = None,
    x_device_id: Annotated[UUID | None, Header()] = None,
    db: Session = Depends(get_db),
) -> UUID:
    scheme, separator, token = (authorization or "").partition(" ")
    if scheme.lower() != "bearer" or not separator or x_device_id is None:
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="A registered device ID and bearer token are required.",
            headers={"WWW-Authenticate": "Bearer"},
        )

    token = token.strip()
    if not token or len(token) > 256:
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid device credentials.")

    credentials = db.execute(
        text(
            "SELECT token_hash, token_expires_at FROM device_installations "
            "WHERE id = :device_id AND revoked_at IS NULL "
            "AND token_expires_at > NOW()"
        ),
        {"device_id": x_device_id},
    ).mappings().first()
    presented_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    stored_hash = credentials["token_hash"] if credentials is not None else None
    if not isinstance(stored_hash, str) or not hmac.compare_digest(stored_hash, presented_hash):
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Invalid device credentials.",
            headers={"WWW-Authenticate": "Bearer"},
        )
    db.execute(
        text("UPDATE device_installations SET last_seen_at = NOW() WHERE id = :device_id"),
        {"device_id": x_device_id},
    )
    db.commit()
    return x_device_id


def require_admin_token(
    x_admin_token: Annotated[str | None, Header()] = None,
) -> None:
    configured_token = settings.admin_api_token
    if configured_token is None:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Administrative status updates are not configured.",
        )
    if x_admin_token is None or not hmac.compare_digest(
        configured_token.get_secret_value(),
        x_admin_token,
    ):
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Administrative authorization required.")
