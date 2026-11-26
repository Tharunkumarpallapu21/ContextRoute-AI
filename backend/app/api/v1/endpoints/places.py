from datetime import datetime, timezone
from collections.abc import Sequence
from typing import Any
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, Query
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.api.dependencies import get_db
from app.core.config import settings
from app.schemas.common import ApiResponse, PagedResponse, PaginationMetadata, SourceMetadata
from app.schemas.geo import Coordinates
from app.schemas.places import PlaceCategoryOut, PlaceOut
from app.services.freshness import freshness_for

router = APIRouter(prefix="/places", tags=["places"])

PLACE_SELECT = """
    SELECT p.id, p.name, p.description, p.address,
           p.properties->>'image_url' AS image_url,
           p.properties->>'verification_status' AS verification_status,
           p.source, COALESCE(p.source_updated_at, p.imported_at) AS last_updated_at,
           ST_Y(p.location::geometry) AS latitude,
           ST_X(p.location::geometry) AS longitude,
           c.id AS category_id, c.slug AS category_slug, c.name AS category_name,
           c.parent_id AS category_parent_id, c.icon_key AS category_icon_key,
           c.sort_order AS category_sort_order
    FROM places p
    LEFT JOIN place_categories c ON c.id = p.category_id
"""


def _place_out(row: Any) -> PlaceOut:
    category = None
    if row["category_id"] is not None:
        category = PlaceCategoryOut(
            id=row["category_id"],
            slug=row["category_slug"],
            name=row["category_name"],
            parent_id=row["category_parent_id"],
            icon_key=row["category_icon_key"],
            sort_order=row["category_sort_order"],
        )
    return PlaceOut(
        id=row["id"],
        name=row["name"],
        description=row["description"],
        category=category,
        coordinates=Coordinates(latitude=row["latitude"], longitude=row["longitude"]),
        address=row["address"] or {},
        image_url=row["image_url"],
        source=row["source"],
        last_updated_at=row["last_updated_at"],
        verification_status=row["verification_status"],
        distance_meters=row.get("distance_meters"),
    )


def _page(
    rows: Sequence[Any],
    total: int,
    page: int,
    page_size: int,
) -> PagedResponse[PlaceOut]:
    oldest_update = min((row["last_updated_at"] for row in rows), default=None)
    return PagedResponse[PlaceOut](
        data=[_place_out(row) for row in rows],
        pagination=PaginationMetadata(
            page=page,
            page_size=page_size,
            total=total,
            has_more=page * page_size < total,
        ),
        meta=SourceMetadata(
            source="place_catalog",
            retrieved_at=datetime.now(timezone.utc),
            observed_at=oldest_update,
            freshness=freshness_for(
                oldest_update,
                None,
                settings.provider_stale_after_seconds,
            ),
            is_cached=True,
            attribution="Place source is provided per result.",
        ),
    )


@router.get("/categories", response_model=ApiResponse[list[PlaceCategoryOut]], summary="List active place categories")
def list_categories(db: Session = Depends(get_db)) -> ApiResponse[list[PlaceCategoryOut]]:
    rows = db.execute(
        text(
            "SELECT id, slug, name, parent_id, icon_key, sort_order "
            "FROM place_categories WHERE is_active = TRUE ORDER BY sort_order, name"
        )
    ).mappings()
    return ApiResponse(
        data=[PlaceCategoryOut(**row) for row in rows],
        meta=SourceMetadata(
            source="place_category_catalog",
            retrieved_at=datetime.now(timezone.utc),
            freshness="recently_refreshed",
            is_cached=True,
        ),
    )


@router.get("/search", response_model=PagedResponse[PlaceOut], summary="Search places by name")
def search_places(
    q: str = Query(min_length=2, max_length=120),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> PagedResponse[PlaceOut]:
    params = {"pattern": f"%{q.strip()}%", "limit": page_size, "offset": (page - 1) * page_size}
    total = db.execute(
        text(
            "SELECT count(*) FROM places p WHERE p.is_active = TRUE "
            "AND p.name ILIKE :pattern"
        ),
        params,
    ).scalar_one()
    rows = db.execute(
        text(
            PLACE_SELECT
            + " WHERE p.is_active = TRUE AND p.name ILIKE :pattern "
            "ORDER BY p.name, p.id LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    return _page(rows, total, page, page_size)


@router.get("/nearby", response_model=PagedResponse[PlaceOut], summary="Find nearby places with PostGIS")
def nearby_places(
    latitude: float = Query(ge=-90, le=90),
    longitude: float = Query(ge=-180, le=180),
    radius_m: int = Query(default=5_000, ge=1),
    category: str | None = Query(default=None, max_length=80),
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> PagedResponse[PlaceOut]:
    if radius_m > settings.max_nearby_radius_m:
        raise HTTPException(status_code=422, detail=f"radius_m must not exceed {settings.max_nearby_radius_m}.")
    params: dict[str, Any] = {
        "latitude": latitude,
        "longitude": longitude,
        "radius_m": radius_m,
        "limit": page_size,
        "offset": (page - 1) * page_size,
    }
    where_parts = [
        "p.is_active = TRUE",
        "ST_DWithin(p.location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography, :radius_m)",
    ]
    if category is not None:
        params["category"] = category
        where_parts.append("c.slug = :category")
    filters = " AND ".join(where_parts)
    total = db.execute(
        text(
            "SELECT count(*) FROM places p LEFT JOIN place_categories c ON c.id = p.category_id "
            f"WHERE {filters}"
        ),
        params,
    ).scalar_one()
    select_with_distance = PLACE_SELECT.replace(
        "FROM places p",
        ", ST_Distance(p.location, ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography) "
        "AS distance_meters FROM places p",
        1,
    )
    rows = db.execute(
        text(
            select_with_distance
            + f" WHERE {filters} "
            "ORDER BY distance_meters, p.name LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    return _page(rows, total, page, page_size)


@router.get("/category/{slug}", response_model=PagedResponse[PlaceOut], summary="List places in a category")
def places_by_category(
    slug: str,
    page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, ge=1, le=100),
    db: Session = Depends(get_db),
) -> PagedResponse[PlaceOut]:
    exists = db.execute(
        text("SELECT EXISTS(SELECT 1 FROM place_categories WHERE slug = :slug AND is_active = TRUE)"),
        {"slug": slug},
    ).scalar_one()
    if not exists:
        raise HTTPException(status_code=404, detail="Place category not found.")
    params = {"slug": slug, "limit": page_size, "offset": (page - 1) * page_size}
    total = db.execute(
        text(
            "SELECT count(*) FROM places p JOIN place_categories c ON c.id = p.category_id "
            "WHERE p.is_active = TRUE AND c.slug = :slug"
        ),
        params,
    ).scalar_one()
    rows = db.execute(
        text(
            PLACE_SELECT
            + " WHERE p.is_active = TRUE AND c.slug = :slug "
            "ORDER BY p.name, p.id LIMIT :limit OFFSET :offset"
        ),
        params,
    ).mappings().all()
    return _page(rows, total, page, page_size)


@router.get("/{place_id}", response_model=ApiResponse[PlaceOut], summary="Retrieve place details")
def get_place(place_id: UUID, db: Session = Depends(get_db)) -> ApiResponse[PlaceOut]:
    row = db.execute(
        text(PLACE_SELECT + " WHERE p.id = :place_id AND p.is_active = TRUE"),
        {"place_id": place_id},
    ).mappings().first()
    if row is None:
        raise HTTPException(status_code=404, detail="Place not found.")
    return ApiResponse(
        data=_place_out(row),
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
        ),
    )
