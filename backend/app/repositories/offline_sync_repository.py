from uuid import UUID
from typing import Optional
from sqlalchemy import select
from sqlalchemy.orm import Session
from app.models.offline_sync import OfflineSyncRecord
from app.models.utils import utc_now

class OfflineSyncRepository:
    @staticmethod
    def get_record(db: Session, session_id: UUID, entity_type: str, client_report_id: str) -> Optional[OfflineSyncRecord]:
        stmt = select(OfflineSyncRecord).where(
            OfflineSyncRecord.session_id == session_id,
            OfflineSyncRecord.entity_type == entity_type,
            OfflineSyncRecord.client_report_id == client_report_id,
        )
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def record_sync(
        db: Session, session_id: UUID, entity_type: str, client_report_id: str, server_entity_id: str
    ) -> OfflineSyncRecord:
        existing = OfflineSyncRepository.get_record(db, session_id, entity_type, client_report_id)
        if existing:
            return existing

        now = utc_now()
        rec = OfflineSyncRecord(
            session_id=session_id,
            client_report_id=client_report_id,
            entity_type=entity_type,
            server_entity_id=server_entity_id,
            sync_status="SYNCED",
            synced_at=now,
        )
        db.add(rec)
        db.commit()
        db.refresh(rec)
        return rec
