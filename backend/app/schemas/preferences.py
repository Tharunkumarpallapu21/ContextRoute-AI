from datetime import datetime
from typing import List, Optional
from pydantic import BaseModel, Field

class TravelPreferencesPayload(BaseModel):
    selected_purpose: Optional[str] = Field(None, description="e.g. daily_commute, family_trip, tourism, pilgrimage, work, urgent_travel")
    travelling_with: List[str] = Field(default_factory=list, description="e.g. solo, family, friends, seniors, children, group")
    assistance_requirements: List[str] = Field(default_factory=list, description="e.g. accessibility, mobility_support, senior_support, child_assistance")
    selected_vehicle: Optional[str] = Field(None, description="e.g. two_wheeler, car, auto, taxi, bus, walking")
    route_preferences: List[str] = Field(default_factory=list, description="e.g. avoid_tolls, avoid_highways, better_road_quality, accessibility_support")


class TravelPreferencesResponse(TravelPreferencesPayload):
    updated_at: datetime


class TravelPreferencesUpdateResponse(BaseModel):
    status: str = "success"
    updated_at: datetime
