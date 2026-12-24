import hashlib
import json
import secrets
from datetime import datetime, timezone
from typing import Any
from uuid import UUID

from fastapi import APIRouter, Body, Depends, Header, HTTPException, Query, Response, status
from pydantic import ValidationError
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.api.dependencies import get_db, require_guest_device
from app.core.config import settings
from app.schemas.common import ApiResponse, SourceMetadata
from app.schemas.geo import Coordinates
from app.schemas.hazards import HazardCreate
from app.schemas.sync import (
    DeviceRegistrationOut,
    DeviceRegistrationRequest,
    DeviceTokenRecoveryRequest,
    DeviceTokenRotationRequest,
    GuestSyncState,
    HazardReportState,
    PendingSyncEvent,
    SavedPlaceState,
    SavedPlaceSyncPayload,
    SyncAckRequest,
    SyncEventIn,
    SyncEventResult,
    SyncRequest,
    UserPreferencesState,
)

router = APIRouter(tags=["guest synchronization"])


@router.post("/devices", response_model=ApiResponse[DeviceRegistrationOut], status_code=201)
def register_device(
    payload: DeviceRegistrationRequest,
    response: Response,
    db: Session = Depends(get_db),
) -> ApiResponse[DeviceRegistrationOut]:
    response.headers["Cache-Control"] = "no-store"
    token = secrets.token_urlsafe(32)
    token_hash = hashlib.sha256(token.encode("utf-8")).hexdigest()
    row = db.execute(
        text(
            "INSERT INTO device_installations "
            "(id, token_hash, recovery_token_hash, token_expires_at, platform, app_version, last_seen_at) "
            "VALUES (:id, :token_hash, :recovery_token_hash, "
            "NOW() + (:token_lifetime_days * INTERVAL '1 day'), "
            ":platform, :app_version, NOW()) "
            "ON CONFLICT (id) DO NOTHING RETURNING id"
        ),
        {
            "id": payload.device_id,
            "token_hash": token_hash,
            "recovery_token_hash": hashlib.sha256(
                payload.recovery_token.get_secret_value().encode("utf-8")
            ).hexdigest(),
            "token_lifetime_days": settings.guest_token_lifetime_days,
            "platform": payload.platform,
            "app_version": payload.app_version,
        },
    ).first()
    created = row is not None
    if not created:
        response.status_code = status.HTTP_200_OK
        existing = db.execute(
            text("SELECT revoked_at FROM device_installations WHERE id = :id"),
            {"id": payload.device_id},
        ).mappings().first()
        if existing is None or existing["revoked_at"] is not None:
            db.rollback()
            raise HTTPException(status_code=403, detail="This device installation is unavailable.")
    db.commit()
    return ApiResponse(
        data=DeviceRegistrationOut(
            device_id=payload.device_id,
            access_token=token if created else None,
            created=created,
        ),
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


@router.post("/devices/{device_id}/token/rotate", response_model=ApiResponse[DeviceRegistrationOut])
def rotate_device_token(
    device_id: UUID,
    response: Response,
    payload: DeviceTokenRotationRequest = Body(default=DeviceTokenRotationRequest()),
    authorization: str = Header(alias="Authorization"),
    authenticated_device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[DeviceRegistrationOut]:
    if device_id != authenticated_device_id:
        raise HTTPException(status_code=status.HTTP_403_FORBIDDEN, detail="Device access is not permitted.")

    scheme, _, current_token = authorization.partition(" ")
    if scheme.lower() != "bearer":
        raise HTTPException(status_code=status.HTTP_401_UNAUTHORIZED, detail="Invalid device credentials.")
    current_hash = hashlib.sha256(current_token.strip().encode("utf-8")).hexdigest()
    token = secrets.token_urlsafe(32)
    recovery_token_hash = (
        hashlib.sha256(payload.recovery_token.get_secret_value().encode("utf-8")).hexdigest()
        if payload.recovery_token is not None
        else None
    )
    row = db.execute(
        text(
            "UPDATE device_installations SET token_hash = :token_hash, "
            "recovery_token_hash = COALESCE(:recovery_token_hash, recovery_token_hash), "
            "token_expires_at = NOW() + (:token_lifetime_days * INTERVAL '1 day'), "
            "last_seen_at = NOW() "
            "WHERE id = :device_id AND token_hash = :current_hash "
            "AND revoked_at IS NULL AND token_expires_at > NOW() "
            "RETURNING id"
        ),
        {
            "device_id": device_id,
            "current_hash": current_hash,
            "token_hash": hashlib.sha256(token.encode("utf-8")).hexdigest(),
            "recovery_token_hash": recovery_token_hash,
            "token_lifetime_days": settings.guest_token_lifetime_days,
        },
    ).first()
    if row is None:
        db.rollback()
        raise HTTPException(status_code=status.HTTP_409_CONFLICT, detail="Device credentials changed; authenticate again.")
    db.commit()
    response.headers["Cache-Control"] = "no-store"
    return ApiResponse(
        data=DeviceRegistrationOut(device_id=device_id, access_token=token, created=False),
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


@router.post(
    "/devices/{device_id}/token/recover",
    response_model=ApiResponse[DeviceRegistrationOut],
    summary="Recover an expired device access token",
    description=(
        "Requires the recovery credential created by the client and stored securely on that device. "
        "The credential remains stable across retries; only its SHA-256 hash is stored by the backend."
    ),
)
def recover_device_token(
    device_id: UUID,
    payload: DeviceTokenRecoveryRequest,
    response: Response,
    db: Session = Depends(get_db),
) -> ApiResponse[DeviceRegistrationOut]:
    token = secrets.token_urlsafe(32)
    row = db.execute(
        text(
            "UPDATE device_installations SET token_hash = :token_hash, "
            "token_expires_at = NOW() + (:token_lifetime_days * INTERVAL '1 day'), "
            "last_seen_at = NOW() "
            "WHERE id = :device_id AND recovery_token_hash = :recovery_token_hash "
            "AND revoked_at IS NULL RETURNING id"
        ),
        {
            "device_id": device_id,
            "recovery_token_hash": hashlib.sha256(
                payload.recovery_token.get_secret_value().encode("utf-8")
            ).hexdigest(),
            "token_hash": hashlib.sha256(token.encode("utf-8")).hexdigest(),
            "token_lifetime_days": settings.guest_token_lifetime_days,
        },
    ).first()
    if row is None:
        db.rollback()
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Device recovery credentials are invalid or unavailable.",
            headers={"WWW-Authenticate": "Bearer"},
        )
    db.commit()
    response.headers["Cache-Control"] = "no-store"
    return ApiResponse(
        data=DeviceRegistrationOut(device_id=device_id, access_token=token, created=False),
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


@router.post("/devices/revoke", status_code=status.HTTP_204_NO_CONTENT)
def revoke_device_token(
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> Response:
    db.execute(
        text(
            "UPDATE device_installations SET revoked_at = NOW(), token_hash = NULL, "
            "recovery_token_hash = NULL, token_expires_at = NOW() "
            "WHERE id = :device_id AND revoked_at IS NULL"
        ),
        {"device_id": device_id},
    )
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT)


@router.delete("/devices/me", status_code=status.HTTP_204_NO_CONTENT, summary="Delete this device's server data")
def delete_my_device_data(
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> Response:
    # Synchronize with the existing device row lock used by /sync.
    row = db.execute(
        text("SELECT id FROM device_installations WHERE id = :device_id FOR UPDATE"),
        {"device_id": device_id},
    ).first()
    if row is None:
        raise HTTPException(status_code=404, detail="Device installation not found.")
    # Hazard reports otherwise use SET NULL; explicitly remove this device's reports
    # and their cascading status history. Other devices' records are unaffected.
    db.execute(text("DELETE FROM hazard_reports WHERE device_id = :device_id"), {"device_id": device_id})
    db.execute(text("DELETE FROM device_installations WHERE id = :device_id"), {"device_id": device_id})
    db.commit()
    return Response(status_code=status.HTTP_204_NO_CONTENT, headers={"Cache-Control": "no-store"})


@router.post("/sync", response_model=ApiResponse[list[SyncEventResult]])
def synchronize(
    payload: SyncRequest,
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[list[SyncEventResult]]:
    db.execute(
        text("SELECT id FROM device_installations WHERE id = :device_id FOR UPDATE"),
        {"device_id": device_id},
    )
    results = [_apply_event(db, device_id, event) for event in payload.events]
    db.commit()
    return ApiResponse(
        data=results,
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


def _apply_event(db: Session, device_id: UUID, event: SyncEventIn) -> SyncEventResult:
    request_hash = _sync_event_request_hash(event)
    prior = db.execute(
        text(
            "SELECT entity_id, server_version, request_hash FROM sync_events "
            "WHERE device_id = :device_id AND client_event_id = :event_id"
        ),
        {"device_id": device_id, "event_id": event.event_id},
    ).mappings().first()
    if prior is not None:
        if prior["request_hash"] != request_hash:
            return SyncEventResult(
                event_id=event.event_id,
                status="conflict",
                entity_id=prior["entity_id"],
                server_version=prior["server_version"],
                message=(
                    "This event ID was already used with a different or unverifiable payload. "
                    "Submit the changed event with a new event ID."
                ),
            )
        return SyncEventResult(
            event_id=event.event_id,
            status="duplicate",
            entity_id=prior["entity_id"],
            server_version=prior["server_version"],
        )

    if event.entity_type == "preferences":
        result = _sync_preferences(db, device_id, event)
    elif event.entity_type == "saved_place":
        result = _sync_saved_place(db, device_id, event)
    else:
        result = _sync_hazard(db, device_id, event)
    _record_sync_event(db, device_id, event, result)
    return result


def _sync_event_request_hash(event: SyncEventIn) -> str:
    request = {
        "entity_type": event.entity_type,
        "operation": event.operation,
        "client_version": event.client_version,
        "payload": event.payload,
    }
    canonical_request = json.dumps(
        request,
        ensure_ascii=False,
        allow_nan=False,
        sort_keys=True,
        separators=(",", ":"),
    )
    return hashlib.sha256(canonical_request.encode("utf-8")).hexdigest()


def _sync_preferences(db: Session, device_id: UUID, event: SyncEventIn) -> SyncEventResult:
    current_row = db.execute(
        text("SELECT version FROM user_preferences WHERE device_id = :device_id FOR UPDATE"),
        {"device_id": device_id},
    ).mappings().first()
    current_version = current_row["version"] if current_row else None
    if not _version_matches(event.client_version, current_version):
        return SyncEventResult(
            event_id=event.event_id,
            status="conflict",
            entity_id=device_id,
            server_version=current_version,
            message="Preference version does not match the current server version.",
        )
    version = (current_version or 0) + 1
    if event.operation == "delete":
        db.execute(
            text(
                "INSERT INTO user_preferences (device_id, preferences, version, updated_at, deleted_at) "
                "VALUES (:device_id, '{}'::jsonb, :version, NOW(), NOW()) "
                "ON CONFLICT (device_id) DO UPDATE SET preferences = '{}'::jsonb, "
                "version = EXCLUDED.version, updated_at = NOW(), deleted_at = NOW()"
            ),
            {"device_id": device_id, "version": version},
        )
        return SyncEventResult(
            event_id=event.event_id,
            status="applied",
            entity_id=device_id,
            server_version=version,
        )
    preferences = event.payload.get("preferences")
    if not isinstance(preferences, dict):
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            entity_id=device_id,
            server_version=current_version,
            message="Preferences payload must contain an object.",
        )
    db.execute(
        text(
            "INSERT INTO user_preferences (device_id, preferences, version, updated_at, deleted_at) "
            "VALUES (:device_id, CAST(:preferences AS jsonb), :version, NOW(), NULL) "
            "ON CONFLICT (device_id) DO UPDATE SET preferences = EXCLUDED.preferences, "
            "version = EXCLUDED.version, updated_at = NOW(), deleted_at = NULL"
        ),
        {
            "device_id": device_id,
            "preferences": json.dumps(preferences, separators=(",", ":")),
            "version": version,
        },
    )
    return SyncEventResult(event_id=event.event_id, status="applied", entity_id=device_id, server_version=version)


def _sync_saved_place(db: Session, device_id: UUID, event: SyncEventIn) -> SyncEventResult:
    try:
        place = SavedPlaceSyncPayload.model_validate(event.payload)
    except ValidationError:
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            message="Saved-place payload is invalid.",
        )
    if event.operation == "upsert" and place.place_id is None and place.custom_coordinates is None:
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            message="A saved place needs a catalog place or custom coordinates.",
        )

    existing = db.execute(
        text("SELECT device_id, version FROM saved_places WHERE id = :id FOR UPDATE"),
        {"id": place.id},
    ).mappings().first()
    if existing is not None and existing["device_id"] != device_id:
        return SyncEventResult(event_id=event.event_id, status="rejected", message="Saved-place ID is not available.")
    current_version = existing["version"] if existing is not None else None
    if not _version_matches(event.client_version, current_version):
        return SyncEventResult(
            event_id=event.event_id,
            status="conflict",
            entity_id=place.id,
            server_version=current_version,
            message="Saved-place version does not match the current server version.",
        )
    if event.operation == "delete":
        if existing is None:
            tombstone = db.execute(
                text(
                    "INSERT INTO saved_places "
                    "(id, device_id, deleted_at, version, updated_at) "
                    "VALUES (:id, :device_id, NOW(), 1, NOW()) "
                    "ON CONFLICT (id) DO NOTHING RETURNING id"
                ),
                {"id": place.id, "device_id": device_id},
            ).first()
            if tombstone is None:
                return SyncEventResult(
                    event_id=event.event_id,
                    status="conflict",
                    entity_id=place.id,
                    message="Saved-place ID changed while the delete was being applied.",
                )
            return SyncEventResult(
                event_id=event.event_id,
                status="applied",
                entity_id=place.id,
                server_version=1,
            )
        version = existing["version"] + 1
        db.execute(
            text(
                "UPDATE saved_places SET deleted_at = NOW(), updated_at = NOW(), version = :version "
                "WHERE id = :id AND device_id = :device_id"
            ),
            {"id": place.id, "device_id": device_id, "version": version},
        )
        return SyncEventResult(event_id=event.event_id, status="applied", entity_id=place.id, server_version=version)

    if place.place_id is not None:
        found = db.execute(
            text("SELECT EXISTS(SELECT 1 FROM places WHERE id = :place_id AND is_active = TRUE)"),
            {"place_id": place.place_id},
        ).scalar_one()
        if not found:
            return SyncEventResult(event_id=event.event_id, status="rejected", entity_id=place.id, message="Place not found.")
    coordinates = place.custom_coordinates
    version = (existing["version"] if existing else 0) + 1
    saved = db.execute(
        text(
            "INSERT INTO saved_places "
            "(id, device_id, place_id, custom_name, custom_location, version, updated_at, deleted_at) "
            "VALUES (:id, :device_id, :place_id, :custom_name, "
            "CASE WHEN CAST(:latitude AS double precision) IS NULL THEN NULL ELSE "
            "ST_SetSRID(ST_MakePoint(CAST(:longitude AS double precision), "
            "CAST(:latitude AS double precision)), 4326)::geography END, "
            ":version, NOW(), NULL) "
            "ON CONFLICT (id) DO UPDATE SET place_id = EXCLUDED.place_id, "
            "custom_name = EXCLUDED.custom_name, custom_location = EXCLUDED.custom_location, "
            "version = EXCLUDED.version, updated_at = NOW(), deleted_at = NULL "
            "WHERE saved_places.device_id = :device_id RETURNING id"
        ),
        {
            "id": place.id,
            "device_id": device_id,
            "place_id": place.place_id,
            "custom_name": place.custom_name,
            "latitude": coordinates.latitude if coordinates else None,
            "longitude": coordinates.longitude if coordinates else None,
            "version": version,
        },
    ).first()
    if saved is None:
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            entity_id=place.id,
            message="Saved-place ID is not available.",
        )
    return SyncEventResult(event_id=event.event_id, status="applied", entity_id=place.id, server_version=version)


def _version_matches(client_version: int | None, current_version: int | None) -> bool:
    if current_version is None:
        return client_version in (None, 0)
    return client_version == current_version


def _sync_hazard(db: Session, device_id: UUID, event: SyncEventIn) -> SyncEventResult:
    if event.operation == "delete":
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            message="Submitted hazard reports cannot be deleted through synchronization.",
        )
    try:
        hazard = HazardCreate.model_validate(event.payload)
    except ValidationError:
        return SyncEventResult(event_id=event.event_id, status="rejected", message="Hazard payload is invalid.")

    db.execute(
        text(
            "SELECT pg_advisory_xact_lock("
            "hashtextextended(CAST(:device_id AS text), 0))"
        ),
        {"device_id": device_id},
    )
    existing = db.execute(
        text(
            "SELECT id, hazard_type, description, direction_of_travel, severity_reported, "
            "ST_Y(location::geometry) AS latitude, ST_X(location::geometry) AS longitude "
            "FROM hazard_reports WHERE device_id = :device_id AND idempotency_key = :event_id"
        ),
        {"device_id": device_id, "event_id": event.event_id},
    ).mappings().first()
    if existing is not None:
        same_payload = (
            existing["hazard_type"] == hazard.hazard_type.value
            and existing["description"] == hazard.description
            and existing["direction_of_travel"] == hazard.direction_of_travel
            and existing["severity_reported"] == (hazard.severity.value if hazard.severity else None)
            and abs(existing["latitude"] - hazard.coordinates.latitude) < 1e-7
            and abs(existing["longitude"] - hazard.coordinates.longitude) < 1e-7
        )
        return SyncEventResult(
            event_id=event.event_id,
            status="applied" if same_payload else "rejected",
            entity_id=existing["id"],
            server_version=1 if same_payload else None,
            message=None if same_payload else "Idempotency key was already used with a different report.",
        )

    recent_count = db.execute(
        text(
            "SELECT count(*) FROM hazard_reports "
            "WHERE device_id = :device_id AND submitted_at >= NOW() - INTERVAL '1 hour'"
        ),
        {"device_id": device_id},
    ).scalar_one()
    if recent_count >= 20:
        return SyncEventResult(
            event_id=event.event_id,
            status="rejected",
            message="Hazard report rate limit exceeded.",
        )

    row = db.execute(
        text(
            "INSERT INTO hazard_reports "
            "(device_id, hazard_type, description, location, direction_of_travel, "
            "severity_reported, status, source, idempotency_key) "
            "VALUES (:device_id, :hazard_type, :description, "
            "ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, "
            ":direction, :severity, 'pending_review', 'community', :event_id) "
            "ON CONFLICT (device_id, idempotency_key) "
            "WHERE device_id IS NOT NULL AND idempotency_key IS NOT NULL DO NOTHING "
            "RETURNING id"
        ),
        {
            "device_id": device_id,
            "hazard_type": hazard.hazard_type.value,
            "description": hazard.description,
            "latitude": hazard.coordinates.latitude,
            "longitude": hazard.coordinates.longitude,
            "direction": hazard.direction_of_travel,
            "severity": hazard.severity.value if hazard.severity else None,
            "event_id": event.event_id,
        },
    ).mappings().first()
    if row is not None:
        entity_id = row["id"]
        db.execute(
            text(
                "INSERT INTO hazard_status_history "
                "(hazard_id, old_status, new_status, changed_by, reason) "
                "VALUES (:hazard_id, NULL, 'pending_review', 'device', 'Synchronized community submission')"
            ),
            {"hazard_id": entity_id},
        )
    else:
        entity_id = db.execute(
            text(
                "SELECT id FROM hazard_reports WHERE device_id = :device_id AND idempotency_key = :event_id"
            ),
            {"device_id": device_id, "event_id": event.event_id},
        ).scalar_one()
    return SyncEventResult(event_id=event.event_id, status="applied", entity_id=entity_id, server_version=1)


def _record_sync_event(
    db: Session,
    device_id: UUID,
    event: SyncEventIn,
    result: SyncEventResult,
) -> None:
    entity_id = result.entity_id or device_id
    db.execute(
        text(
            "INSERT INTO sync_events "
            "(device_id, client_event_id, entity_type, entity_id, operation, client_version, "
            "server_version, request_hash, processed_at) "
            "VALUES (:device_id, :event_id, :entity_type, :entity_id, :operation, "
            ":client_version, :server_version, :request_hash, NOW()) "
            "ON CONFLICT (device_id, client_event_id) DO NOTHING"
        ),
        {
            "device_id": device_id,
            "event_id": event.event_id,
            "entity_type": event.entity_type,
            "entity_id": entity_id,
            "operation": event.operation,
            "client_version": event.client_version,
            "server_version": result.server_version,
            "request_hash": _sync_event_request_hash(event),
        },
    )


@router.get("/sync/pending", response_model=ApiResponse[list[PendingSyncEvent]])
def pending_sync_events(
    limit: int = Query(default=100, ge=1, le=500),
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[list[PendingSyncEvent]]:
    rows = db.execute(
        text(
            "SELECT id, entity_type, entity_id, operation, server_version, created_at "
            "FROM sync_events WHERE device_id = :device_id AND processed_at IS NULL "
            "ORDER BY created_at, id LIMIT :limit"
        ),
        {"device_id": device_id, "limit": limit},
    ).mappings()
    return ApiResponse(
        data=[PendingSyncEvent(**row) for row in rows],
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


@router.post("/sync/ack", response_model=ApiResponse[int])
def acknowledge_sync_events(
    payload: SyncAckRequest,
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[int]:
    acknowledged = db.execute(
        text(
            "UPDATE sync_events SET processed_at = NOW() "
            "WHERE device_id = :device_id AND id = ANY(:event_ids) AND processed_at IS NULL "
            "RETURNING id"
        ),
        {"device_id": device_id, "event_ids": payload.event_ids},
    ).scalars().all()
    db.commit()
    return ApiResponse(
        data=len(acknowledged),
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )


@router.get("/sync/state", response_model=ApiResponse[GuestSyncState])
def sync_state(
    page_size: int = Query(default=100, ge=1, le=500),
    saved_places_offset: int = Query(default=0, ge=0),
    hazard_reports_offset: int = Query(default=0, ge=0),
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[GuestSyncState]:
    preference_row = db.execute(
        text(
            "SELECT preferences, version, updated_at, deleted_at "
            "FROM user_preferences WHERE device_id = :device_id"
        ),
        {"device_id": device_id},
    ).mappings().first()
    saved_rows = db.execute(
        text(
            "SELECT id, place_id, custom_name, version, created_at, updated_at, deleted_at, "
            "ST_Y(custom_location::geometry) AS latitude, ST_X(custom_location::geometry) AS longitude "
            "FROM saved_places WHERE device_id = :device_id "
            "ORDER BY updated_at DESC, id DESC LIMIT :limit OFFSET :offset"
        ),
        {
            "device_id": device_id,
            "limit": page_size + 1,
            "offset": saved_places_offset,
        },
    ).mappings().all()
    hazard_rows = db.execute(
        text(
            "SELECT id, hazard_type, description, direction_of_travel, severity_reported, "
            "status, source, submitted_at, expires_at, updated_at, "
            "ST_Y(location::geometry) AS latitude, ST_X(location::geometry) AS longitude "
            "FROM hazard_reports WHERE device_id = :device_id "
            "ORDER BY updated_at DESC, id DESC LIMIT :limit OFFSET :offset"
        ),
        {
            "device_id": device_id,
            "limit": page_size + 1,
            "offset": hazard_reports_offset,
        },
    ).mappings().all()
    has_more_saved_places = len(saved_rows) > page_size
    has_more_hazard_reports = len(hazard_rows) > page_size
    saved_rows = saved_rows[:page_size]
    hazard_rows = hazard_rows[:page_size]
    return ApiResponse(
        data=GuestSyncState(
            preferences=(
                UserPreferencesState.model_validate(dict(preference_row))
                if preference_row
                else None
            ),
            saved_places=[
                SavedPlaceState.model_validate({
                    **dict(row),
                    "custom_coordinates": (
                        Coordinates(latitude=row["latitude"], longitude=row["longitude"])
                        if row["latitude"] is not None and row["longitude"] is not None
                        else None
                    ),
                })
                for row in saved_rows
            ],
            hazard_reports=[
                HazardReportState.model_validate({
                    "id": row["id"],
                    "hazard_type": row["hazard_type"],
                    "description": row["description"],
                    "direction_of_travel": row["direction_of_travel"],
                    "severity": row["severity_reported"],
                    "status": row["status"],
                    "source": row["source"],
                    "submitted_at": row["submitted_at"],
                    "expires_at": row["expires_at"],
                    "updated_at": row["updated_at"],
                    "coordinates": Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
                })
                for row in hazard_rows
            ],
            saved_places_next_offset=(
                saved_places_offset + len(saved_rows) if has_more_saved_places else None
            ),
            hazard_reports_next_offset=(
                hazard_reports_offset + len(hazard_rows) if has_more_hazard_reports else None
            ),
        ),
        meta=SourceMetadata(
            source="contextroute_backend",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )
