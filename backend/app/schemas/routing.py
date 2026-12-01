import math
from typing import Any, Literal

from pydantic import BaseModel, ConfigDict, Field, field_validator

from app.schemas.geo import Coordinates

GeoPointSchema = Coordinates


class RouteRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    origin: Coordinates
    destination: Coordinates
    alternatives: bool = True
    max_alternatives: int = Field(default=2, ge=0, le=2)


class RouteStepOut(BaseModel):
    instruction: str
    name: str
    distance_meters: float
    duration_seconds: float
    maneuver: dict[str, Any]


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
    estimate_type: str = "static_route_estimate"
    traffic_aware: bool = False
