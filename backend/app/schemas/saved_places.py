from datetime import datetime
from typing import List, Optional
from pydantic import BaseModel, Field

class SavedPlaceItem(BaseModel):
    destination_id: str
    user_note: Optional[str] = None
    saved_at: datetime


class SavedPlacesListResponse(BaseModel):
    saved_destination_ids: List[str]
    places: List[SavedPlaceItem]
    total: int


class SavedPlaceToggleRequest(BaseModel):
    destination_id: str = Field(..., min_length=1, max_length=100)
    user_note: Optional[str] = Field(None, max_length=1000)


class SavedPlaceToggleResponse(BaseModel):
    destination_id: str
    is_saved: bool


class SavedPlaceUpdateRequest(BaseModel):
    user_note: Optional[str] = Field(None, max_length=1000)


class SavedPlaceUpdateResponse(BaseModel):
    destination_id: str
    user_note: Optional[str] = None
    updated_at: datetime


class SavedPlaceDeleteResponse(BaseModel):
    destination_id: str
    removed: bool


class SavedPlacesClearResponse(BaseModel):
    status: str = "cleared"
    count_removed: int
