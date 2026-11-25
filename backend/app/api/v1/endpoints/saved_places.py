import logging
from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_current_guest_session, get_db_session
from app.models.guest_session import GuestDeviceSession
from app.repositories.saved_places_repository import SavedPlacesRepository
from app.schemas.saved_places import (
    SavedPlaceDeleteResponse,
    SavedPlaceItem,
    SavedPlacesClearResponse,
    SavedPlacesListResponse,
    SavedPlaceToggleRequest,
    SavedPlaceToggleResponse,
    SavedPlaceUpdateRequest,
    SavedPlaceUpdateResponse,
)

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("", response_model=SavedPlacesListResponse, summary="Get Saved Places")
async def get_saved_places(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    places = SavedPlacesRepository.get_by_session_id(db, session.id)
    ids = [p.destination_id for p in places]
    items = [
        SavedPlaceItem(
            destination_id=p.destination_id,
            user_note=p.user_note,
            saved_at=p.created_at,
        )
        for p in places
    ]
    return SavedPlacesListResponse(
        saved_destination_ids=ids,
        places=items,
        total=len(items),
    )

@router.post("/toggle", response_model=SavedPlaceToggleResponse, summary="Toggle Saved Place")
async def toggle_saved_place(
    payload: SavedPlaceToggleRequest,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    is_saved = SavedPlacesRepository.toggle_place(
        db, session.id, payload.destination_id, payload.user_note
    )
    return SavedPlaceToggleResponse(destination_id=payload.destination_id, is_saved=is_saved)

@router.patch("/{destination_id}", response_model=SavedPlaceUpdateResponse, summary="Update Saved Place Note")
async def update_saved_place_note(
    destination_id: str,
    payload: SavedPlaceUpdateRequest,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    place = SavedPlacesRepository.update_note(db, session.id, destination_id, payload.user_note)
    return SavedPlaceUpdateResponse(
        destination_id=place.destination_id,
        user_note=place.user_note,
        updated_at=place.updated_at,
    )

@router.delete("/{destination_id}", response_model=SavedPlaceDeleteResponse, summary="Delete Single Saved Place")
async def delete_saved_place(
    destination_id: str,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    removed = SavedPlacesRepository.delete_single_place(db, session.id, destination_id)
    return SavedPlaceDeleteResponse(destination_id=destination_id, removed=removed)

@router.delete("", response_model=SavedPlacesClearResponse, summary="Clear All Saved Places")
async def clear_all_saved_places(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    count = SavedPlacesRepository.clear_all_places(db, session.id)
    return SavedPlacesClearResponse(status="cleared", count_removed=count)
