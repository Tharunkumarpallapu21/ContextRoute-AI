import logging
from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_current_guest_session, get_db_session
from app.models.guest_session import GuestDeviceSession
from app.repositories.preferences_repository import PreferencesRepository
from app.schemas.preferences import TravelPreferencesPayload, TravelPreferencesResponse, TravelPreferencesUpdateResponse

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("", response_model=TravelPreferencesResponse, summary="Get Travel Preferences")
async def get_travel_preferences(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    prefs = PreferencesRepository.get_by_session_id(db, session.id)
    if not prefs:
        return TravelPreferencesResponse(
            selected_purpose=None,
            travelling_with=[],
            assistance_requirements=[],
            selected_vehicle=None,
            route_preferences=[],
            updated_at=session.updated_at,
        )
    return TravelPreferencesResponse(
        selected_purpose=prefs.selected_purpose,
        travelling_with=prefs.travelling_with or [],
        assistance_requirements=prefs.assistance_requirements or [],
        selected_vehicle=prefs.selected_vehicle,
        route_preferences=prefs.route_preferences or [],
        updated_at=prefs.updated_at,
    )

@router.put("", response_model=TravelPreferencesUpdateResponse, summary="Update Travel Preferences")
async def update_travel_preferences(
    payload: TravelPreferencesPayload,
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session),
):
    prefs = PreferencesRepository.upsert(db, session.id, payload)
    return TravelPreferencesUpdateResponse(status="success", updated_at=prefs.updated_at)
