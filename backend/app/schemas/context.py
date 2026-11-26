from datetime import datetime
from typing import Any, Literal
from uuid import UUID

from pydantic import BaseModel

from app.schemas.common import Freshness
from app.schemas.geo import Coordinates


class TrafficObservationOut(BaseModel):
    id: UUID
    provider: str
    coordinates: Coordinates
    road_reference: str | None
    congestion_level: str | None
    speed_kph: float | None
    distance_meters: float
    observed_at: datetime
    retrieved_at: datetime
    freshness: Freshness
    data_kind: Literal["live_provider_data", "provider_observation"]


class RoadConditionOut(BaseModel):
    id: UUID
    source: str
    condition_type: str
    description: str | None
    status: str
    coordinates: Coordinates
    distance_meters: float
    observed_at: datetime | None
    retrieved_at: datetime
    expires_at: datetime | None
    properties: dict[str, Any]
    freshness: Freshness
    data_kind: Literal[
        "community_report",
        "live_provider_data",
        "provider_observation",
        "static_reference_data",
    ]


class ProviderMetadataOut(BaseModel):
    provider_key: str
    provider_type: str
    enabled: bool
    last_success_at: datetime | None
    last_error_at: datetime | None
    last_error_code: str | None
    updated_at: datetime
