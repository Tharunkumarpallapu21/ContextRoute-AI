from datetime import datetime
from typing import Optional
from pydantic import BaseModel, Field

class GuestSessionCreateRequest(BaseModel):
    installation_id: str = Field(..., min_length=8, max_length=255, description="Persistent client installation identifier")
    device_info: Optional[str] = Field(None, max_length=255, description="Device model and Android OS version info")
    app_version: Optional[str] = Field(None, max_length=50, description="ContextRoute AI app version")


class GuestSessionCreateResponse(BaseModel):
    guest_token: str
    recovery_secret: str
    installation_id: str
    created_at: datetime
    expires_at: datetime


class GuestSessionValidateResponse(BaseModel):
    valid: bool
    guest_token: str
    last_active: datetime


class GuestSessionRecoverRequest(BaseModel):
    installation_id: str = Field(..., min_length=8, max_length=255, description="Persistent client installation identifier")
    recovery_secret: str = Field(..., min_length=12, max_length=255, description="Recovery secret provided at session creation")


class GuestSessionRecoverResponse(BaseModel):
    guest_token: str
    recovery_secret: str
    status: str = "recovered"


class GuestSessionRotateResponse(BaseModel):
    guest_token: str
    rotated_at: datetime


class GuestSessionRevokeResponse(BaseModel):
    status: str = "revoked"
