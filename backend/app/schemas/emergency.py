from datetime import datetime
from typing import Any
from uuid import UUID

from pydantic import BaseModel

from app.schemas.geo import Coordinates


class EmergencyFacilityOut(BaseModel):
    id: UUID
    name: str
    facility_type: str
    coordinates: Coordinates
    address: dict[str, Any]
    phone: str | None
    verification_status: str
    source: str
    last_updated_at: datetime
    distance_meters: float | None = None
