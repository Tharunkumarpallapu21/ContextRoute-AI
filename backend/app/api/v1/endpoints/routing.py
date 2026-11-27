from datetime import datetime, timezone

from fastapi import APIRouter, HTTPException, status

from app.schemas.common import ApiResponse, SourceMetadata
from app.core.config import settings
from app.schemas.routing import RouteRequest, RouteResponse
from app.services.osrm import RoutingNoRouteFound, RoutingProviderUnavailable, calculate_routes
from app.services.valhalla import calculate_valhalla_routes

router = APIRouter(prefix="/routing", tags=["routing"])


@router.post("/routes", response_model=ApiResponse[RouteResponse], summary="Calculate a route with the configured routing provider")
async def create_routes(payload: RouteRequest) -> ApiResponse[RouteResponse]:
    try:
        route_args = dict(
            origin_latitude=payload.origin.latitude,
            origin_longitude=payload.origin.longitude,
            destination_latitude=payload.destination.latitude,
            destination_longitude=payload.destination.longitude,
            alternatives=payload.alternatives,
            max_alternatives=payload.max_alternatives,
        )
        if settings.routing_provider == "valhalla":
            route_result = await calculate_valhalla_routes(
                **route_args,
                preferences=payload.preferences.model_dump(exclude_none=True) if payload.preferences else {},
            )
        else:
            if payload.preferences and payload.preferences.selected_vehicle == "walking":
                raise RoutingProviderUnavailable(
                    "The configured OSRM endpoint is driving-only. Select a driving vehicle or configure a Valhalla endpoint for pedestrian routing."
                )
            route_result = await calculate_routes(**route_args)
        return ApiResponse(
            data=route_result,
            meta=SourceMetadata(
                source=route_result.provider,
                retrieved_at=datetime.now(timezone.utc),
                freshness="cached" if route_result.is_cached else "recently_refreshed",
                is_cached=route_result.is_cached,
                attribution=("Valhalla OSM-based costing; no live traffic feed is configured." if route_result.provider == "Valhalla" else "OSRM route estimates are not traffic-aware."),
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
