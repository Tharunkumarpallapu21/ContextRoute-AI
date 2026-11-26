from datetime import datetime
from typing import Any
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field

from app.schemas.geo import Coordinates


class PlaceCategoryOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    slug: str
    name: str
    parent_id: UUID | None
    icon_key: str | None
    sort_order: int


class PlaceOut(BaseModel):
    id: UUID
    name: str
    description: str | None
    category: PlaceCategoryOut | None
    coordinates: Coordinates
    address: dict[str, Any]
    image_url: str | None
    source: str
    last_updated_at: datetime
    verification_status: str | None
    distance_meters: float | None = None


class PlacePageQuery(BaseModel):
    page: int = Field(default=1, ge=1)
    page_size: int = Field(default=20, ge=1, le=100)
