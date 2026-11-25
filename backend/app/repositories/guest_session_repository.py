from datetime import datetime
from typing import Optional
from sqlalchemy import select, update
from sqlalchemy.orm import Session, joinedload
from app.models.guest_session import GuestDeviceSession, GuestSessionToken
from app.models.utils import utc_now

class GuestSessionRepository:
    @staticmethod
    def get_session_by_installation_id(db: Session, installation_id: str) -> Optional[GuestDeviceSession]:
        stmt = select(GuestDeviceSession).where(GuestDeviceSession.installation_id == installation_id)
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def get_active_token_record_by_hash(db: Session, token_hash: str) -> Optional[GuestSessionToken]:
        now = utc_now()
        stmt = (
            select(GuestSessionToken)
            .options(joinedload(GuestSessionToken.session))
            .join(GuestDeviceSession)
            .where(
                GuestSessionToken.token_hash == token_hash,
                GuestSessionToken.is_active == True,
                GuestDeviceSession.is_revoked == False,
                GuestSessionToken.expires_at > now,
                GuestDeviceSession.expires_at > now,
            )
        )
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def create_session_with_token(
        db: Session,
        installation_id: str,
        recovery_secret_hash: str,
        token_hash: str,
        device_info: Optional[str],
        app_version: Optional[str],
        expires_at: datetime
    ) -> tuple[GuestDeviceSession, GuestSessionToken]:
        now = utc_now()
        session = GuestDeviceSession(
            installation_id=installation_id,
            recovery_secret_hash=recovery_secret_hash,
            device_info=device_info,
            app_version=app_version,
            is_revoked=False,
            created_at=now,
            updated_at=now,
            last_active_at=now,
            expires_at=expires_at,
        )
        db.add(session)
        db.flush()

        token_record = GuestSessionToken(
            session_id=session.id,
            token_hash=token_hash,
            is_active=True,
            created_at=now,
            expires_at=expires_at,
        )
        db.add(token_record)
        db.commit()
        db.refresh(session)
        db.refresh(token_record)
        return session, token_record

    @staticmethod
    def rotate_session_token(
        db: Session,
        session: GuestDeviceSession,
        new_token_hash: str,
        expires_at: datetime
    ) -> GuestSessionToken:
        now = utc_now()
        # Revoke all existing active tokens for this session
        db.execute(
            update(GuestSessionToken)
            .where(
                GuestSessionToken.session_id == session.id,
                GuestSessionToken.is_active == True,
            )
            .values(is_active=False, revoked_at=now)
        )

        new_token_record = GuestSessionToken(
            session_id=session.id,
            token_hash=new_token_hash,
            is_active=True,
            created_at=now,
            expires_at=expires_at,
        )
        db.add(new_token_record)

        session.last_active_at = now
        session.is_revoked = False
        db.commit()
        db.refresh(session)
        db.refresh(new_token_record)
        return new_token_record

    @staticmethod
    def revoke_session(db: Session, session: GuestDeviceSession) -> None:
        now = utc_now()
        session.is_revoked = True
        session.updated_at = now
        db.execute(
            update(GuestSessionToken)
            .where(
                GuestSessionToken.session_id == session.id,
                GuestSessionToken.is_active == True,
            )
            .values(is_active=False, revoked_at=now)
        )
        db.commit()

    @staticmethod
    def touch_last_active(db: Session, session: GuestDeviceSession) -> None:
        session.last_active_at = utc_now()
        db.commit()
