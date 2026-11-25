import logging
from fastapi import APIRouter, Depends, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_current_guest_session, get_db_session, get_required_guest_token
from app.models.guest_session import GuestDeviceSession
from app.schemas.auth import (
    GuestSessionCreateRequest,
    GuestSessionCreateResponse,
    GuestSessionRecoverRequest,
    GuestSessionRecoverResponse,
    GuestSessionRevokeResponse,
    GuestSessionRotateResponse,
    GuestSessionValidateResponse,
)
from app.services.guest_auth_service import GuestAuthService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.post("/guest-session", response_model=GuestSessionCreateResponse, status_code=status.HTTP_201_CREATED, summary="Create Guest Session")
async def create_guest_session(
    payload: GuestSessionCreateRequest,
    db: Session = Depends(get_db_session)
):
    """Generates a new guest session and returns an active token and recovery secret."""
    return GuestAuthService.create_guest_session(db=db, payload=payload)


@router.post("/guest-session/validate", response_model=GuestSessionValidateResponse, status_code=status.HTTP_200_OK, summary="Validate Guest Session")
async def validate_guest_session(
    raw_token: str = Depends(get_required_guest_token),
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session)
):
    """Validates an active guest session token."""
    return GuestAuthService.validate_guest_session(db=db, raw_token=raw_token, session=session)


@router.post("/guest-session/recover", response_model=GuestSessionRecoverResponse, status_code=status.HTTP_200_OK, summary="Recover Guest Session")
async def recover_guest_session(
    payload: GuestSessionRecoverRequest,
    db: Session = Depends(get_db_session)
):
    """Recovers a session on reinstall or device change using installation ID and recovery secret."""
    return GuestAuthService.recover_guest_session(db=db, payload=payload)


@router.post("/guest-session/rotate", response_model=GuestSessionRotateResponse, status_code=status.HTTP_200_OK, summary="Rotate Guest Session Token")
async def rotate_guest_session(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session)
):
    """Rotates active session token and revokes previous token hash."""
    return GuestAuthService.rotate_guest_token(db=db, session=session)


@router.delete("/guest-session", response_model=GuestSessionRevokeResponse, status_code=status.HTTP_200_OK, summary="Revoke Guest Session")
async def revoke_guest_session(
    session: GuestDeviceSession = Depends(get_current_guest_session),
    db: Session = Depends(get_db_session)
):
    """Explicitly revokes a guest session and all active tokens."""
    return GuestAuthService.revoke_guest_session(db=db, session=session)
