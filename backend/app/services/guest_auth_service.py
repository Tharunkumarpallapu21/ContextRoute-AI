from datetime import datetime, timezone, timedelta
import logging
from sqlalchemy.orm import Session

from app.core.config import settings
from app.core.exceptions import UnauthorizedError
from app.core.security import generate_guest_token, generate_recovery_secret, hash_token, verify_token_hash
from app.models.guest_session import GuestDeviceSession
from app.models.utils import utc_now
from app.repositories.guest_session_repository import GuestSessionRepository
from app.schemas.auth import (
    GuestSessionCreateRequest,
    GuestSessionCreateResponse,
    GuestSessionRecoverRequest,
    GuestSessionRecoverResponse,
    GuestSessionRevokeResponse,
    GuestSessionRotateResponse,
    GuestSessionValidateResponse,
)

logger = logging.getLogger(__name__)

def _ensure_utc(dt: datetime) -> datetime:
    if dt is None:
        return datetime.min.replace(tzinfo=timezone.utc)
    if dt.tzinfo is None:
        return dt.replace(tzinfo=timezone.utc)
    return dt

class GuestAuthService:
    @staticmethod
    def create_guest_session(db: Session, payload: GuestSessionCreateRequest) -> GuestSessionCreateResponse:
        now = utc_now()
        expires_at = now + timedelta(days=settings.TOKEN_EXPIRE_DAYS)

        raw_token = generate_guest_token()
        token_hash = hash_token(raw_token)

        raw_secret = generate_recovery_secret()
        secret_hash = hash_token(raw_secret)

        existing = GuestSessionRepository.get_session_by_installation_id(db, payload.installation_id)
        if existing:
            # Cleanly handle reinstall / re-initialization on the same installation_id
            existing.recovery_secret_hash = secret_hash
            existing.device_info = payload.device_info
            existing.app_version = payload.app_version
            existing.is_revoked = False
            existing.expires_at = expires_at

            GuestSessionRepository.rotate_session_token(db, existing, token_hash, expires_at)
            session = existing
        else:
            session, _ = GuestSessionRepository.create_session_with_token(
                db=db,
                installation_id=payload.installation_id,
                recovery_secret_hash=secret_hash,
                token_hash=token_hash,
                device_info=payload.device_info,
                app_version=payload.app_version,
                expires_at=expires_at,
            )

        return GuestSessionCreateResponse(
            guest_token=raw_token,
            recovery_secret=raw_secret,
            installation_id=session.installation_id,
            created_at=session.created_at,
            expires_at=session.expires_at,
        )

    @staticmethod
    def validate_guest_session(db: Session, raw_token: str, session: GuestDeviceSession) -> GuestSessionValidateResponse:
        GuestSessionRepository.touch_last_active(db, session)
        return GuestSessionValidateResponse(
            valid=True,
            guest_token=raw_token,
            last_active=session.last_active_at,
        )

    @staticmethod
    def recover_guest_session(db: Session, payload: GuestSessionRecoverRequest) -> GuestSessionRecoverResponse:
        session = GuestSessionRepository.get_session_by_installation_id(db, payload.installation_id)
        now = utc_now()

        # Reject if session doesn't exist, is revoked, or expired
        if not session or session.is_revoked or _ensure_utc(session.expires_at) <= now:
            raise UnauthorizedError("Invalid installation ID or recovery secret.")

        # Verify recovery secret constant-time check
        if not verify_token_hash(payload.recovery_secret, session.recovery_secret_hash):
            raise UnauthorizedError("Invalid installation ID or recovery secret.")

        # Rotate token upon recovery
        raw_new_token = generate_guest_token()
        new_token_hash = hash_token(raw_new_token)
        new_expires_at = now + timedelta(days=settings.TOKEN_EXPIRE_DAYS)

        GuestSessionRepository.rotate_session_token(db, session, new_token_hash, new_expires_at)

        return GuestSessionRecoverResponse(
            guest_token=raw_new_token,
            recovery_secret=payload.recovery_secret,
            status="recovered",
        )

    @staticmethod
    def rotate_guest_token(db: Session, session: GuestDeviceSession) -> GuestSessionRotateResponse:
        raw_new_token = generate_guest_token()
        new_token_hash = hash_token(raw_new_token)
        expires_at = utc_now() + timedelta(days=settings.TOKEN_EXPIRE_DAYS)

        GuestSessionRepository.rotate_session_token(db, session, new_token_hash, expires_at)

        return GuestSessionRotateResponse(
            guest_token=raw_new_token,
            rotated_at=session.last_active_at,
        )

    @staticmethod
    def revoke_guest_session(db: Session, session: GuestDeviceSession) -> GuestSessionRevokeResponse:
        GuestSessionRepository.revoke_session(db, session)
        return GuestSessionRevokeResponse(status="revoked")
