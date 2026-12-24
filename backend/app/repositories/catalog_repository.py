import math
from typing import List, Optional
from sqlalchemy import func, select, or_, literal, union_all
from sqlalchemy.orm import Session

from app.models.catalog import Destination, EmergencyFacility, NearbyPlace
from app.models.utils import utc_now

class CatalogRepository:
    @staticmethod
    def get_destinations(
        db: Session,
        category_id: Optional[str] = None,
        featured: Optional[bool] = None,
        query: Optional[str] = None,
        limit: int = 20,
        offset: int = 0,
    ) -> tuple[List[Destination], int]:
        stmt = select(Destination)
        count_stmt = select(func.count(Destination.id))

        if category_id:
            # Matches primary category_id or JSON list additional_categories
            cond = or_(
                Destination.category_id == category_id,
                Destination.additional_categories.contains([category_id]),
            )
            stmt = stmt.where(cond)
            count_stmt = count_stmt.where(cond)

        if featured is not None:
            stmt = stmt.where(Destination.is_featured == featured)
            count_stmt = count_stmt.where(Destination.is_featured == featured)

        if query and query.strip():
            q = f"%{query.strip().lower()}%"
            cond = or_(
                func.lower(Destination.destination_name).like(q),
                func.lower(Destination.city).like(q),
                func.lower(Destination.state).like(q),
                func.lower(Destination.description).like(q),
            )
            stmt = stmt.where(cond)
            count_stmt = count_stmt.where(cond)

        total = db.execute(count_stmt).scalar() or 0
        stmt = stmt.order_by(Destination.destination_name.asc()).offset(offset).limit(limit)
        items = list(db.execute(stmt).scalars().all())
        return items, total

    @staticmethod
    def match_destination_ids(db: Session, titles: List[str]) -> dict[str, str]:
        # Each branch keeps the original broad catalog matching and first-name ordering.
        branches = []
        for title in dict.fromkeys(titles):
            q = f"%{title.strip().lower()}%"
            match = (
                select(Destination.destination_id)
                .where(or_(
                    func.lower(Destination.destination_name).like(q),
                    func.lower(Destination.city).like(q),
                    func.lower(Destination.state).like(q),
                    func.lower(Destination.description).like(q),
                ))
                .order_by(Destination.destination_name.asc(), Destination.destination_id.asc())
                .limit(1).subquery()
            )
            branches.append(select(literal(title).label("title"), match.c.destination_id))
        if not branches:
            return {}
        stmt = branches[0] if len(branches) == 1 else union_all(*branches)
        return {row.title: row.destination_id for row in db.execute(stmt)}

    @staticmethod
    def get_destination_by_id(db: Session, destination_id: str) -> Optional[Destination]:
        stmt = select(Destination).where(Destination.destination_id == destination_id)
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def get_nearby_places(
        db: Session,
        lat: float,
        lon: float,
        category: Optional[str] = None,
        radius_km: float = 25.0,
        limit: int = 20,
        offset: int = 0,
    ) -> tuple[List[NearbyPlace], int]:
        capped_radius = min(radius_km, 50.0)
        stmt = select(NearbyPlace)
        count_stmt = select(func.count(NearbyPlace.id))

        if category and category.upper() != "ALL":
            stmt = stmt.where(NearbyPlace.category == category.upper())
            count_stmt = count_stmt.where(NearbyPlace.category == category.upper())

        is_postgres = db.bind is not None and "postgresql" in db.bind.dialect.name
        if is_postgres:
            distance_meters = capped_radius * 1000.0
            point = func.ST_MakePoint(lon, lat)
            spatial_cond = func.ST_DWithin(NearbyPlace.geom, point, distance_meters)
            stmt = stmt.where(spatial_cond).order_by(func.ST_Distance(NearbyPlace.geom, point))
            count_stmt = count_stmt.where(spatial_cond)

            total = db.execute(count_stmt).scalar() or 0
            items = list(db.execute(stmt.offset(offset).limit(limit)).scalars().all())
            return items, total
        else:
            # Haversine bounding box fallback for SQLite unit tests
            lat_delta = capped_radius / 111.0
            lon_delta = capped_radius / (111.0 * max(0.1, math.cos(math.radians(lat))))
            stmt = stmt.where(
                NearbyPlace.latitude >= (lat - lat_delta),
                NearbyPlace.latitude <= (lat + lat_delta),
                NearbyPlace.longitude >= (lon - lon_delta),
                NearbyPlace.longitude <= (lon + lon_delta),
            )
            all_candidates = list(db.execute(stmt).scalars().all())
            r = 6371.0
            filtered = []
            for p in all_candidates:
                d_lat, d_lon = math.radians(p.latitude - lat), math.radians(p.longitude - lon)
                a = math.sin(d_lat/2)**2 + math.cos(math.radians(lat))*math.cos(math.radians(p.latitude))*math.sin(d_lon/2)**2
                dist = r * 2 * math.atan2(math.sqrt(a), math.sqrt(1 - a))
                if dist <= capped_radius:
                    filtered.append((dist, p))
            filtered.sort(key=lambda x: x[0])
            total = len(filtered)
            items = [x[1] for x in filtered[offset:offset+limit]]
            return items, total

    @staticmethod
    def get_emergency_facilities(
        db: Session,
        city: Optional[str] = None,
        facility_type: Optional[str] = None,
        limit: int = 20,
        offset: int = 0,
    ) -> tuple[List[EmergencyFacility], int]:
        stmt = select(EmergencyFacility)
        count_stmt = select(func.count(EmergencyFacility.id))

        if city and city.strip():
            c = city.strip().lower()
            stmt = stmt.where(func.lower(EmergencyFacility.city) == c)
            count_stmt = count_stmt.where(func.lower(EmergencyFacility.city) == c)

        if facility_type and facility_type.strip():
            t = facility_type.strip().upper()
            stmt = stmt.where(EmergencyFacility.type == t)
            count_stmt = count_stmt.where(EmergencyFacility.type == t)

        total = db.execute(count_stmt).scalar() or 0
        stmt = stmt.order_by(EmergencyFacility.name.asc()).offset(offset).limit(limit)
        items = list(db.execute(stmt).scalars().all())
        return items, total
