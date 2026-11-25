from typing import List, Optional
from pydantic import BaseModel

class ExploreCategorySchema(BaseModel):
    id: str
    title: str
    subtitle: str
    banner_description: str


class ExploreCategoriesResponse(BaseModel):
    categories: List[ExploreCategorySchema]


class DestinationSchema(BaseModel):
    destination_id: str
    destination_name: str
    category_id: str
    additional_categories: List[str] = []
    city: str
    state: str
    region: str
    short_introduction: str
    description: str
    highlights: List[str] = []
    latitude: float
    longitude: float
    nearby_attractions: List[str] = []
    travel_notes: Optional[str] = None
    is_featured: bool = False
    is_family_friendly: bool = False


class DestinationsListResponse(BaseModel):
    destinations: List[DestinationSchema]
    total: int
    limit: int
    offset: int


class NearbyPlaceSchema(BaseModel):
    place_id: str
    name: str
    category: str
    address: str
    city: str
    state: str
    latitude: float
    longitude: float
    linked_destination_id: Optional[str] = None
    facility_note: Optional[str] = None


class NearbyPlacesListResponse(BaseModel):
    places: List[NearbyPlaceSchema]
    total: int
    limit: int
    offset: int


class EmergencyFacilitySchema(BaseModel):
    facility_id: str
    name: str
    type: str
    address: str
    city: str
    state: str
    latitude: float
    longitude: float
    phone_number: Optional[str] = None
    operating_hours_note: Optional[str] = None


class EmergencyFacilitiesListResponse(BaseModel):
    facilities: List[EmergencyFacilitySchema]
    total: int
    limit: int
    offset: int
