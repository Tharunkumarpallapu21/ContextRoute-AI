import logging
from typing import Optional
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.api.dependencies import get_db_session
from app.schemas.catalog import NearbyPlacesListResponse
from app.services.catalog_service import CatalogService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("/places", response_model=NearbyPlacesListResponse, summary="Get Nearby Facilities & Places")
async def get_nearby_places(
    lat: float = Query(..., ge=-90.0, le=90.0),
    lon: float = Query(..., ge=-180.0, le=180.0),
    category: Optional[str] = Query(None, description="ALL, TOURIST_ATTRACTIONS, RESTAURANTS_FOOD, HOSPITALS, FUEL_STATIONS, PARKING, OTHER_FACILITIES"),
    radius_km: float = Query(25.0, ge=0.1, le=50.0),
    limit: int = Query(20, ge=1, le=100),
    offset: int = Query(0, ge=0),
    db: Session = Depends(get_db_session),
):
    return CatalogService.get_nearby_places(
        db=db, lat=lat, lon=lon, category=category, radius_km=radius_km, limit=limit, offset=offset
    )
