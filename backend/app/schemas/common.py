from datetime import datetime
from typing import Generic, Literal, TypeVar
from pydantic import BaseModel, ConfigDict

Freshness = Literal["live", "recently_refreshed", "cached", "stale", "unavailable"]
T = TypeVar("T")

class SourceMetadata(BaseModel):
    source: str
    retrieved_at: datetime
    observed_at: datetime | None = None
    freshness: Freshness
    is_cached: bool = False
    attribution: str | None = None

class ApiResponse(BaseModel, Generic[T]):
    model_config = ConfigDict(from_attributes=True)
    data: T
    meta: SourceMetadata | None = None
