from uuid import UUID
from typing import Optional
from sqlalchemy import select
from sqlalchemy.orm import Session
from app.models.user_preferences import UserTravelPreferences
from app.models.utils import utc_now
from app.schemas.preferences import TravelPreferencesPayload

class PreferencesRepository:
    @staticmethod
    def get_by_session_id(db: Session, session_id: UUID) -> Optional[UserTravelPreferences]:
        stmt = select(UserTravelPreferences).where(UserTravelPreferences.session_id == session_id)
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def upsert(db: Session, session_id: UUID, payload: TravelPreferencesPayload) -> UserTravelPreferences:
        existing = PreferencesRepository.get_by_session_id(db, session_id)
        now = utc_now()
        if existing:
            existing.selected_purpose = payload.selected_purpose
            existing.travelling_with = payload.travelling_with
            existing.assistance_requirements = payload.assistance_requirements
            existing.selected_vehicle = payload.selected_vehicle
            existing.route_preferences = payload.route_preferences
            existing.updated_at = now
            prefs = existing
        else:
            prefs = UserTravelPreferences(
                session_id=session_id,
                selected_purpose=payload.selected_purpose,
                travelling_with=payload.travelling_with,
                assistance_requirements=payload.assistance_requirements,
                selected_vehicle=payload.selected_vehicle,
                route_preferences=payload.route_preferences,
                created_at=now,
                updated_at=now,
            )
            db.add(prefs)

        db.commit()
        db.refresh(prefs)
        return prefs
