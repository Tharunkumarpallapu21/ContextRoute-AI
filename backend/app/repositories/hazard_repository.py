import math
import uuid
from uuid import UUID
from typing import List, Optional
from sqlalchemy import func, select, update
from sqlalchemy.orm import Session

from app.core.exceptions import ForbiddenError, NotFoundError
from app.models.hazard import HazardReport, HazardStatusHistory
from app.models.utils import utc_now

def haversine_km(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    """Computes Haversine distance in kilometers between two coordinates."""
    r = 6371.0  # Earth's radius in km
    phi1, phi2 = math.radians(lat1), math.radians(lat2)
    delta_phi = math.radians(lat2 - lat1)
    delta_lambda = math.radians(lon2 - lon1)
    a = math.sin(delta_phi / 2.0) ** 2 + math.cos(phi1) * math.cos(phi2) * math.sin(delta_lambda / 2.0) ** 2
    return r * 2.0 * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))


class HazardRepository:
    @staticmethod
    def get_by_client_report_id(db: Session, client_report_id: str) -> Optional[HazardReport]:
        stmt = select(HazardReport).where(HazardReport.client_report_id == client_report_id)
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def get_by_report_id(db: Session, report_id: str) -> Optional[HazardReport]:
        stmt = select(HazardReport).where(HazardReport.report_id == report_id)
        return db.execute(stmt).scalar_one_or_none()

    @staticmethod
    def create_report(
        db: Session,
        session_id: Optional[UUID],
        report_id: str,
        client_report_id: str,
        hazard_type: str,
        description: str,
        latitude: float,
        longitude: float,
        location_name: str,
        photo_path: Optional[str],
        created_at_millis: int,
    ) -> tuple[HazardReport, bool]:
        existing = HazardRepository.get_by_client_report_id(db, client_report_id)
        if existing:
            return existing, False

        now = utc_now()
        # Set PostGIS geography point if supported on database engine
        is_postgres = db.bind is not None and "postgresql" in db.bind.dialect.name
        geom_val = func.ST_GeogFromText(f"SRID=4326;POINT({longitude} {latitude})") if is_postgres else None

        report = HazardReport(
            report_id=report_id,
            client_report_id=client_report_id,
            session_id=session_id,
            hazard_type=hazard_type,
            description=description,
            latitude=latitude,
            longitude=longitude,
            geom=geom_val,
            location_name=location_name,
            photo_path=photo_path,
            status="ACTIVE",
            sync_status_label="Community-reported",
            created_at_millis=created_at_millis,
            created_at=now,
            updated_at=now,
        )
        db.add(report)
        db.commit()
        db.refresh(report)
        return report, True

    @staticmethod
    def get_nearby_hazards(
        db: Session, lat: float, lon: float, radius_km: float = 5.0, limit: int = 50
    ) -> List[HazardReport]:
        capped_radius = min(radius_km, 50.0)
        is_postgres = db.bind is not None and "postgresql" in db.bind.dialect.name

        if is_postgres:
            distance_meters = capped_radius * 1000.0
            point = func.ST_GeogFromText(f"SRID=4326;POINT({lon} {lat})")
            stmt = (
                select(HazardReport)
                .where(
                    HazardReport.status == "ACTIVE",
                    func.ST_DWithin(HazardReport.geom, point, distance_meters),
                )
                .order_by(func.ST_Distance(HazardReport.geom, point))
                .limit(limit)
            )
            return list(db.execute(stmt).scalars().all())
        else:
            # Bounding box & Haversine fallback for SQLite unit testing
            lat_delta = capped_radius / 111.0
            lon_delta = capped_radius / (111.0 * max(0.1, math.cos(math.radians(lat))))
            stmt = select(HazardReport).where(
                HazardReport.status == "ACTIVE",
                HazardReport.latitude >= (lat - lat_delta),
                HazardReport.latitude <= (lat + lat_delta),
                HazardReport.longitude >= (lon - lon_delta),
                HazardReport.longitude <= (lon + lon_delta),
            )
            candidates = list(db.execute(stmt).scalars().all())
            filtered = [
                h for h in candidates if haversine_km(lat, lon, h.latitude, h.longitude) <= capped_radius
            ]
            filtered.sort(key=lambda h: haversine_km(lat, lon, h.latitude, h.longitude))
            return filtered[:limit]

    @staticmethod
    def get_hazards_near_polyline(
        db: Session, polyline_points: List[tuple[float, float]], threshold_km: float = 2.0
    ) -> List[HazardReport]:
        if not polyline_points:
            return []

        is_postgres = db.bind is not None and "postgresql" in db.bind.dialect.name
        if is_postgres and len(polyline_points) >= 2:
            # Match hazard points to the actual route LineString in metres.
            # Geography input uses explicit SRID 4326 (lon, lat) ordering.
            coordinates = ", ".join(f"{lon:.7f} {lat:.7f}" for lat, lon in polyline_points)
            route_line = func.ST_GeogFromText(f"SRID=4326;LINESTRING({coordinates})")
            stmt = (
                select(HazardReport)
                .where(
                    HazardReport.status == "ACTIVE",
                    func.ST_DWithin(HazardReport.geom, route_line, threshold_km * 1000.0),
                )
                .order_by(func.ST_Distance(HazardReport.geom, route_line))
            )
            return list(db.execute(stmt).scalars().all())

        # SQLite test fallback: bounding box followed by Haversine distance.
        min_lat = min(p[0] for p in polyline_points) - (threshold_km / 111.0)
        max_lat = max(p[0] for p in polyline_points) + (threshold_km / 111.0)
        min_lon = min(p[1] for p in polyline_points) - (threshold_km / 111.0)
        max_lon = max(p[1] for p in polyline_points) + (threshold_km / 111.0)

        stmt = select(HazardReport).where(
            HazardReport.status == "ACTIVE",
            HazardReport.latitude >= min_lat,
            HazardReport.latitude <= max_lat,
            HazardReport.longitude >= min_lon,
            HazardReport.longitude <= max_lon,
        )
        candidates = list(db.execute(stmt).scalars().all())

        # Subsample polyline points for fast distance checking
        sample_step = max(1, len(polyline_points) // 40)
        sampled_points = polyline_points[::sample_step]
        if polyline_points[-1] not in sampled_points:
            sampled_points.append(polyline_points[-1])

        matched = []
        for hazard in candidates:
            for pt in sampled_points:
                if haversine_km(pt[0], pt[1], hazard.latitude, hazard.longitude) <= threshold_km:
                    matched.append(hazard)
                    break
        return matched

    @staticmethod
    def update_status(
        db: Session, report_id: str, new_status: str, session_id: UUID, reason: Optional[str] = None
    ) -> HazardReport:
        report = HazardRepository.get_by_report_id(db, report_id)
        if not report:
            raise NotFoundError(f"Hazard report '{report_id}' not found.")

        if report.session_id != session_id:
            raise ForbiddenError("Only the original guest session that submitted this report can modify its status.")

        now = utc_now()
        now_millis = int(now.timestamp() * 1000)

        history_entry = HazardStatusHistory(
            hazard_id=report.id,
            changed_by_session_id=session_id,
            previous_status=report.status,
            new_status=new_status,
            reason=reason or f"Status set to {new_status} by owning guest session",
            changed_at=now,
        )
        db.add(history_entry)

        report.status = new_status
        report.updated_at = now
        if new_status in ("RESOLVED", "DISMISSED"):
            report.resolved_at_millis = now_millis

        db.commit()
        db.refresh(report)
        return report
