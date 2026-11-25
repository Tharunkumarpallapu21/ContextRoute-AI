import logging
from typing import Optional
from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_current_guest_session, get_db_session, get_optional_guest_session
from app.models.guest_session import GuestDeviceSession
from app.schemas.hazards import (
    HazardStatusDetailResponse,
    HazardStatusUpdateRequest,
    HazardStatusUpdateResponse,
    HazardSubmitRequest,
    HazardSubmitResponse,
    HazardSyncBatchRequest,
    HazardSyncBatchResponse,
    NearbyHazardsResponse,
)
from app.services.hazard_service import HazardService
from app.services.offline_sync_service import OfflineSyncService

from fastapi.encoders import jsonable_encoder
from fastapi.responses import JSONResponse

router = APIRouter()
logger = logging.getLogger(__name__)

@router.post("", response_model=HazardSubmitResponse, summary="Submit Single Hazard Report")
async def submit_hazard(
    payload: HazardSubmitRequest,
    session: Optional[GuestDeviceSession] = Depends(get_optional_guest_session),
    db: Session = Depends(get_db_session),
):
    resp, created = HazardService.submit_hazard(db=db, session=session, payload=payload)
    return JSONResponse(
        status_code=status.HTTP_201_CREATED if created else status.HTTP_200_OK,
        content=jsonable_encoder(resp),
    )

@router.get("/nearby", response_model=NearbyHazardsResponse, summary="Get Nearby Hazards")
async def get_nearby_hazards(
    lat: float = Query(..., ge=-90.0, le=90.0),
    lon: float = Query(..., ge=-180.0, le=180.0),
    radius_km: float = Query(5.0, ge=0.1, le=50.0),
    limit: int = Query(50, ge=1, le=200),
    db: Session = Depends(get_db_session),
):
    return HazardService.get_nearby_hazards(db=db, lat=lat, lon=lon, radius_km=radius_km, limit=limit)

@router.post("/sync", response_model=HazardSyncBatchResponse, summary="Batch Offline Hazard Sync")
async def sync_batch_hazards(
    payload: HazardSyncBatchRequest,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    return OfflineSyncService.sync_batch(db=db, session=session, payload=payload)

@router.get("/{report_id}", response_model=HazardStatusDetailResponse, summary="Get Hazard Report Status")
async def get_hazard_status(
    report_id: str,
    db: Session = Depends(get_db_session),
):
    return HazardService.get_hazard_status(db=db, report_id=report_id)

@router.patch("/{report_id}/status", response_model=HazardStatusUpdateResponse, summary="Update Hazard Status")
async def update_hazard_status(
    report_id: str,
    payload: HazardStatusUpdateRequest,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    return HazardService.update_hazard_status(db=db, session=session, report_id=report_id, payload=payload)
