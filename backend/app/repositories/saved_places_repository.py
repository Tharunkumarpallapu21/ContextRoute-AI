from uuid import UUID
from typing import List, Optional
from sqlalchemy import delete, select
from sqlalchemy.orm import Session
from app.core.exceptions import NotFoundError
from app.models.saved_place import SavedPlace
from app.models.utils import utc_now

class SavedPlacesRepository:
    @staticmethod
    def get_by_session_id(db: Session, session_id: UUID) -> List[SavedPlace]:
        stmt = select(SavedPlace).where(SavedPlace.session_id == session_id).order_by(SavedPlace.created_at.desc())
        return list(db.execute(stmt).scalars().all())

    @staticmethod
    def toggle_place(db: Session, session_id: UUID, destination_id: str, user_note: Optional[str] = None) -> bool:
        stmt = select(SavedPlace).where(SavedPlace.session_id == session_id, SavedPlace.destination_id == destination_id)
        existing = db.execute(stmt).scalar_one_or_none()
        now = utc_now()
        if existing:
            db.delete(existing)
            db.commit()
            return False
        else:
            place = SavedPlace(
                session_id=session_id,
                destination_id=destination_id,
                user_note=user_note,
                created_at=now,
                updated_at=now,
            )
            db.add(place)
            db.commit()
            return True

    @staticmethod
    def update_note(db: Session, session_id: UUID, destination_id: str, user_note: Optional[str]) -> SavedPlace:
        stmt = select(SavedPlace).where(SavedPlace.session_id == session_id, SavedPlace.destination_id == destination_id)
        place = db.execute(stmt).scalar_one_or_none()
        if not place:
            raise NotFoundError(f"Saved place '{destination_id}' not found for this guest session.")

        place.user_note = user_note
        place.updated_at = utc_now()
        db.commit()
        db.refresh(place)
        return place

    @staticmethod
    def delete_single_place(db: Session, session_id: UUID, destination_id: str) -> bool:
        stmt = select(SavedPlace).where(SavedPlace.session_id == session_id, SavedPlace.destination_id == destination_id)
        place = db.execute(stmt).scalar_one_or_none()
        if not place:
            return False
        db.delete(place)
        db.commit()
        return True

    @staticmethod
    def clear_all_places(db: Session, session_id: UUID) -> int:
        stmt = delete(SavedPlace).where(SavedPlace.session_id == session_id)
        result = db.execute(stmt)
        db.commit()
        return result.rowcount
