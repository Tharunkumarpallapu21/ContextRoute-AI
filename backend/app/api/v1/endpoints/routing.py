import logging
from fastapi import APIRouter, Depends
from sqlalchemy.orm import Session

from app.api.dependencies import get_db_session
from app.schemas.routing import RouteCalculateRequest, RouteCalculateResponse
from app.services.routing_service import RoutingService

router = APIRouter()
logger = logging.getLogger(__name__)

@router.post("/calculate", response_model=RouteCalculateResponse, summary="Calculate Route & Alternatives")
async def calculate_route(
    payload: RouteCalculateRequest,
    db: Session = Depends(get_db_session),
):
    """Calculates up to 3 route alternatives between coordinates and overlays community hazards."""
    return await RoutingService.calculate_route(db=db, payload=payload)
