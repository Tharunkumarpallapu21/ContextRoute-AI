from uuid import UUID
import uuid
from typing import List
from sqlalchemy import func, select, delete
from sqlalchemy.orm import Session
from app.models.recent_search import RecentSearch
from app.models.utils import utc_now
from app.schemas.recent_searches import RecentSearchCreateRequest

MAX_RECENT_SEARCHES_PER_SESSION = 50

class RecentSearchesRepository:
    @staticmethod
    def get_paginated(db: Session, session_id: UUID, limit: int = 20, offset: int = 0) -> tuple[List[RecentSearch], int]:
        count_stmt = select(func.count(RecentSearch.id)).where(RecentSearch.session_id == session_id)
        total = db.execute(count_stmt).scalar() or 0

        stmt = (
            select(RecentSearch)
            .where(RecentSearch.session_id == session_id)
            .order_by(RecentSearch.timestamp_millis.desc())
            .offset(offset)
            .limit(limit)
        )
        items = list(db.execute(stmt).scalars().all())
        return items, total

    @staticmethod
    def create_entry(db: Session, session_id: UUID, payload: RecentSearchCreateRequest) -> RecentSearch:
        now = utc_now()
        timestamp_millis = int(now.timestamp() * 1000)
        entry_id = f"rs_{uuid.uuid4()}"

        # Deduplicate recent entries with identical primary label and start label
        stmt_dedup = select(RecentSearch).where(
            RecentSearch.session_id == session_id,
            RecentSearch.kind == payload.kind,
            RecentSearch.primary_label == payload.primary_label,
            RecentSearch.start_label == payload.start_label,
        )
        existing_dup = db.execute(stmt_dedup).scalar_one_or_none()
        if existing_dup:
            db.delete(existing_dup)

        entry = RecentSearch(
            session_id=session_id,
            entry_id=entry_id,
            kind=payload.kind,
            primary_label=payload.primary_label,
            secondary_label=payload.secondary_label,
            latitude=payload.latitude,
            longitude=payload.longitude,
            start_label=payload.start_label,
            start_lat=payload.start_lat,
            start_lon=payload.start_lon,
            destination_id=payload.destination_id,
            timestamp_millis=timestamp_millis,
            created_at=now,
        )
        db.add(entry)
        db.flush()

        # Prune oldest entries beyond limit
        all_entries_stmt = select(RecentSearch.id).where(RecentSearch.session_id == session_id).order_by(RecentSearch.timestamp_millis.desc())
        all_ids = list(db.execute(all_entries_stmt).scalars().all())
        if len(all_ids) > MAX_RECENT_SEARCHES_PER_SESSION:
            to_remove = all_ids[MAX_RECENT_SEARCHES_PER_SESSION:]
            db.execute(delete(RecentSearch).where(RecentSearch.id.in_(to_remove)))

        db.commit()
        db.refresh(entry)
        return entry

    @staticmethod
    def clear_all(db: Session, session_id: UUID) -> int:
        stmt = delete(RecentSearch).where(RecentSearch.session_id == session_id)
        result = db.execute(stmt)
        db.commit()
        return result.rowcount
