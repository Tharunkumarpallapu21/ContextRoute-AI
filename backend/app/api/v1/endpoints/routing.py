from datetime import datetime, timezone

from fastapi import APIRouter, HTTPException, status

from app.schemas.common import ApiResponse, SourceMetadata
from app.schemas.routing import RouteRequest, RouteResponse
from app.services.osrm import RoutingNoRouteFound, RoutingProviderUnavailable, calculate_routes

router = APIRouter(prefix="/routing", tags=["routing"])


@router.post("/routes", response_model=ApiResponse[RouteResponse], summary="Calculate a route with OSRM")
async def create_routes(payload: RouteRequest) -> ApiResponse[RouteResponse]:
    try:
        route_result = await calculate_routes(
            origin_latitude=payload.origin.latitude,
            origin_longitude=payload.origin.longitude,
            destination_latitude=payload.destination.latitude,
            destination_longitude=payload.destination.longitude,
            alternatives=payload.alternatives,
            max_alternatives=payload.max_alternatives,
        )
        return ApiResponse(
            data=route_result,
            meta=SourceMetadata(
                source=route_result.provider,
                retrieved_at=datetime.now(timezone.utc),
                freshness="recently_refreshed",
                is_cached=False,
                attribution="Route estimates are not traffic-aware.",
            ),
        )
    except RoutingNoRouteFound as err:
        raise HTTPException(
            status_code=status.HTTP_400_BAD_REQUEST,
            detail=str(err) or "No drivable route found between these locations.",
        ) from None
    except RoutingProviderUnavailable:
        raise HTTPException(
            status_code=status.HTTP_503_SERVICE_UNAVAILABLE,
            detail="Routing provider is unavailable or could not calculate this route.",
        ) from None
