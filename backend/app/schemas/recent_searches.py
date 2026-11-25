from typing import List, Optional
from pydantic import BaseModel, Field, field_validator

class RecentSearchCreateRequest(BaseModel):
    kind: str = Field(..., description="START_LOCATION, DESTINATION, or ROUTE_PAIR")
    primary_label: str = Field(..., min_length=1, max_length=255)
    secondary_label: str = Field(..., min_length=1, max_length=255)
    latitude: Optional[float] = Field(None, ge=-90.0, le=90.0)
    longitude: Optional[float] = Field(None, ge=-180.0, le=180.0)
    start_label: Optional[str] = Field(None, max_length=255)
    start_lat: Optional[float] = Field(None, ge=-90.0, le=90.0)
    start_lon: Optional[float] = Field(None, ge=-180.0, le=180.0)
    destination_id: Optional[str] = Field(None, max_length=100)

    @field_validator("kind")
    @classmethod
    def validate_kind(cls, v: str) -> str:
        upper = v.upper().strip()
        if upper not in ("START_LOCATION", "DESTINATION", "ROUTE_PAIR"):
            raise ValueError("kind must be one of: START_LOCATION, DESTINATION, ROUTE_PAIR")
        return upper


class RecentSearchItem(BaseModel):
    entry_id: str
    kind: str
    primary_label: str
    secondary_label: str
    latitude: Optional[float] = None
    longitude: Optional[float] = None
    start_label: Optional[str] = None
    start_lat: Optional[float] = None
    start_lon: Optional[float] = None
    destination_id: Optional[str] = None
    timestamp_millis: int


class RecentSearchListResponse(BaseModel):
    entries: List[RecentSearchItem]
    total: int
    limit: int
    offset: int


class RecentSearchCreateResponse(BaseModel):
    entry_id: str
    status: str = "recorded"


class RecentSearchClearResponse(BaseModel):
    status: str = "cleared"
