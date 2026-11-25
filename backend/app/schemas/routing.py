from typing import Any, Dict, List, Optional
from pydantic import BaseModel, Field
from app.schemas.hazards import HazardReportItem

class GeoPointSchema(BaseModel):
    latitude: float = Field(..., ge=-90.0, le=90.0)
    longitude: float = Field(..., ge=-180.0, le=180.0)


class RouteStepSchema(BaseModel):
    instruction: str
    road_name: str
    distance_meters: float
    duration_seconds: float
    maneuver_location: Optional[GeoPointSchema] = None


class RouteAlternativeSchema(BaseModel):
    route_id: str
    route_label: str
    distance_km: float
    duration_minutes: int
    characteristics: List[str]
    highway_names: List[str]
    toll_note: Optional[str] = None
    road_condition_note: Optional[str] = None
    suitability_reasons: List[str]
    preference_caveats: List[str]
    nearby_hazards: List[HazardReportItem]
    geometry: List[GeoPointSchema]
    steps: List[RouteStepSchema]
    provenance: str = "ACTUAL_PROVIDER"


class RouteCalculateRequest(BaseModel):
    start: GeoPointSchema
    destination: GeoPointSchema
    preferences: Optional[Dict[str, Any]] = None


class RouteCalculateResponse(BaseModel):
    status: str = "SUCCESS"
    provider_name: str
    profile_used: str
    routes: List[RouteAlternativeSchema]
