import logging
from typing import Any, Dict, List
from sqlalchemy.orm import Session

from app.core.config import settings
from app.repositories.hazard_repository import HazardRepository
from app.repositories.provider_cache_repository import ProviderCacheRepository
from app.schemas.hazards import HazardReportItem
from app.schemas.routing import (
    GeoPointSchema,
    RouteAlternativeSchema,
    RouteCalculateRequest,
    RouteCalculateResponse,
    RouteStepSchema,
)
from app.services.osrm_client import osrm_client

logger = logging.getLogger(__name__)

class RoutingService:
    @staticmethod
    async def calculate_route(db: Session, payload: RouteCalculateRequest) -> RouteCalculateResponse:
        start, dest = payload.start, payload.destination
        prefs = payload.preferences or {}
        vehicle = str(prefs.get("selected_vehicle", "car")).lower()
        profile = "foot" if vehicle == "walking" else "driving"

        cache_key = f"osrm_{profile}_{start.latitude:.4f}_{start.longitude:.4f}_{dest.latitude:.4f}_{dest.longitude:.4f}"
        cached = ProviderCacheRepository.get_cached_payload(db, cache_key)

        if cached:
            osrm_data = cached
        else:
            osrm_data = await osrm_client.get_route(
                start_lat=start.latitude,
                start_lon=start.longitude,
                dest_lat=dest.latitude,
                dest_lon=dest.longitude,
                profile=profile,
            )
            if osrm_data and osrm_data.get("code") == "Ok":
                ProviderCacheRepository.set_cached_payload(
                    db=db,
                    cache_key=cache_key,
                    provider_name="OSRM",
                    endpoint_type="route",
                    payload=osrm_data,
                    ttl_seconds=settings.PROVIDER_CACHE_TTL_SECONDS,
                )

        if not osrm_data or osrm_data.get("code") != "Ok":
            return RouteCalculateResponse(
                status="UNAVAILABLE",
                provider_name="OpenStreetMap / OSRM via ContextRoute API",
                profile_used=profile,
                routes=[],
            )

        osrm_routes = osrm_data.get("routes", [])
        parsed_routes: List[RouteAlternativeSchema] = []
        max_alternatives = min(len(osrm_routes), 3)

        for i in range(max_alternatives):
            route_obj = osrm_routes[i]
            dist_km = (route_obj.get("distance", 0.0) or 0.0) / 1000.0
            dur_mins = max(1, round((route_obj.get("duration", 0.0) or 0.0) / 60.0))

            raw_coords = route_obj.get("geometry", {}).get("coordinates", [])
            geom_points = [
                GeoPointSchema(latitude=pt[1], longitude=pt[0])
                for pt in raw_coords
                if len(pt) >= 2
            ]

            steps: List[RouteStepSchema] = []
            highway_refs = []
            road_names = []

            for leg in route_obj.get("legs", []):
                for step_obj in leg.get("steps", []):
                    name = (step_obj.get("name") or "").strip()
                    ref = (step_obj.get("ref") or "").strip()
                    if name:
                        road_names.append(name)
                    if ref and ("NH" in ref.upper() or "SH" in ref.upper() or "NE" in ref.upper()):
                        highway_refs.append(ref)

                    maneuver = step_obj.get("maneuver", {})
                    maneuver_loc = None
                    if maneuver.get("location") and len(maneuver["location"]) >= 2:
                        maneuver_loc = GeoPointSchema(
                            latitude=maneuver["location"][1],
                            longitude=maneuver["location"][0],
                        )

                    display_road = f"{name} ({ref})" if ref and name else (name or ref or "Unnamed stretch")
                    steps.append(
                        RouteStepSchema(
                            instruction=f"Proceed along {display_road}",
                            road_name=display_road,
                            distance_meters=step_obj.get("distance", 0.0) or 0.0,
                            duration_seconds=step_obj.get("duration", 0.0) or 0.0,
                            maneuver_location=maneuver_loc,
                        )
                    )

            # Query nearby active community hazards along polyline
            polyline_tuples = [(p.latitude, p.longitude) for p in geom_points]
            nearby_db_hazards = HazardRepository.get_hazards_near_polyline(db, polyline_tuples, threshold_km=2.0)

            hazard_items = [
                HazardReportItem(
                    report_id=h.report_id,
                    hazard_type=h.hazard_type,
                    description=h.description,
                    latitude=h.latitude,
                    longitude=h.longitude,
                    location_name=h.location_name,
                    photo_path=h.photo_path,
                    created_at_millis=h.created_at_millis,
                    local_status="SAVED_LOCALLY",
                    sync_status_label="Community-reported",
                )
                for h in nearby_db_hazards
            ]

            characteristics = [
                "Primary provider route" if i == 0 else f"Alternative {i + 1}",
            ]
            if highway_refs:
                characteristics.append(f"Uses {', '.join(list(set(highway_refs))[:2])}")
            if hazard_items:
                characteristics.append(f"{len(hazard_items)} community hazard(s) nearby")

            suitability_reasons = [
                f"Estimated travel time: {dur_mins} mins over {dist_km:.1f} km",
                f"{len(hazard_items)} community-reported hazard(s) detected along corridor",
            ]

            preference_caveats = [
                "Public OSRM routing does not guarantee toll-free or highway exclusion."
            ]

            toll_note = "Includes national highway/expressway segments" if highway_refs else "Toll data unavailable from OSRM public server"
            cond_note = f"{len(hazard_items)} community-reported hazard(s) within 2 km"

            parsed_routes.append(
                RouteAlternativeSchema(
                    route_id=f"osrm_route_{i + 1}",
                    route_label=f"Route {i + 1}",
                    distance_km=dist_km,
                    duration_minutes=dur_mins,
                    characteristics=characteristics,
                    highway_names=list(set(highway_refs)),
                    toll_note=toll_note,
                    road_condition_note=cond_note,
                    suitability_reasons=suitability_reasons,
                    preference_caveats=preference_caveats,
                    nearby_hazards=hazard_items,
                    geometry=geom_points,
                    steps=steps,
                    provenance="ACTUAL_PROVIDER",
                )
            )

        return RouteCalculateResponse(
            status="SUCCESS",
            provider_name="OpenStreetMap / OSRM via ContextRoute API",
            profile_used=profile,
            routes=parsed_routes,
        )
