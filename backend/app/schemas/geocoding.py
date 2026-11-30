from typing import List, Optional
from pydantic import BaseModel, Field
from app.schemas.geo import Coordinates

class GeocodedPlaceSchema(BaseModel):
    id: str
    title: str
    subtitle: str
    coordinates: Coordinates
    provenance: str = "ACTUAL_PROVIDER"
    linked_destination_id: Optional[str] = None


class GeocodingSearchResponse(BaseModel):
    status: str = "SUCCESS"
    note: Optional[str] = None
    places: List[GeocodedPlaceSchema]


class GeocodingSuggestionsResponse(BaseModel):
    suggestions: List[GeocodedPlaceSchema]


class ReverseGeocodeResponse(BaseModel):
    status: str = "SUCCESS"
    display_name: str
    subtitle: str
