import logging
from fastapi import APIRouter, Depends, Query, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_current_guest_session, get_db_session
from app.models.guest_session import GuestDeviceSession
from app.repositories.recent_searches_repository import RecentSearchesRepository
from app.schemas.recent_searches import (
    RecentSearchClearResponse,
    RecentSearchCreateRequest,
    RecentSearchCreateResponse,
    RecentSearchItem,
    RecentSearchListResponse,
)

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("", response_model=RecentSearchListResponse, summary="Get Recent Searches")
async def get_recent_searches(
    limit: int = Query(20, ge=1, le=50),
    offset: int = Query(0, ge=0),
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    items, total = RecentSearchesRepository.get_paginated(db, session.id, limit=limit, offset=offset)
    search_items = [
        RecentSearchItem(
            entry_id=item.entry_id,
            kind=item.kind,
            primary_label=item.primary_label,
            secondary_label=item.secondary_label,
            latitude=item.latitude,
            longitude=item.longitude,
            start_label=item.start_label,
            start_lat=item.start_lat,
            start_lon=item.start_lon,
            destination_id=item.destination_id,
            timestamp_millis=item.timestamp_millis,
        )
        for item in items
    ]
    return RecentSearchListResponse(entries=search_items, total=total, limit=limit, offset=offset)

@router.post("", response_model=RecentSearchCreateResponse, status_code=status.HTTP_201_CREATED, summary="Record Recent Search")
async def record_recent_search(
    payload: RecentSearchCreateRequest,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    entry = RecentSearchesRepository.create_entry(db, session.id, payload)
    return RecentSearchCreateResponse(entry_id=entry.entry_id, status="recorded")

@router.delete("", response_model=RecentSearchClearResponse, summary="Clear Recent Searches")
async def clear_recent_searches(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    RecentSearchesRepository.clear_all(db, session.id)
    return RecentSearchClearResponse(status="cleared")
