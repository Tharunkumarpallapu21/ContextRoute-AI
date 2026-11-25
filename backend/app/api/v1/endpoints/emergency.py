import logging
from typing import Optional
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.api.dependencies import get_db_session
from app.schemas.catalog import EmergencyFacilitiesListResponse
from app.services.catalog_service import CatalogService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("/facilities", response_model=EmergencyFacilitiesListResponse, summary="Get Emergency Facilities")
async def get_emergency_facilities(
    city: Optional[str] = Query(None),
    type: Optional[str] = Query(None, description="HOSPITALS, EMERGENCY_MEDICAL, POLICE_STATIONS, OTHER"),
    limit: int = Query(20, ge=1, le=100),
    offset: int = Query(0, ge=0),
    db: Session = Depends(get_db_session),
):
    return CatalogService.get_emergency_facilities(
        db=db, city=city, facility_type=type, limit=limit, offset=offset
    )
