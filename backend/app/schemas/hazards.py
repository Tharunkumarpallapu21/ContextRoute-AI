from datetime import datetime
from enum import StrEnum
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field

from app.schemas.geo import Coordinates


class HazardType(StrEnum):
    POTHOLE = "pothole"
    ROADBLOCK = "roadblock"
    ROAD_BLOCKAGE = "road_blockage"
    CONSTRUCTION = "construction"
    ROAD_CONSTRUCTION = "road_construction"
    ACCIDENT = "accident"
    ACCIDENT_OBSTRUCTION = "accident_obstruction"
    OBJECT_ON_ROAD = "object_on_road"
    FLOODED_ROAD = "flooded_road"
    WATERLOGGING = "waterlogging"
    CONGESTION = "congestion"
    LOW_VISIBILITY = "low_visibility"
    ROAD_DAMAGE = "road_damage"
    DAMAGED_ROAD = "damaged_road"
    FALLEN_TREE = "fallen_tree"
    LANE_CLOSURE = "lane_closure"
    UNSAFE_UNLIT_STRETCH = "unsafe_unlit_stretch"
    OTHER = "other"
    OTHER_HAZARD = "other_hazard"


class HazardSeverity(StrEnum):
    LOW = "low"
    MODERATE = "moderate"
    HIGH = "high"


class HazardCreate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    hazard_type: HazardType
    coordinates: Coordinates
    description: str | None = Field(default=None, max_length=1000)
    direction_of_travel: str | None = Field(default=None, max_length=40)
    severity: HazardSeverity | None = None


class HazardOut(BaseModel):
    id: UUID
    hazard_type: str
    description: str | None
    coordinates: Coordinates
    direction_of_travel: str | None
    severity: str | None
    status: str
    source: str
    submitted_at: datetime
    expires_at: datetime | None
    updated_at: datetime
    distance_meters: float | None = None


class HazardStatusUpdate(BaseModel):
    model_config = ConfigDict(extra="forbid")

    status: str = Field(pattern="^(pending_review|verified|rejected|resolved|expired)$")
    reason: str | None = Field(default=None, max_length=1000)
