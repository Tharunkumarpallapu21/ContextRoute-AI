from datetime import datetime, timezone
from typing import Any, Literal
from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.core.config import settings
from app.schemas.common import ApiResponse, PaginationMetadata, SourceMetadata
from app.schemas.context import ProviderMetadataOut, RoadConditionOut, TrafficObservationOut
from app.schemas.geo import Coordinates
from app.services.freshness import freshness_for

router = APIRouter(tags=["traffic and road context"])


@router.get("/traffic/nearby", response_model=ApiResponse[list[TrafficObservationOut]])
def nearby_traffic(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=5_000, ge=1),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=50, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[TrafficObservationOut]]:
    if radius_m > settings.max_nearby_radius_m:
        raise HTTPException(status_code=422, detail=f"radius_m must not exceed {settings.max_nearby_radius_m}.")
    params = {
        "latitude": latitude,
        "longitude": longitude,
        "radius_m": radius_m,
        "limit": page_size,
        "offset": (page - 1) * page_size,
    }
    count = db.execute(
        text(
            "SELECT count(*) FROM traffic_observations WHERE location IS NOT NULL "
            "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m)"
        ),
        params,
    ).scalar_one()
    rows = db.execute(
        text(
            "SELECT id, provider_key, road_reference, congestion_level, speed_kph, "
            "observed_at, retrieved_at, expires_at, "
            "ST_Y(location::geometry) AS latitude, ST_X(location::geometry) AS longitude, "
            "ST_Distance(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography) "
            "AS distance_meters "
            "FROM traffic_observations WHERE location IS NOT NULL "
            "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m) "
            "ORDER BY distance_meters, observed_at DESC LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    providers = {
        row["provider_key"]: row
        for row in db.execute(
            text(
                "SELECT provider_key, provider_type, enabled, last_success_at "
                "FROM provider_metadata WHERE provider_key = ANY(:keys)"
            ),
            {"keys": list({row["provider_key"] for row in rows})},
        ).mappings().all()
    } if rows else {}
    data: list[TrafficObservationOut] = []
    for row in rows:
        provider = providers.get(row["provider_key"])
        freshness = freshness_for(
            row["observed_at"],
            row["expires_at"],
            settings.provider_stale_after_seconds,
            provider_is_live=bool(
                provider
                and provider["enabled"]
                and provider["provider_type"] in {"live", "live_traffic"}
                and provider["last_success_at"] is not None
                and (
                    datetime.now(timezone.utc) - provider["last_success_at"]
                ).total_seconds() <= 300
            ),
        )
        data.append(
            TrafficObservationOut(
                id=row["id"],
                provider=row["provider_key"],
                coordinates=Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
                road_reference=row["road_reference"],
                congestion_level=row["congestion_level"],
                speed_kph=float(row["speed_kph"]) if row["speed_kph"] is not None else None,
                distance_meters=row["distance_meters"],
                observed_at=row["observed_at"],
                retrieved_at=row["retrieved_at"],
                freshness=freshness,
                data_kind="live_provider_data" if freshness == "live" else "provider_observation",
            )
        )
    latest = max((row["observed_at"] for row in rows), default=None)
    return ApiResponse(
        data=data,
        pagination=PaginationMetadata(
            page=page,
            page_size=page_size,
            total=count,
            has_more=page * page_size < count,
        ),
        meta=SourceMetadata(
            source="configured_traffic_providers" if rows else "no_available_provider_data",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=latest,
            freshness="unavailable" if not rows else min(
                (item.freshness for item in data),
                key=("unavailable", "stale", "cached", "recently_refreshed", "live").index,
            ),
            is_cached=bool(rows),
            attribution="Static route estimates are not traffic-aware; values here are provider observations only.",
        ),
    )


@router.get("/road-conditions/nearby", response_model=ApiResponse[list[RoadConditionOut]])
def nearby_road_conditions(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=5_000, ge=1),
    condition_type: str | None = Query(default=None, max_length=80),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=50, ge=1, le=100),
    db: Session = Depends(get_db),
) -> ApiResponse[list[RoadConditionOut]]:
    if radius_m > settings.max_nearby_radius_m:
        raise HTTPException(status_code=422, detail=f"radius_m must not exceed {settings.max_nearby_radius_m}.")
    params = {
        "latitude": latitude,
        "longitude": longitude,
        "radius_m": radius_m,
        "condition_type": condition_type,
        "limit": page_size,
        "offset": (page - 1) * page_size,
    }
    count = db.execute(
        text(
            "SELECT count(*) FROM road_condition_reports "
            "WHERE (:condition_type IS NULL OR condition_type = :condition_type) "
            "AND ST_DWithin(location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m)"
        ),
        params,
    ).scalar_one()
    rows = db.execute(
        text(
            "SELECT r.id, r.source, r.condition_type, r.description, r.status, r.observed_at, r.retrieved_at, r.expires_at, "
            "pm.provider_type, pm.enabled AS provider_enabled, pm.last_success_at, "
            "properties, ST_Y(location::geometry) AS latitude, ST_X(location::geometry) AS longitude, "
            "ST_Distance(r.location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography) "
            "AS distance_meters "
            "FROM road_condition_reports r "
            "LEFT JOIN provider_metadata pm ON pm.provider_key = r.source "
            "WHERE (:condition_type IS NULL OR r.condition_type = :condition_type) "
            "AND ST_DWithin(r.location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m) "
            "ORDER BY distance_meters, retrieved_at DESC LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    data: list[RoadConditionOut] = []
    for row in rows:
        freshness = freshness_for(
            row["observed_at"] or row["retrieved_at"],
            row["expires_at"],
            settings.provider_stale_after_seconds,
            provider_is_live=bool(
                row["provider_enabled"]
                and row["provider_type"] in {"live", "live_traffic"}
                and row["last_success_at"] is not None
                and (
                    datetime.now(timezone.utc) - row["last_success_at"]
                ).total_seconds() <= 300
            ),
        )
        if row["source"] == "community":
            data_kind: Literal[
                "community_report",
                "live_provider_data",
                "provider_observation",
                "static_reference_data",
            ] = "community_report"
        elif freshness == "live":
            data_kind = "live_provider_data"
        elif row["provider_type"] is not None:
            data_kind = "provider_observation"
        else:
            data_kind = "static_reference_data"
        data.append(
            RoadConditionOut(
                id=row["id"],
                source=row["source"],
                condition_type=row["condition_type"],
                description=row["description"],
                status=row["status"],
                coordinates=Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
                distance_meters=row["distance_meters"],
                observed_at=row["observed_at"],
                retrieved_at=row["retrieved_at"],
                expires_at=row["expires_at"],
                properties=row["properties"] or {},
                freshness=freshness,
                data_kind=data_kind,
            )
        )
    latest = max((row["observed_at"] or row["retrieved_at"] for row in rows), default=None)
    return ApiResponse(
        data=data,
        pagination=PaginationMetadata(
            page=page,
            page_size=page_size,
            total=count,
            has_more=page * page_size < count,
        ),
        meta=SourceMetadata(
            source="mixed_road_condition_sources" if rows else "no_available_road_condition_data",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=latest,
            freshness="unavailable" if not rows else min(
                (item.freshness for item in data),
                key=("unavailable", "stale", "cached", "recently_refreshed", "live").index,
            ),
            is_cached=bool(rows),
            attribution="Source and verification status are provided per result.",
        ),
    )


@router.get("/providers", response_model=ApiResponse[list[ProviderMetadataOut]])
def list_providers(db: Session = Depends(get_db)) -> ApiResponse[list[ProviderMetadataOut]]:
    rows = db.execute(
        text(
            "SELECT provider_key, provider_type, enabled, last_success_at, "
            "last_error_at, last_error_code, updated_at "
            "FROM provider_metadata ORDER BY provider_type, provider_key"
        )
    ).mappings()
    return ApiResponse(
        data=[ProviderMetadataOut(**row) for row in rows],
        meta=SourceMetadata(
            source="provider_registry",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=False,
        ),
    )
