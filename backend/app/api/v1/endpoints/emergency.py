from datetime import datetime, timezone
from typing import Any
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.core.config import settings
from app.schemas.common import ApiResponse, PaginationMetadata, SourceMetadata
from app.schemas.emergency import EmergencyFacilityOut
from app.schemas.geo import Coordinates
from app.services.freshness import freshness_for

router = APIRouter(prefix="/emergency", tags=["emergency facilities"])
FACILITY_SELECT = """
    SELECT id, name, facility_type, address, phone, verification_status, source,
           COALESCE(source_updated_at, imported_at) AS last_updated_at,
           last_verified_at,
           ST_Y(location::geometry) AS latitude,
           ST_X(location::geometry) AS longitude
    FROM emergency_facilities
"""
FACILITY_FILTERS = {
    "hospital": ("hospital", "clinic", "medical_centre"),
    "police": ("police", "police_station"),
    "fire": ("fire", "fire_station"),
}


def _facility(row: Any, distance_meters: float | None = None) -> EmergencyFacilityOut:
    return EmergencyFacilityOut(
        id=row["id"],
        name=row["name"],
        facility_type=row["facility_type"],
        coordinates=Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
        address=row["address"] or {},
        phone=row["phone"],
        verification_status=row["verification_status"],
        source=row["source"],
        last_updated_at=row["last_updated_at"],
        distance_meters=distance_meters,
    )


def _nearby_facilities(
    facility_types: tuple[str, ...],
    latitude: float,
    longitude: float,
    radius_m: int,
    page: int,
    page_size: int,
    db: Session,
) -> ApiResponse[list[EmergencyFacilityOut]]:
    if radius_m > settings.max_nearby_radius_m:
        raise HTTPException(status_code=422, detail=f"radius_m must not exceed {settings.max_nearby_radius_m}.")
    params = {
        "types": list(facility_types),
        "latitude": latitude,
        "longitude": longitude,
        "radius_m": radius_m,
        "limit": page_size,
        "offset": (page - 1) * page_size,
    }
    total = db.execute(
        text(
            "SELECT count(*) FROM emergency_facilities "
            "WHERE facility_type = ANY(:types) "
            "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m)"
        ),
        params,
    ).scalar_one()
    select_with_distance = FACILITY_SELECT.replace(
        "FROM emergency_facilities",
        ", ST_Distance(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography) "
        "AS distance_meters FROM emergency_facilities",
        1,
    )
    rows = db.execute(
        text(
            select_with_distance
            + " WHERE facility_type = ANY(:types) "
            "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m) "
            "ORDER BY distance_meters, name LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    oldest = min((row["last_updated_at"] for row in rows), default=None)
    return ApiResponse(
        data=[_facility(row, row["distance_meters"]) for row in rows],
        pagination=PaginationMetadata(
            page=page,
            page_size=page_size,
            total=total,
            has_more=page * page_size < total,
        ),
        meta=SourceMetadata(
            source="emergency_facility_catalog",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=oldest,
            freshness=freshness_for(
                oldest,
                None,
                settings.provider_stale_after_seconds,
            ),
            is_cached=True,
            attribution="Facility source and verification status are provided per result.",
        ),
    )


@router.get("/hospitals/nearby", response_model=ApiResponse[list[EmergencyFacilityOut]])
def nearby_hospitals(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=10_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[EmergencyFacilityOut]]:
    return _nearby_facilities(FACILITY_FILTERS["hospital"], latitude, longitude, radius_m, page, page_size, db)


@router.get("/police/nearby", response_model=ApiResponse[list[EmergencyFacilityOut]])
def nearby_police(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=10_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[EmergencyFacilityOut]]:
    return _nearby_facilities(FACILITY_FILTERS["police"], latitude, longitude, radius_m, page, page_size, db)


@router.get("/fire/nearby", response_model=ApiResponse[list[EmergencyFacilityOut]])
def nearby_fire_stations(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=10_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[EmergencyFacilityOut]]:
    return _nearby_facilities(FACILITY_FILTERS["fire"], latitude, longitude, radius_m, page, page_size, db)


@router.get("/facilities/nearby", response_model=ApiResponse[list[EmergencyFacilityOut]])
def nearby_facilities(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    facility_type: str = Query(min_length=1, max_length=80),
    radius_m: int = Query(default=10_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[EmergencyFacilityOut]]:
    return _nearby_facilities(
        (facility_type.lower(),),
        latitude,
        longitude,
        radius_m,
        page,
        page_size,
        db,
    )


@router.get("/facilities/{facility_id}", response_model=ApiResponse[EmergencyFacilityOut])
def get_facility(facility_id: UUID, db: Session = Depends(get_db)) -> ApiResponse[EmergencyFacilityOut]:
    row = db.execute(
        text(FACILITY_SELECT + " WHERE id = :facility_id"),
        {"facility_id": facility_id},
    ).mappings().first()
    if row is None:
        raise HTTPException(status_code=404, detail="Emergency facility not found.")
    return ApiResponse(
        data=_facility(row),
        meta=SourceMetadata(
            source=row["source"],
            retrieved_at=datetime.now(timezone.utc),
            observed_at=row["last_updated_at"],
            freshness=freshness_for(
                row["last_updated_at"],
                None,
                settings.provider_stale_after_seconds,
            ),
            is_cached=True,
            attribution="Facility information does not connect to or guarantee emergency response.",
        ),
    )
