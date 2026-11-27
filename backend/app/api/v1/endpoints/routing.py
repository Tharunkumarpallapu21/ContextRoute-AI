from datetime import datetime, timezone

import logging

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.schemas.common import ApiResponse, SourceMetadata
from app.core.config import settings
from app.schemas.routing import RouteRequest, RouteResponse
from app.services.osrm import RoutingNoRouteFound, RoutingProviderUnavailable, calculate_routes
from app.services.route_evidence import route_hazard_evidence_notes
from app.services.valhalla import calculate_valhalla_routes, check_valhalla_health

logger = logging.getLogger(__name__)
router = APIRouter(prefix="/routing", tags=["routing"])


@router.post("/routes", response_model=ApiResponse[RouteResponse], summary="Calculate a route with the configured routing provider")
async def create_routes(payload: RouteRequest, db: Session = Depends(get_db)) -> ApiResponse[RouteResponse]:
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
            requested_preferences = payload.preferences.model_dump(exclude_none=True) if payload.preferences else {}
            try:
                route_result = await calculate_valhalla_routes(
                    **route_args,
                    preferences=requested_preferences,
                )
            except RoutingNoRouteFound:
                # A genuine no-route result is not a provider outage.
                raise
            except RoutingProviderUnavailable:
                # OSRM is a driving-only fallback. Never silently apply Valhalla
                # preferences to OSRM or use it for pedestrian/non-car profiles.
                vehicle = requested_preferences.get("selected_vehicle") or "car"
                if not settings.routing_fallback_to_osrm or vehicle != "car":
                    raise
                route_result = await calculate_routes(**route_args)
                route_result = route_result.model_copy(update={
                    "provider_notes": list(route_result.provider_notes) + [
                        "Valhalla was unavailable; this route is an OSRM driving fallback. Valhalla contextual costing was not applied."
                    ] + [
                        f"Preference '{preference}' was not applied by the OSRM fallback."
                        for preference in requested_preferences.get("route_preferences", [])
                    ] + [
                        "Journey purpose, traveler composition and assistance requirements were not applied by the OSRM fallback."
                    ],
                })
        else:
            requested_preferences = payload.preferences.model_dump(exclude_none=True) if payload.preferences else {}
            vehicle = requested_preferences.get("selected_vehicle") or "car"
            if vehicle != "car":
                raise RoutingProviderUnavailable(
                    "The configured OSRM endpoint supports only the generic car driving profile. Configure a reachable Valhalla endpoint for this vehicle or pedestrian profile."
                )
            route_result = await calculate_routes(**route_args)
            unsupported_notes = [
                f"Preference '{preference}' was not applied by the active OSRM provider."
                for preference in requested_preferences.get("route_preferences", [])
            ]
            if requested_preferences.get("selected_purpose"):
                unsupported_notes.append("Journey purpose was recorded but did not affect OSRM route selection.")
            if requested_preferences.get("travelling_with"):
                unsupported_notes.append("Traveler composition was recorded but did not affect OSRM route selection.")
            if requested_preferences.get("assistance_requirements"):
                unsupported_notes.append("Assistance requirements were recorded but did not affect OSRM route selection.")
            if unsupported_notes:
                route_result = route_result.model_copy(update={
                    "provider_applied_preferences": [],
                    "provider_notes": list(route_result.provider_notes) + unsupported_notes,
                })
        # Match unexpired community reports against every actual provider route
        # geometry. Evidence is display-only: it never becomes a road closure,
        # safety score, or ranking penalty.
        try:
            evidence_notes = route_hazard_evidence_notes(db, route_result.routes)
        except Exception:
            logger.exception("Route-wide hazard evidence lookup failed")
            evidence_notes = [
                "Route-wide community hazard evidence is unavailable for this request; no hazard-based ranking or safety claim was applied."
            ]
        route_result = route_result.model_copy(update={
            "provider_notes": list(route_result.provider_notes) + evidence_notes,
        })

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


@router.get("/provider-health", summary="Check the configured routing provider readiness")
async def routing_provider_health() -> dict:
    if settings.routing_provider == "valhalla":
        result = await check_valhalla_health()
        return {
            "provider": "Valhalla",
            **result,
            "fallback_enabled": settings.routing_fallback_to_osrm,
            "fallback_provider": "OSRM" if settings.routing_fallback_to_osrm else None,
        }
    return {
        "provider": "OSRM",
        "configured": bool(settings.osrm_base_url),
        "healthy": None,
        "reason": "OSRM endpoint configuration is present; this endpoint does not perform an OSRM route probe.",
        "fallback_enabled": False,
        "fallback_provider": None,
    }
