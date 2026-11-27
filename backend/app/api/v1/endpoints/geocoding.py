import logging
from typing import Optional
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.schemas.geocoding import (
    GeocodingSearchResponse,
    GeocodingSuggestionsResponse,
    ReverseGeocodeResponse,
)
from app.services.geocoding_service import GeocodingService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("/search", response_model=GeocodingSearchResponse, summary="Search Places in India")
async def search_places(
    query: str = Query(..., min_length=2, description="Location search query string"),
    db: Session = Depends(get_db),
):
    return await GeocodingService.search_places(db=db, query=query)

@router.get("/suggestions", response_model=GeocodingSuggestionsResponse, summary="Cached Search Suggestions (no outbound autocomplete)")
async def get_suggestions(
    query: str = Query(..., min_length=2),
    limit: int = Query(5, ge=1, le=10),
    lat: Optional[float] = Query(None, ge=-90.0, le=90.0),
    lon: Optional[float] = Query(None, ge=-180.0, le=180.0),
    db: Session = Depends(get_db_session),
):
    return await GeocodingService.get_suggestions(db=db, query=query, limit=limit, lat=lat, lon=lon)

@router.get("/reverse", response_model=ReverseGeocodeResponse, summary="Reverse Geocode Coordinates")
async def reverse_geocode(
    lat: float = Query(..., ge=-90.0, le=90.0),
    lon: float = Query(..., ge=-180.0, le=180.0),
    db: Session = Depends(get_db_session),
):
    return await GeocodingService.reverse_geocode(db=db, lat=lat, lon=lon)
