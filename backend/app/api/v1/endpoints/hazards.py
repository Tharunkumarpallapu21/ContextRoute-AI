from datetime import datetime, timezone
from typing import Any
from uuid import UUID

from fastapi import APIRouter, Depends, Header, HTTPException, Query, Response, status
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.api.dependencies import get_db, require_admin_token, require_guest_device
from app.core.config import settings
from app.schemas.common import ApiResponse, PaginationMetadata, SourceMetadata
from app.schemas.geo import Coordinates
from app.schemas.hazards import HazardCreate, HazardOut, HazardStatusUpdate
from app.services.freshness import freshness_for

router = APIRouter(prefix="/hazards", tags=["hazards"])
HAZARD_SELECT = """
    SELECT id, hazard_type, description, direction_of_travel, severity_reported,
           status, source, submitted_at, expires_at, updated_at,
           ST_Y(location::geometry) AS latitude,
           ST_X(location::geometry) AS longitude
    FROM hazard_reports
"""
PUBLIC_STATUSES = ("submitted", "pending_review", "verified")


def _hazard(row: Any, distance_meters: float | None = None) -> HazardOut:
    return HazardOut(
        id=row["id"],
        hazard_type=row["hazard_type"],
        description=row["description"],
        coordinates=Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
        direction_of_travel=row["direction_of_travel"],
        severity=row["severity_reported"],
        status=row["status"],
        source=row["source"],
        submitted_at=row["submitted_at"],
        expires_at=row["expires_at"],
        updated_at=row["updated_at"],
        distance_meters=distance_meters,
    )


def _same_idempotent_payload(row: Any, payload: HazardCreate) -> bool:
    return (
        row["hazard_type"] == payload.hazard_type.value
        and row["description"] == payload.description
        and row["direction_of_travel"] == payload.direction_of_travel
        and row["severity_reported"] == (payload.severity.value if payload.severity else None)
        and abs(row["latitude"] - payload.coordinates.latitude) < 1e-7
        and abs(row["longitude"] - payload.coordinates.longitude) < 1e-7
    )


@router.post("", response_model=ApiResponse[HazardOut], status_code=status.HTTP_201_CREATED)
def submit_hazard(
    payload: HazardCreate,
    response: Response,
    idempotency_key: UUID = Header(alias="Idempotency-Key"),
    device_id: UUID = Depends(require_guest_device),
    db: Session = Depends(get_db),
) -> ApiResponse[HazardOut]:
    params = {
        "device_id": device_id,
        "hazard_type": payload.hazard_type.value,
        "description": payload.description,
        "latitude": payload.coordinates.latitude,
        "longitude": payload.coordinates.longitude,
        "direction": payload.direction_of_travel,
        "severity": payload.severity.value if payload.severity else None,
        "idempotency_key": idempotency_key,
    }
    existing = db.execute(
        text(
            HAZARD_SELECT
            + " WHERE device_id = :device_id AND idempotency_key = :idempotency_key"
        ),
        {"device_id": device_id, "idempotency_key": idempotency_key},
    ).mappings().first()
    if existing is not None:
        if not _same_idempotent_payload(existing, payload):
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Idempotency key was already used with a different report.",
            )
        response.status_code = status.HTTP_200_OK
        return ApiResponse(
            data=_hazard(existing),
            meta=SourceMetadata(
                source="community_report",
                retrieved_at=datetime.now(timezone.utc),
                observed_at=existing["submitted_at"],
                freshness=freshness_for(
                    existing["submitted_at"],
                    existing["expires_at"],
                    settings.provider_stale_after_seconds,
                ),
                is_cached=False,
                attribution="User-submitted reports are unverified unless status explicitly says verified.",
            ),
        )
    db.execute(
        text(
            "SELECT pg_advisory_xact_lock("
            "hashtextextended(CAST(:device_id AS text), 0))"
        ),
        {"device_id": device_id},
    )
    recent_count = db.execute(
        text(
            "SELECT count(*) FROM hazard_reports "
            "WHERE device_id = :device_id AND submitted_at >= NOW() - INTERVAL '1 hour'"
        ),
        {"device_id": device_id},
    ).scalar_one()
    if recent_count >= 20:
        db.rollback()
        raise HTTPException(status_code=429, detail="Hazard report rate limit exceeded.")

    row = db.execute(
        text(
            "INSERT INTO hazard_reports "
            "(device_id, hazard_type, description, location, direction_of_travel, "
            "severity_reported, status, source, idempotency_key) "
            "VALUES (:device_id, :hazard_type, :description, "
            "ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, "
            ":direction, :severity, 'pending_review', 'community', :idempotency_key) "
            "ON CONFLICT (device_id, idempotency_key) "
            "WHERE device_id IS NOT NULL AND idempotency_key IS NOT NULL DO NOTHING "
            "RETURNING id, hazard_type, description, direction_of_travel, severity_reported, "
            "status, source, submitted_at, expires_at, updated_at, "
            "ST_Y(location::geometry) AS latitude, ST_X(location::geometry) AS longitude"
        ),
        params,
    ).mappings().first()

    if row is not None:
        db.execute(
            text(
                "INSERT INTO hazard_status_history "
                "(hazard_id, old_status, new_status, changed_by, reason) "
                "VALUES (:hazard_id, NULL, 'pending_review', 'device', 'Community submission')"
            ),
            {"hazard_id": row["id"]},
        )
    else:
        row = db.execute(
            text(
                HAZARD_SELECT
                + " WHERE device_id = :device_id AND idempotency_key = :idempotency_key"
            ),
            {"device_id": device_id, "idempotency_key": idempotency_key},
        ).mappings().first()
        if row is None:
            db.rollback()
            raise HTTPException(status_code=409, detail="Idempotency key could not be resolved.")
        if not _same_idempotent_payload(row, payload):
            db.rollback()
            raise HTTPException(
                status_code=status.HTTP_409_CONFLICT,
                detail="Idempotency key was already used with a different report.",
            )
        response.status_code = status.HTTP_200_OK
    db.commit()
    return ApiResponse(
        data=_hazard(row),
        meta=SourceMetadata(
            source="community_report",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=row["submitted_at"],
            freshness="recently_refreshed",
            is_cached=False,
            attribution="New community reports start in pending_review and are not verified.",
        ),
    )


@router.get("/nearby", response_model=ApiResponse[list[HazardOut]])
def nearby_hazards(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=5_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=50, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[HazardOut]]:
    if radius_m > settings.max_nearby_radius_m:
        raise HTTPException(status_code=422, detail=f"radius_m must not exceed {settings.max_nearby_radius_m}.")
    query_params = {
        "latitude": latitude,
        "longitude": longitude,
        "radius_m": radius_m,
        "statuses": list(PUBLIC_STATUSES),
    }
    filters = (
        "status = ANY(:statuses) AND (expires_at IS NULL OR expires_at > NOW()) "
        "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m)"
    )
    total = db.execute(
        text("SELECT count(*) FROM hazard_reports WHERE " + filters),
        query_params,
    ).scalar_one()
    select_with_distance = HAZARD_SELECT.replace(
        "FROM hazard_reports",
        ", ST_Distance(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography) "
        "AS distance_meters FROM hazard_reports",
        1,
    )
    rows = db.execute(
        text(
            select_with_distance
            + f" WHERE {filters} "
            "ORDER BY distance_meters, submitted_at DESC LIMIT :limit OFFSET :offset"
        ),
        {
            **query_params,
            "limit": page_size,
            "offset": (page - 1) * page_size,
        },
    ).mappings().all()
    oldest = min((row["submitted_at"] for row in rows), default=None)
    return ApiResponse(
        data=[_hazard(row, row["distance_meters"]) for row in rows],
        pagination=PaginationMetadata(
            page=page,
            page_size=page_size,
            total=total,
            has_more=page * page_size < total,
        ),
        meta=SourceMetadata(
            source="community_reports",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=oldest,
            freshness=freshness_for(oldest, None, settings.provider_stale_after_seconds),
            is_cached=False,
            attribution="User-submitted reports are unverified unless status explicitly says verified.",
        ),
    )


@router.get("/{hazard_id}", response_model=ApiResponse[HazardOut])
def get_hazard(hazard_id: UUID, db: Session = Depends(get_db)) -> ApiResponse[HazardOut]:
    row = db.execute(
        text(
            HAZARD_SELECT
            + " WHERE id = :hazard_id AND status = ANY(:statuses) "
            "AND (expires_at IS NULL OR expires_at > NOW())"
        ),
        {"hazard_id": hazard_id, "statuses": list(PUBLIC_STATUSES)},
    ).mappings().first()
    if row is None:
        raise HTTPException(status_code=404, detail="Hazard report not found.")
    return ApiResponse(
        data=_hazard(row),
        meta=SourceMetadata(
            source=row["source"],
            retrieved_at=datetime.now(timezone.utc),
            observed_at=row["submitted_at"],
            freshness=freshness_for(row["submitted_at"], row["expires_at"], settings.provider_stale_after_seconds),
            is_cached=False,
        ),
    )


@router.patch("/{hazard_id}/status", response_model=ApiResponse[HazardOut], dependencies=[Depends(require_admin_token)])
def update_hazard_status(
    hazard_id: UUID,
    payload: HazardStatusUpdate,
    db: Session = Depends(get_db),
) -> ApiResponse[HazardOut]:
    current = db.execute(
        text("SELECT status, device_id FROM hazard_reports WHERE id = :hazard_id FOR UPDATE"),
        {"hazard_id": hazard_id},
    ).mappings().first()
    if current is None:
        raise HTTPException(status_code=404, detail="Hazard report not found.")
    allowed = {
        "submitted": {"pending_review", "verified", "rejected", "resolved", "expired"},
        "pending_review": {"verified", "rejected", "resolved", "expired"},
        "verified": {"resolved", "expired"},
    }
    if payload.status not in allowed.get(current["status"], set()):
        raise HTTPException(status_code=409, detail="This hazard status transition is not permitted.")
    db.execute(
        text("UPDATE hazard_reports SET status = :status, updated_at = NOW() WHERE id = :hazard_id"),
        {"hazard_id": hazard_id, "status": payload.status},
    )
    db.execute(
        text(
            "INSERT INTO hazard_status_history "
            "(hazard_id, old_status, new_status, changed_by, reason) "
            "VALUES (:hazard_id, :old_status, :new_status, 'admin', :reason)"
        ),
        {
            "hazard_id": hazard_id,
            "old_status": current["status"],
            "new_status": payload.status,
            "reason": payload.reason,
        },
    )
    if current["device_id"] is not None:
        db.execute(
            text(
                "INSERT INTO sync_events "
                "(device_id, entity_type, entity_id, operation, processed_at) "
                "VALUES (:device_id, 'hazard_report', :hazard_id, 'status_update', NULL)"
            ),
            {"device_id": current["device_id"], "hazard_id": hazard_id},
        )
    row = db.execute(
        text(HAZARD_SELECT + " WHERE id = :hazard_id"),
        {"hazard_id": hazard_id},
    ).mappings().one()
    db.commit()
    return ApiResponse(
        data=_hazard(row),
        meta=SourceMetadata(
            source="community_report",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=row["updated_at"],
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )
