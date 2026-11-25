import logging
from typing import Optional
from fastapi import APIRouter, Depends, Query
from sqlalchemy.orm import Session

from app.api.dependencies import get_db_session
from app.schemas.catalog import (
    DestinationSchema,
    DestinationsListResponse,
    ExploreCategoriesResponse,
)
from app.services.catalog_service import CatalogService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("/categories", response_model=ExploreCategoriesResponse, summary="Get Explore Categories")
async def get_explore_categories():
    return CatalogService.get_categories()

@router.get("/destinations", response_model=DestinationsListResponse, summary="Get Destinations")
async def get_destinations(
    category_id: Optional[str] = Query(None),
    featured: Optional[bool] = Query(None),
    query: Optional[str] = Query(None),
    limit: int = Query(20, ge=1, le=100),
    offset: int = Query(0, ge=0),
    db: Session = Depends(get_db_session),
):
    return CatalogService.get_destinations(
        db=db, category_id=category_id, featured=featured, query=query, limit=limit, offset=offset
    )

@router.get("/destinations/{destination_id}", response_model=DestinationSchema, summary="Get Destination Details")
async def get_destination_details(
    destination_id: str,
    db: Session = Depends(get_db_session),
):
    return CatalogService.get_destination_by_id(db=db, destination_id=destination_id)
