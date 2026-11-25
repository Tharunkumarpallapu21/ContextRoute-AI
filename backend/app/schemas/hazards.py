from datetime import datetime
from typing import List, Optional
from pydantic import BaseModel, Field, field_validator

MAX_PHOTO_BASE64_BYTES = 1_400_000  # ~1 MB decoded image string threshold

class HazardSubmitRequest(BaseModel):
    client_report_id: str = Field(..., min_length=3, max_length=100)
    hazard_type: str = Field(..., min_length=2, max_length=50)
    description: str = Field(..., min_length=3, max_length=2000)
    latitude: float = Field(..., ge=-90.0, le=90.0)
    longitude: float = Field(..., ge=-180.0, le=180.0)
    location_name: str = Field(..., min_length=1, max_length=255)
    photo_base64: Optional[str] = Field(None, description="Optional base64 JPEG photo string (max 1 MB)")
    created_at_millis: Optional[int] = Field(None, description="Client creation timestamp")

    @field_validator("photo_base64")
    @classmethod
    def validate_photo_size(cls, v: Optional[str]) -> Optional[str]:
        if v and len(v) > MAX_PHOTO_BASE64_BYTES:
            raise ValueError("Photo payload exceeds 1 MB limit to protect server memory.")
        return v


class HazardSubmitResponse(BaseModel):
    report_id: str
    client_report_id: str
    status: str = "SYNCED"
    sync_status_label: str = "Community-reported"
    created_at_millis: int


class HazardReportItem(BaseModel):
    report_id: str
    hazard_type: str
    description: str
    latitude: float
    longitude: float
    location_name: str
    photo_path: Optional[str] = None
    created_at_millis: int
    local_status: str = "SAVED_LOCALLY"
    sync_status_label: str = "Community-reported"


class NearbyHazardsResponse(BaseModel):
    hazards: List[HazardReportItem]


class HazardSyncItemResult(BaseModel):
    client_report_id: str
    server_report_id: str
    status: str = "SYNCED"
    message: str = "Successfully synchronized"


class HazardSyncBatchRequest(BaseModel):
    reports: List[HazardSubmitRequest] = Field(..., max_length=50)


class HazardSyncBatchResponse(BaseModel):
    synced_count: int
    results: List[HazardSyncItemResult]


class HazardStatusDetailResponse(BaseModel):
    report_id: str
    hazard_type: str
    status: str
    location_name: str
    created_at_millis: int
    resolved_at_millis: Optional[int] = None


class HazardStatusUpdateRequest(BaseModel):
    status: str = Field(..., description="Target status: RESOLVED or DISMISSED")

    @field_validator("status")
    @classmethod
    def validate_status(cls, v: str) -> str:
        upper = v.upper().strip()
        if upper not in ("RESOLVED", "DISMISSED"):
            raise ValueError("Status must be RESOLVED or DISMISSED")
        return upper


class HazardStatusUpdateResponse(BaseModel):
    report_id: str
    status: str
    updated_at: datetime
