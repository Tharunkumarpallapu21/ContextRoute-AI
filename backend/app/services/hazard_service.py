import time
import uuid
from uuid import UUID
import logging
from typing import List, Optional, Tuple
from sqlalchemy.orm import Session

from app.models.guest_session import GuestDeviceSession
from app.repositories.hazard_repository import HazardRepository
from app.schemas.hazards import (
    HazardReportItem,
    HazardStatusDetailResponse,
    HazardStatusUpdateRequest,
    HazardStatusUpdateResponse,
    HazardSubmitRequest,
    HazardSubmitResponse,
    NearbyHazardsResponse,
)

logger = logging.getLogger(__name__)

class HazardService:
    @staticmethod
    def submit_hazard(
        db: Session, session: Optional[GuestDeviceSession], payload: HazardSubmitRequest
    ) -> Tuple[HazardSubmitResponse, bool]:
        session_id = session.id if session else None
        created_at_ms = payload.created_at_millis or int(time.time() * 1000)
        report_id = f"HAZ-{uuid.uuid4().hex[:8].upper()}"

        report, created = HazardRepository.create_report(
            db=db,
            session_id=session_id,
            report_id=report_id,
            client_report_id=payload.client_report_id,
            hazard_type=payload.hazard_type,
            description=payload.description,
            latitude=payload.latitude,
            longitude=payload.longitude,
            location_name=payload.location_name,
            photo_path=None,
            created_at_millis=created_at_ms,
        )

        resp = HazardSubmitResponse(
            report_id=report.report_id,
            client_report_id=report.client_report_id,
            status="SYNCED",
            sync_status_label="Community-reported",
            created_at_millis=report.created_at_millis,
        )
        return resp, created

    @staticmethod
    def get_nearby_hazards(
        db: Session, lat: float, lon: float, radius_km: float = 5.0, limit: int = 50
    ) -> NearbyHazardsResponse:
        db_hazards = HazardRepository.get_nearby_hazards(db, lat=lat, lon=lon, radius_km=radius_km, limit=limit)
        items = [
            HazardReportItem(
                report_id=h.report_id,
                hazard_type=h.hazard_type,
                description=h.description,
                latitude=h.latitude,
                longitude=h.longitude,
                location_name=h.location_name,
                photo_path=h.photo_path,
                created_at_millis=h.created_at_millis,
                local_status="SAVED_LOCALLY",
                sync_status_label="Community-reported",
            )
            for h in db_hazards
        ]
        return NearbyHazardsResponse(hazards=items)

    @staticmethod
    def get_hazard_status(db: Session, report_id: str) -> HazardStatusDetailResponse:
        report = HazardRepository.get_by_report_id(db, report_id)
        if not report:
            from app.core.exceptions import NotFoundError
            raise NotFoundError(f"Hazard report '{report_id}' not found.")

        return HazardStatusDetailResponse(
            report_id=report.report_id,
            hazard_type=report.hazard_type,
            status=report.status,
            location_name=report.location_name,
            created_at_millis=report.created_at_millis,
            resolved_at_millis=report.resolved_at_millis,
        )

    @staticmethod
    def update_hazard_status(
        db: Session, session: GuestDeviceSession, report_id: str, payload: HazardStatusUpdateRequest
    ) -> HazardStatusUpdateResponse:
        report = HazardRepository.update_status(
            db=db,
            report_id=report_id,
            new_status=payload.status,
            session_id=session.id,
        )
        return HazardStatusUpdateResponse(
            report_id=report.report_id,
            status=report.status,
            updated_at=report.updated_at,
        )
