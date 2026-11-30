from datetime import datetime, timezone
import logging

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.schemas.common import ApiResponse, SourceMetadata
from app.schemas.routing import RouteRequest, RouteResponse
from app.core.config import settings
from app.services.routing_errors import RoutingNoRouteFound, RoutingProviderUnavailable
from app.services.route_evidence import route_hazard_evidence_notes
from app.services.valhalla import calculate_valhalla_routes, check_valhalla_health

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/routing", tags=["routing"])


@router.post("/routes", response_model=ApiResponse[RouteResponse], summary="Calculate routes exclusively with Valhalla")
async def create_routes(payload: RouteRequest, db: Session = Depends(get_db)) -> ApiResponse[RouteResponse]:
    try:
        preferences = payload.preferences.model_dump(exclude_none=True) if payload.preferences else {}
        route_result = await calculate_valhalla_routes(
            origin_latitude=payload.origin.latitude,
            origin_longitude=payload.origin.longitude,
            destination_latitude=payload.destination.latitude,
            destination_longitude=payload.destination.longitude,
            alternatives=payload.alternatives,
            max_alternatives=payload.max_alternatives,
            preferences=preferences,
            db=db,
            force_refresh=payload.force_refresh,
        )
        # Match unexpired community reports against provider-returned geometry.
        # Evidence is annotation-only and never becomes a safety score or closure.
        try:
            evidence_notes = route_hazard_evidence_notes(db, route_result.routes)
        except Exception:
            logger.exception("Route-wide hazard evidence lookup failed")
            evidence_notes = [
                "Route-wide community hazard evidence is unavailable; no hazard-based ranking or safety claim was applied."
            ]
        route_result = route_result.model_copy(update={
            "provider_notes": list(route_result.provider_notes) + evidence_notes,
        })
        return ApiResponse(
            data=route_result,
            meta=SourceMetadata(
                source="Valhalla",
                retrieved_at=datetime.now(timezone.utc),
                freshness="cached" if route_result.is_cached else "recently_refreshed",
                is_cached=route_result.is_cached,
                attribution="Valhalla route estimate based on the configured OpenStreetMap graph; no live traffic feed is configured.",
            ),
        )
    except RoutingNoRouteFound as err:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=str(err) or "Valhalla found no route between these locations.",
        ) from None
    except RoutingProviderUnavailable:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Valhalla is unavailable, unconfigured, or could not calculate this route. No alternative provider is used.",
        ) from None


@router.get("/provider-health", summary="Check Valhalla routing readiness")
async def routing_provider_health() -> dict:
    result = await check_valhalla_health()
    return {
        "provider": "Valhalla",
        **result,
        "graph_version": settings.valhalla_graph_version,
        "engine_version": settings.valhalla_engine_version,
    }
