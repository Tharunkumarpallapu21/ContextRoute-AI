import math
from typing import Any, Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.schemas.geo import Coordinates


class RoutePreferences(BaseModel):
    model_config = ConfigDict(extra="forbid")
    selected_vehicle: Literal["two_wheeler", "car", "auto", "taxi", "bus", "suv", "heavy_vehicle", "walking"] | None = None
    selected_purpose: Literal["daily_commute", "tourism", "pilgrimage", "family_trip", "work", "urgent_travel", "night_travel"] | None = None
    route_preferences: list[Literal["avoid_tolls", "avoid_highways", "avoid_traffic", "avoid_low_clearance_roads", "consider_community_reports", "better_road_quality", "accessibility_support"]] = Field(default_factory=list, max_length=7)
    travelling_with: list[Literal["solo", "family", "friends", "seniors", "children", "group"]] = Field(default_factory=list, max_length=6)
    assistance_requirements: list[Literal["accessibility", "mobility_support", "senior_support", "child_assistance", "pregnancy_support", "other_support"]] = Field(default_factory=list, max_length=6)


class RouteRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")
    origin: Coordinates
    destination: Coordinates
    alternatives: bool = True
    max_alternatives: int = Field(default=2, ge=0, le=2)
    preferences: RoutePreferences | None = None
    force_refresh: bool = False


class RouteStepOut(BaseModel):
    instruction: str
    name: str
    distance_meters: float
    duration_seconds: float
    maneuver: dict[str, Any]
    ref: str | None = None


class RouteGeometryOut(BaseModel):
    type: Literal["LineString"]
    coordinates: list[tuple[float, float]] = Field(min_length=2, max_length=100_000)

    @field_validator("coordinates")
    @classmethod
    def validate_coordinates(cls, value: list[tuple[float, float]]) -> list[tuple[float, float]]:
        for longitude, latitude in value:
            if (
                not math.isfinite(longitude)
                or not math.isfinite(latitude)
                or not -180 <= longitude <= 180
                or not -90 <= latitude <= 90
            ):
                raise ValueError("route geometry contains invalid coordinates")
        return value


class RouteOut(BaseModel):
    distance_meters: float = Field(ge=0, le=50_000_000)
    duration_seconds: float = Field(ge=0, le=10_000_000)
    geometry: RouteGeometryOut
    steps: list[RouteStepOut]


class RouteResponse(BaseModel):
    routes: list[RouteOut]
    provider: str
    graph_version: str | None = None
    profile_used: str | None = None
    provider_applied_preferences: list[str] = Field(default_factory=list)
    provider_notes: list[str] = Field(default_factory=list)
    is_cached: bool = False
    estimate_type: str = "static_route_estimate"
    traffic_aware: bool = False
