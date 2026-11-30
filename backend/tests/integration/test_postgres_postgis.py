import os
import uuid
from datetime import timedelta
import pytest
from sqlalchemy import create_engine, func, select, text
from sqlalchemy.orm import sessionmaker

from app.core.config import settings
from app.db.base import Base
from app.models.guest_session import GuestDeviceSession, GuestSessionToken
from app.models.hazard import HazardReport
from app.repositories.hazard_repository import HazardRepository
from app.models.saved_place import SavedPlace
from app.models.user_preferences import UserTravelPreferences
from app.models.utils import utc_now
from app.schemas.routing import RouteGeometryOut, RouteOut
from app.services.route_evidence import route_hazard_evidence_notes

PG_URL = os.getenv("TEST_DATABASE_URL") or os.getenv("DATABASE_URL", "")
IS_POSTGRES = PG_URL.startswith("postgres://") or PG_URL.startswith("postgresql")

@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL/PostGIS connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_postgres_connectivity():
    """Verifies live PostgreSQL connection and version."""
    engine = create_engine(PG_URL)
    with engine.connect() as conn:
        res = conn.execute(text("SELECT 1")).scalar()
        assert res == 1

@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL/PostGIS connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_postgis_extension_available():
    """Verifies PostGIS extension is active on live PostgreSQL database."""
    engine = create_engine(PG_URL)
    with engine.connect() as conn:
        version = conn.execute(text("SELECT PostGIS_Full_Version()")).scalar()
        assert version is not None
        assert "POSTGIS" in str(version).upper()

@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL/PostGIS connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_postgis_spatial_radius_query():
    """Verifies PostGIS ST_DWithin and ST_MakePoint spatial query performance."""
    engine = create_engine(PG_URL)
    TestingSession = sessionmaker(bind=engine)
    db = TestingSession()

    try:
        now = utc_now()
        now_ms = int(now.timestamp() * 1000)
        report_id = f"HAZ-PG-{uuid.uuid4().hex[:6].upper()}"

        # Insert test report at Connaught Place, New Delhi (28.6139, 77.2090)
        report = HazardReport(
            report_id=report_id,
            client_report_id=f"LOC-PG-{uuid.uuid4().hex[:6]}",
            hazard_type="pothole",
            description="Integration test hazard at CP",
            latitude=28.6139,
            longitude=77.2090,
            geom=func.ST_GeogFromText("SRID=4326;POINT(77.2090 28.6139)"),
            location_name="Connaught Place, New Delhi",
            status="ACTIVE",
            created_at_millis=now_ms,
            created_at=now,
            updated_at=now,
        )
        db.add(report)
        db.commit()

        # Execute PostGIS ST_DWithin query within 5000 meters (5 km)
        cp_point = func.ST_GeogFromText("SRID=4326;POINT(77.2090 28.6139)")
        stmt = (
            select(HazardReport)
            .where(
                HazardReport.status == "ACTIVE",
                func.ST_DWithin(HazardReport.geom, cp_point, 5000.0),
            )
            .order_by(func.ST_Distance(HazardReport.geom, cp_point))
        )
        hazards = list(db.execute(stmt).scalars().all())
        found_ids = [h.report_id for h in hazards]
        assert report_id in found_ids

        nearby = HazardRepository.get_nearby_hazards(db, lat=28.6139, lon=77.2090, radius_km=5.0)
        assert report_id in {item.report_id for item in nearby}

        route_matches = HazardRepository.get_hazards_near_polyline(
            db,
            polyline_points=[(28.6100, 77.2050), (28.6139, 77.2090), (28.6200, 77.2200)],
            threshold_km=1.0,
        )
        assert report_id in {item.report_id for item in route_matches}

    finally:
        db.query(HazardReport).filter(HazardReport.report_id.like("HAZ-PG-%")).delete(synchronize_session=False)
        db.commit()
        db.close()

@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL/PostGIS connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_guest_session_persistence_and_cascade_delete():
    """Verifies guest session creation and cascade deletion on PostgreSQL."""
    engine = create_engine(PG_URL)
    TestingSession = sessionmaker(bind=engine)
    db = TestingSession()

    try:
        now = utc_now()
        inst_id = f"inst_pg_test_{uuid.uuid4().hex[:8]}"

        session = GuestDeviceSession(
            installation_id=inst_id,
            recovery_secret_hash="0123456789abcdef" * 4,
            is_revoked=False,
            created_at=now,
            updated_at=now,
            last_active_at=now,
            expires_at=now + timedelta(days=365),
        )
        db.add(session)
        db.flush()

        token = GuestSessionToken(
            session_id=session.id,
            token_hash="abcdef0123456789" * 4,
            is_active=True,
            created_at=now,
            expires_at=now + timedelta(days=365),
        )
        db.add(token)

        place = SavedPlace(
            session_id=session.id,
            destination_id="dest_taj_mahal",
            user_note="Postgres test note",
            created_at=now,
            updated_at=now,
        )
        db.add(place)
        db.commit()

        # Verify session records exist
        saved_count = db.query(SavedPlace).filter_by(session_id=session.id).count()
        assert saved_count == 1

        # Delete session -> test cascade delete
        db.delete(session)
        db.commit()

        saved_after = db.query(SavedPlace).filter_by(session_id=session.id).count()
        assert saved_after == 0

    finally:
        db.close()


@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL/PostGIS connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_route_evidence_matches_live_and_excludes_expired_reports():
    """Matches verified reports to the actual route LineString and filters expired reports."""
    engine = create_engine(PG_URL)
    TestingSession = sessionmaker(bind=engine)
    db = TestingSession()
    live_id, expired_id, stale_id = uuid.uuid4(), uuid.uuid4(), uuid.uuid4()
    now = utc_now()
    try:
        insert = text(
            "INSERT INTO hazard_reports "
            "(id, hazard_type, description, location, status, source, submitted_at, expires_at, updated_at) "
            "VALUES (:id, 'pothole', 'route evidence integration test', "
            "ST_GeogFromText(:point), :status, 'community', :submitted_at, :expires_at, :updated_at)"
        )
        db.execute(insert, {
            "id": live_id,
            "point": "SRID=4326;POINT(77.2090 28.6139)",
            "status": "verified",
            "submitted_at": now,
            "expires_at": now + timedelta(hours=1),
            "updated_at": now,
        })
        db.execute(insert, {
            "id": expired_id,
            "point": "SRID=4326;POINT(77.2090 28.6139)",
            "status": "pending_review",
            "submitted_at": now - timedelta(days=2),
            "expires_at": now - timedelta(days=1),
            "updated_at": now - timedelta(days=2),
        })
        db.execute(insert, {
            "id": stale_id,
            "point": "SRID=4326;POINT(77.2090 28.6139)",
            "status": "verified",
            "submitted_at": now - timedelta(days=2),
            "expires_at": None,
            "updated_at": now - timedelta(days=2),
        })
        db.commit()

        route = RouteOut(
            distance_meters=1500,
            duration_seconds=300,
            geometry=RouteGeometryOut(
                type="LineString",
                coordinates=[(77.2000, 28.6100), (77.2200, 28.6200)],
            ),
            steps=[],
        )
        notes = route_hazard_evidence_notes(db, [route], corridor_meters=500)
        assert len(notes) == 1
        assert "1 fresh platform-verified and 0 fresh unverified/pending" in notes[0]
        assert "not official road-authority confirmation" in notes[0]
    finally:
        db.execute(
            text("DELETE FROM hazard_reports WHERE id IN (:live_id, :expired_id, :stale_id)"),
            {"live_id": live_id, "expired_id": expired_id, "stale_id": stale_id},
        )
        db.commit()
        db.close()


@pytest.mark.skipif(not IS_POSTGRES, reason="Requires live PostgreSQL connection string in TEST_DATABASE_URL or DATABASE_URL")
def test_provider_route_cache_upsert_and_expiry():
    """Verifies atomic cache replacement and TTL filtering on PostgreSQL."""
    from app.repositories.provider_cache_repository import ProviderCacheRepository

    engine = create_engine(PG_URL)
    TestingSession = sessionmaker(bind=engine)
    db = TestingSession()
    cache_key = f"valhalla-test-{uuid.uuid4().hex}"
    try:
        ProviderCacheRepository.set_cached_payload(
            db, cache_key, "Valhalla", "route", {"graph_version": "g1", "routes": [1]}, ttl_seconds=60
        )
        assert ProviderCacheRepository.get_cached_payload(db, cache_key) == {
            "graph_version": "g1", "routes": [1]
        }

        # A second write to the same unique key must update, not raise a race/duplicate-key error.
        ProviderCacheRepository.set_cached_payload(
            db, cache_key, "Valhalla", "route", {"graph_version": "g2", "routes": [2]}, ttl_seconds=60
        )
        assert ProviderCacheRepository.get_cached_payload(db, cache_key) == {
            "graph_version": "g2", "routes": [2]
        }

        db.execute(
            text("UPDATE provider_cache_entries SET expires_at = NOW() - INTERVAL '1 second' WHERE cache_key = :key"),
            {"key": cache_key},
        )
        db.commit()
        assert ProviderCacheRepository.get_cached_payload(db, cache_key) is None
    finally:
        db.execute(text("DELETE FROM provider_cache_entries WHERE cache_key = :key"), {"key": cache_key})
        db.commit()
        db.close()
