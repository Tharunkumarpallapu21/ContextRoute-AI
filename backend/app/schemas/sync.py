import json
from datetime import datetime
from typing import Any, Literal
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field, SecretStr, field_validator

from app.schemas.geo import Coordinates


def _validate_recovery_token(value: SecretStr) -> SecretStr:
    raw_value = value.get_secret_value()
    if (
        len(raw_value) < 43
        or len(raw_value) > 128
        or not raw_value.isascii()
        or not all(character.isalnum() or character in "-_" for character in raw_value)
    ):
        raise ValueError("recovery_token must be 43-128 base64url characters.")
    return value


class DeviceRegistrationRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    device_id: UUID
    recovery_token: SecretStr = Field(
        json_schema_extra={
            "minLength": 43,
            "maxLength": 128,
            "pattern": "^[A-Za-z0-9_-]+$",
        }
    )
    platform: str = Field(default="android", min_length=1, max_length=30)
    app_version: str | None = Field(default=None, max_length=40)

    @field_validator("recovery_token")
    @classmethod
    def validate_recovery_token(cls, value: SecretStr) -> SecretStr:
        return _validate_recovery_token(value)


class DeviceTokenRotationRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    recovery_token: SecretStr | None = Field(
        default=None,
        json_schema_extra={
            "minLength": 43,
            "maxLength": 128,
            "pattern": "^[A-Za-z0-9_-]+$",
        },
    )

    @field_validator("recovery_token")
    @classmethod
    def validate_recovery_token(cls, value: SecretStr | None) -> SecretStr | None:
        return _validate_recovery_token(value) if value is not None else None


class DeviceTokenRecoveryRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    recovery_token: SecretStr = Field(
        json_schema_extra={
            "minLength": 43,
            "maxLength": 128,
            "pattern": "^[A-Za-z0-9_-]+$",
        }
    )

    @field_validator("recovery_token")
    @classmethod
    def validate_recovery_token(cls, value: SecretStr) -> SecretStr:
        return _validate_recovery_token(value)


class DeviceRegistrationOut(BaseModel):
    device_id: UUID
    access_token: str | None
    created: bool


class SavedPlaceSyncPayload(BaseModel):
    model_config = ConfigDict(extra="forbid")

    id: UUID
    place_id: UUID | None = None
    custom_name: str | None = Field(default=None, max_length=200)
    custom_coordinates: Coordinates | None = None


class SyncEventIn(BaseModel):
    model_config = ConfigDict(extra="forbid")

    event_id: UUID
    entity_type: Literal["preferences", "saved_place", "hazard_report"]
    operation: Literal["upsert", "delete"]
    client_version: int | None = Field(default=None, ge=0)
    payload: dict[str, Any] = Field(default_factory=dict)

    @field_validator("payload")
    @classmethod
    def limit_payload_size(cls, value: dict[str, Any]) -> dict[str, Any]:
        try:
            serialized = json.dumps(
                value,
                allow_nan=False,
                separators=(",", ":"),
                ensure_ascii=False,
            )
        except (TypeError, ValueError):
            raise ValueError("payload must contain only finite JSON values.") from None
        if len(serialized.encode("utf-8")) > 65_536:
            raise ValueError("payload must not exceed 64 KiB")
        return value


class SyncRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    events: list[SyncEventIn] = Field(min_length=1, max_length=100)


class SyncAckRequest(BaseModel):
    model_config = ConfigDict(extra="forbid")

    event_ids: list[UUID] = Field(min_length=1, max_length=500)


class SyncEventResult(BaseModel):
    event_id: UUID
    status: Literal["applied", "conflict", "duplicate", "rejected"]
    entity_id: UUID | None = None
    server_version: int | None = None
    message: str | None = None


class PendingSyncEvent(BaseModel):
    id: UUID
    entity_type: str
    entity_id: UUID
    operation: str
    server_version: int | None
    created_at: datetime


class UserPreferencesState(BaseModel):
    preferences: dict[str, Any]
    version: int
    updated_at: datetime
    deleted_at: datetime | None = None


class SavedPlaceState(BaseModel):
    id: UUID
    place_id: UUID | None
    custom_name: str | None
    version: int
    created_at: datetime
    updated_at: datetime
    deleted_at: datetime | None
    custom_coordinates: Coordinates | None


class HazardReportState(BaseModel):
    id: UUID
    hazard_type: str
    description: str | None
    direction_of_travel: str | None
    severity: str | None
    status: str
    source: str
    submitted_at: datetime
    expires_at: datetime | None
    updated_at: datetime
    coordinates: Coordinates


class GuestSyncState(BaseModel):
    preferences: UserPreferencesState | None
    saved_places: list[SavedPlaceState]
    hazard_reports: list[HazardReportState]
    saved_places_next_offset: int | None = None
    hazard_reports_next_offset: int | None = None
