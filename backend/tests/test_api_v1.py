import asyncio
import hashlib
from datetime import datetime, timedelta, timezone
from uuid import UUID, uuid4

import httpx
import pytest
from fastapi.testclient import TestClient
from pydantic import SecretStr, ValidationError

from app.api.dependencies import get_db
from app.api.v1.endpoints.places import _page
from app.api.v1.endpoints.sync import (
    _sync_hazard,
    _sync_preferences,
    _sync_saved_place,
    _version_matches,
)
from app.core.config import settings
from app.main import app
from app.schemas.hazards import HazardCreate
from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse
from app.schemas.sync import SyncEventIn
from app.services.osrm import RoutingProviderUnavailable, calculate_routes


class FakeResult:
    def __init__(self, *, rows=None, scalar=None):
        self.rows = rows or []
        self.scalar = scalar
        self.rowcount = 0

    def mappings(self):
        return self

    def all(self):
        return self.rows

    def first(self):
        return self.rows[0] if self.rows else None

    def one(self):
        return self.rows[0]

    def scalar_one(self):
        return self.scalar

    def scalar_one_or_none(self):
        return self.scalar


class PlaceQuerySession:
    def __init__(self):
        self.statements = []

    def execute(self, statement, params=None):
        sql = str(statement)
        self.statements.append((sql, params or {}))
        if "SELECT count(*)" in sql:
            return FakeResult(scalar=1)
        return FakeResult(
            rows=[
                {
                    "id": uuid4(),
                    "name": "Community Library",
                    "description": None,
                    "address": {"city": "Example"},
                    "image_url": None,
                    "verification_status": None,
                    "source": "osm_import",
                    "last_updated_at": datetime.now(timezone.utc),
                    "latitude": 12.5,
                    "longitude": 77.5,
                    "category_id": None,
                    "category_slug": None,
                    "category_name": None,
                    "category_parent_id": None,
                    "category_icon_key": None,
                    "category_sort_order": None,
                    "distance_meters": 120.0,
                }
            ]
        )


class HazardSession:
    def __init__(self, device_id, token, row):
        self.device_id = device_id
        self.token_hash = hashlib.sha256(token.encode()).hexdigest()
        self.row = row
        self.insert_count = 0
        self.history_writes = 0
        self.statements = []

    def execute(self, statement, params=None):
        sql = str(statement)
        self.statements.append(sql)
        if "SELECT token_hash, token_expires_at FROM device_installations" in sql:
            return FakeResult(
                rows=[
                    {
                        "token_hash": self.token_hash,
                        "token_expires_at": datetime.now(timezone.utc) + timedelta(days=1),
                    }
                ]
            )
        if "UPDATE device_installations SET last_seen_at" in sql:
            return FakeResult()
        if "SELECT count(*) FROM hazard_reports" in sql:
            return FakeResult(scalar=0)
        if "pg_advisory_xact_lock" in sql:
            return FakeResult()
        if "INSERT INTO hazard_reports" in sql:
            self.insert_count += 1
            return FakeResult(rows=[self.row] if self.insert_count == 1 else [])
        if "SELECT id, hazard_type" in sql and "idempotency_key" in sql:
            return FakeResult(rows=[self.row] if self.insert_count else [])
        if "INSERT INTO hazard_status_history" in sql:
            self.history_writes += 1
            return FakeResult()
        raise AssertionError(f"Unexpected query: {sql}")

    def commit(self):
        pass

    def rollback(self):
        pass


class ConflictingIdempotencySession(HazardSession):
    def __init__(self, device_id, token, row):
        super().__init__(device_id, token, row)
        self.idempotency_lookups = 0

    def execute(self, statement, params=None):
        sql = str(statement)
        if "SELECT id, hazard_type" in sql and "idempotency_key" in sql:
            self.idempotency_lookups += 1
            return FakeResult(
                rows=[self.row] if self.idempotency_lookups > 1 else []
            )
        if "INSERT INTO hazard_reports" in sql:
            return FakeResult()
        return super().execute(statement, params)


class SyncSession:
    def __init__(self, device_id, token):
        self.device_id = device_id
        self.token_hash = hashlib.sha256(token.encode()).hexdigest()
        self.events = {}
        self.preference_writes = 0

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT token_hash, token_expires_at FROM device_installations" in sql:
            return FakeResult(
                rows=[
                    {
                        "token_hash": self.token_hash,
                        "token_expires_at": datetime.now(timezone.utc) + timedelta(days=1),
                    }
                ]
            )
        if "SELECT entity_id, server_version FROM sync_events" in sql:
            event = self.events.get(params["event_id"])
            return FakeResult(rows=[event] if event else [])
        if "SELECT entity_id, server_version, request_hash FROM sync_events" in sql:
            event = self.events.get(params["event_id"])
            return FakeResult(rows=[event] if event else [])
        if "SELECT version FROM user_preferences" in sql:
            return FakeResult(scalar=None)
        if "INSERT INTO user_preferences" in sql:
            self.preference_writes += 1
            return FakeResult()
        if "INSERT INTO sync_events" in sql:
            self.events[params["event_id"]] = {
                "entity_id": params["entity_id"],
                "server_version": params["server_version"],
                "request_hash": params["request_hash"],
            }
            return FakeResult()
        return FakeResult()

    def commit(self):
        pass


class RegistrationSession:
    def __init__(self):
        self.device_id = None
        self.token_hash = None
        self.recovery_token_hash = None

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "INSERT INTO device_installations" in sql:
            if self.device_id is not None:
                return FakeResult()
            self.device_id = params["id"]
            self.token_hash = params["token_hash"]
            self.recovery_token_hash = params["recovery_token_hash"]
            return FakeResult(rows=[{"id": self.device_id}])
        if "SELECT revoked_at FROM device_installations" in sql:
            return FakeResult(rows=[{"revoked_at": None}])
        return FakeResult()

    def commit(self):
        pass


class HazardStatusSession:
    def __init__(self, device_id, current_status):
        self.device_id = device_id
        self.current_status = current_status
        self.history_writes = 0
        self.sync_writes = 0
        self.committed = False

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT status, device_id FROM hazard_reports" in sql:
            return FakeResult(rows=[{"status": self.current_status, "device_id": self.device_id}])
        if "UPDATE hazard_reports SET status" in sql:
            self.current_status = params["status"]
        if "INSERT INTO hazard_status_history" in sql:
            self.history_writes += 1
        if "INSERT INTO sync_events" in sql:
            self.sync_writes += 1
        if "SELECT id, hazard_type" in sql:
            now = datetime.now(timezone.utc)
            return FakeResult(
                rows=[
                    {
                        "id": params["hazard_id"],
                        "hazard_type": "pothole",
                        "description": None,
                        "direction_of_travel": None,
                        "severity_reported": None,
                        "status": self.current_status,
                        "source": "community",
                        "submitted_at": now,
                        "expires_at": None,
                        "updated_at": now,
                        "latitude": 12.5,
                        "longitude": 77.5,
                    }
                ]
            )
        return FakeResult()

    def commit(self):
        self.committed = True


class PreferenceTombstoneSession:
    def __init__(self):
        self.version = None
        self.deleted = False
        self.writes = 0

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT version FROM user_preferences" in sql:
            rows = [{"version": self.version}] if self.version is not None else []
            return FakeResult(rows=rows)
        if "INSERT INTO user_preferences" in sql:
            self.version = params["version"]
            self.deleted = "deleted_at = NOW()" in sql
            self.writes += 1
            return FakeResult()
        raise AssertionError(f"Unexpected query: {sql}")


class SavedPlaceVersionSession:
    def __init__(self, device_id, current_version):
        self.device_id = device_id
        self.current_version = current_version

    def execute(self, statement, params=None):
        sql = str(statement)
        if "SELECT device_id, version FROM saved_places" in sql:
            return FakeResult(
                rows=[
                    {"device_id": self.device_id, "version": self.current_version}
                ]
            )
        raise AssertionError(f"Unexpected query: {sql}")


class SavedPlaceDeleteSession:
    def __init__(self):
        self.insert_params = None

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT device_id, version FROM saved_places" in sql:
            return FakeResult()
        if "INSERT INTO saved_places" in sql and "deleted_at" in sql:
            self.insert_params = params
            return FakeResult(rows=[{"id": params["id"]}])
        raise AssertionError(f"Unexpected query: {sql}")


class HazardSyncRateSession:
    def __init__(self, existing=None, recent_count=20):
        self.existing = existing
        self.recent_count = recent_count
        self.statements = []

    def execute(self, statement, params=None):
        sql = str(statement)
        self.statements.append(sql)
        if "pg_advisory_xact_lock" in sql:
            return FakeResult()
        if "FROM hazard_reports WHERE device_id = :device_id AND idempotency_key" in sql:
            return FakeResult(rows=[self.existing] if self.existing else [])
        if "SELECT count(*) FROM hazard_reports" in sql:
            return FakeResult(scalar=self.recent_count)
        raise AssertionError(f"Unexpected query: {sql}")


class SyncStateSession:
    def __init__(self, device_id, token, saved_places):
        self.token_hash = hashlib.sha256(token.encode()).hexdigest()
        self.recovery_token_hash = None
        self.saved_places = saved_places
        self.statements = []

    def commit(self):
        pass

    def execute(self, statement, params=None):
        sql = str(statement)
        self.statements.append((sql, params or {}))
        if "SELECT token_hash, token_expires_at FROM device_installations" in sql:
            return FakeResult(
                rows=[
                    {
                        "token_hash": self.token_hash,
                        "token_expires_at": datetime.now(timezone.utc) + timedelta(days=1),
                    }
                ]
            )
        if "SELECT preferences, version, updated_at, deleted_at" in sql:
            return FakeResult()
        if "FROM saved_places WHERE device_id" in sql:
            return FakeResult(rows=self.saved_places)
        if "FROM hazard_reports WHERE device_id" in sql:
            return FakeResult()
        return FakeResult()


class DeviceLifecycleSession:
    def __init__(self, device_id, token):
        self.device_id = device_id
        self.token_hash = hashlib.sha256(token.encode()).hexdigest()
        self.token_expires_at = datetime.now(timezone.utc) + timedelta(days=1)
        self.revoked = False
        self.commits = 0

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT token_hash, token_expires_at FROM device_installations" in sql:
            if self.revoked or self.token_expires_at <= datetime.now(timezone.utc):
                return FakeResult()
            return FakeResult(
                rows=[
                    {
                        "token_hash": self.token_hash,
                        "token_expires_at": self.token_expires_at,
                    }
                ]
            )
        if "UPDATE device_installations SET last_seen_at" in sql:
            return FakeResult()
        if "WHERE id = :device_id AND recovery_token_hash = :recovery_token_hash" in sql:
            if (
                self.revoked
                or params["recovery_token_hash"] != self.recovery_token_hash
            ):
                return FakeResult()
            self.token_hash = params["token_hash"]
            self.token_expires_at = datetime.now(timezone.utc) + timedelta(
                days=params["token_lifetime_days"]
            )
            return FakeResult(rows=[{"id": self.device_id}])
        if "UPDATE device_installations SET token_hash" in sql:
            if self.revoked or params["current_hash"] != self.token_hash:
                return FakeResult()
            self.token_hash = params["token_hash"]
            self.token_expires_at = datetime.now(timezone.utc) + timedelta(
                days=params["token_lifetime_days"]
            )
            if params.get("recovery_token_hash") is not None:
                self.recovery_token_hash = params["recovery_token_hash"]
            return FakeResult(rows=[{"id": self.device_id}])
        if "UPDATE device_installations SET revoked_at" in sql:
            self.revoked = True
            self.recovery_token_hash = None
            return FakeResult()
        raise AssertionError(f"Unexpected query: {sql}")

    def commit(self):
        self.commits += 1

    def rollback(self):
        pass


class HazardDetailSession:
    def __init__(self):
        self.statements = []

    def execute(self, statement, params=None):
        sql = str(statement)
        self.statements.append(sql)
        return FakeResult()



@pytest.fixture
def client():
    with TestClient(app) as test_client:
        yield test_client
    app.dependency_overrides.clear()


def test_nearby_places_uses_postgis_and_returns_pagination(client):
    session = PlaceQuerySession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.get(
        "/api/v1/places/nearby",
        params={"latitude": 12.5, "longitude": 77.5, "radius_m": 1000},
    )

    assert response.status_code == 200
    body = response.json()
    assert body["data"][0]["coordinates"] == {"latitude": 12.5, "longitude": 77.5}
    assert body["data"][0]["source"] == "osm_import"
    assert body["pagination"] == {"page": 1, "page_size": 20, "total": 1, "has_more": False}
    spatial_sql = next(sql for sql, _ in session.statements if "ST_Distance" in sql)
    assert "ST_DWithin" in spatial_sql
    assert all("77.5" not in sql for sql, _ in session.statements)


def test_place_page_freshness_reflects_oldest_result():
    now = datetime.now(timezone.utc)
    old_time = now - timedelta(seconds=settings.provider_stale_after_seconds + 60)
    rows = []
    for updated_at in (old_time, now):
        rows.append(
            {
                "id": uuid4(),
                "name": "Example Place",
                "description": None,
                "address": {},
                "image_url": None,
                "verification_status": None,
                "source": "osm_import",
                "last_updated_at": updated_at,
                "latitude": 12.5,
                "longitude": 77.5,
                "category_id": None,
                "category_slug": None,
                "category_name": None,
                "category_parent_id": None,
                "category_icon_key": None,
                "category_sort_order": None,
                "distance_meters": None,
            }
        )

    response = _page(rows, total=2, page=1, page_size=20)

    assert response.meta.observed_at == old_time
    assert response.meta.freshness == "stale"


def test_coordinate_validation_rejects_out_of_range_values(client):
    session = PlaceQuerySession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.get(
        "/api/v1/places/nearby",
        params={"latitude": 91, "longitude": 77.5},
    )

    assert response.status_code == 422
    assert response.json()["error"]["code"] == "validation_error"
    assert "input" not in str(response.json())
    assert not session.statements


def test_route_endpoint_explicitly_reports_unconfigured_osrm(client, monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", None)

    response = client.post(
        "/api/v1/routing/routes",
        json={
            "origin": {"latitude": 12.5, "longitude": 77.5},
            "destination": {"latitude": 12.6, "longitude": 77.6},
        },
    )

    assert response.status_code == 503
    assert response.json()["error"]["message"].startswith("Routing provider is unavailable")


def test_osrm_response_is_mapped_to_static_route_estimate(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")
    response_payload = {
        "code": "Ok",
        "routes": [
            {
                "distance": 1500,
                "duration": 200,
                "geometry": {"type": "LineString", "coordinates": [[77.5, 12.5], [77.6, 12.6]]},
                "legs": [
                    {
                        "steps": [
                            {
                                "distance": 1500,
                                "duration": 200,
                                "name": "Main Road",
                                "maneuver": {"type": "turn", "modifier": "right"},
                            }
                        ]
                    }
                ],
            }
        ],
    }

    async def handler(request):
        assert request.url.host == "routing.example"
        assert request.url.path.startswith("/route/v1/driving/")
        return httpx.Response(200, json=response_payload)

    result = asyncio.run(
        calculate_routes(
            12.5,
            77.5,
            12.6,
            77.6,
            alternatives=False,
            max_alternatives=0,
            transport=httpx.MockTransport(handler),
        )
    )

    assert result.provider == "OSRM"
    assert result.traffic_aware is False
    assert result.routes[0].steps[0].instruction == "Turn right"


def test_osrm_http_failure_is_explicitly_unavailable(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")

    async def handler(_):
        return httpx.Response(503, text="provider internals must not be surfaced")

    with pytest.raises(RoutingProviderUnavailable):
        asyncio.run(
            calculate_routes(
                12.5,
                77.5,
                12.6,
                77.6,
                alternatives=False,
                max_alternatives=0,
                transport=httpx.MockTransport(handler),
            )
        )


def test_route_endpoint_returns_standard_response_envelope(client, monkeypatch):
    result = RouteResponse(
        routes=[
            RouteOut(
                distance_meters=1000,
                duration_seconds=120,
                geometry=RouteGeometryOut(
                    type="LineString",
                    coordinates=[(77.5, 12.5), (77.6, 12.6)],
                ),
                steps=[],
            )
        ],
        provider="OSRM",
    )

    async def fake_calculate_routes(**_):
        return result

    monkeypatch.setattr(
        "app.api.v1.endpoints.routing.calculate_routes",
        fake_calculate_routes,
    )
    response = client.post(
        "/api/v1/routing/routes",
        json={
            "origin": {"latitude": 12.5, "longitude": 77.5},
            "destination": {"latitude": 12.6, "longitude": 77.6},
        },
    )

    assert response.status_code == 200
    assert response.json()["data"]["provider"] == "OSRM"
    assert response.json()["meta"]["freshness"] == "recently_refreshed"


def test_admin_hazard_status_route_fails_closed_when_admin_token_missing(client, monkeypatch):
    monkeypatch.setattr(settings, "admin_api_token", None)
    session = PlaceQuerySession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.patch(
        f"/api/v1/hazards/{uuid4()}/status",
        json={"status": "verified"},
    )

    assert response.status_code == 503
    assert not session.statements


def test_admin_hazard_transition_is_audited_and_queued_for_sync(client, monkeypatch):
    monkeypatch.setattr(settings, "admin_api_token", SecretStr("admin-test-token"))
    device_id = uuid4()
    session = HazardStatusSession(device_id, "pending_review")
    app.dependency_overrides[get_db] = lambda: session

    response = client.patch(
        f"/api/v1/hazards/{uuid4()}/status",
        headers={"X-Admin-Token": "admin-test-token"},
        json={"status": "verified", "reason": "Confirmed by moderation"},
    )

    assert response.status_code == 200
    assert response.json()["data"]["status"] == "verified"
    assert session.history_writes == 1
    assert session.sync_writes == 1
    assert session.committed


def test_hazard_status_transition_rejects_terminal_state_changes(client, monkeypatch):
    monkeypatch.setattr(settings, "admin_api_token", SecretStr("admin-test-token"))
    session = HazardStatusSession(uuid4(), "rejected")
    app.dependency_overrides[get_db] = lambda: session

    response = client.patch(
        f"/api/v1/hazards/{uuid4()}/status",
        headers={"X-Admin-Token": "admin-test-token"},
        json={"status": "verified"},
    )

    assert response.status_code == 409
    assert session.history_writes == 0
    assert session.sync_writes == 0
    assert not session.committed


def test_schema_and_route_list_are_available(client):
    response = client.get("/openapi.json")

    assert response.status_code == 200
    paths = response.json()["paths"]
    assert "/api/v1/health/live" in paths
    assert "/api/v1/places/nearby" in paths
    assert "/api/v1/sync" in paths


def test_hazard_submission_is_idempotent_and_records_initial_review(client):
    device_id = uuid4()
    hazard_id = uuid4()
    token = "random-guest-token-from-install-registration"
    now = datetime.now(timezone.utc)
    row = {
        "id": hazard_id,
        "hazard_type": "pothole",
        "description": "Large pothole",
        "direction_of_travel": None,
        "severity_reported": "high",
        "status": "pending_review",
        "source": "community",
        "submitted_at": now,
        "expires_at": None,
        "updated_at": now,
        "latitude": 12.5,
        "longitude": 77.5,
    }
    session = HazardSession(device_id, token, row)
    app.dependency_overrides[get_db] = lambda: session
    headers = {
        "Authorization": f"Bearer {token}",
        "X-Device-ID": str(device_id),
        "Idempotency-Key": str(uuid4()),
    }
    body = {
        "hazard_type": "pothole",
        "coordinates": {"latitude": 12.5, "longitude": 77.5},
        "description": "Large pothole",
        "severity": "high",
    }

    first = client.post("/api/v1/hazards", headers=headers, json=body)
    second = client.post("/api/v1/hazards", headers=headers, json=body)

    assert first.status_code == 201
    assert second.status_code == 200
    assert first.json()["data"]["id"] == second.json()["data"]["id"] == str(hazard_id)
    assert first.json()["data"]["status"] == "pending_review"
    assert session.history_writes == 1
    lock_index = next(i for i, sql in enumerate(session.statements) if "pg_advisory_xact_lock" in sql)
    count_index = next(i for i, sql in enumerate(session.statements) if "SELECT count(*) FROM hazard_reports" in sql)
    assert lock_index < count_index


def test_hazard_idempotency_key_cannot_be_reused_for_different_payload(client):
    device_id = uuid4()
    now = datetime.now(timezone.utc)
    row = {
        "id": uuid4(),
        "hazard_type": "pothole",
        "description": "Original description",
        "direction_of_travel": None,
        "severity_reported": None,
        "status": "pending_review",
        "source": "community",
        "submitted_at": now,
        "expires_at": None,
        "updated_at": now,
        "latitude": 12.5,
        "longitude": 77.5,
    }
    token = "random-guest-token-from-install-registration"
    session = HazardSession(device_id, token, row)
    session.insert_count = 1
    app.dependency_overrides[get_db] = lambda: session
    response = client.post(
        "/api/v1/hazards",
        headers={
            "Authorization": f"Bearer {token}",
            "X-Device-ID": str(device_id),
            "Idempotency-Key": str(uuid4()),
        },
        json={
            "hazard_type": "pothole",
            "coordinates": {"latitude": 12.5, "longitude": 77.5},
            "description": "Different description",
        },
    )

    assert response.status_code == 409
    assert "different report" in response.json()["error"]["message"]


def test_concurrent_hazard_idempotency_collision_checks_payload(client):
    device_id = uuid4()
    now = datetime.now(timezone.utc)
    row = {
        "id": uuid4(),
        "hazard_type": "pothole",
        "description": "Original description",
        "direction_of_travel": None,
        "severity_reported": None,
        "status": "pending_review",
        "source": "community",
        "submitted_at": now,
        "expires_at": None,
        "updated_at": now,
        "latitude": 12.5,
        "longitude": 77.5,
    }
    token = "random-guest-token-from-install-registration"
    session = ConflictingIdempotencySession(device_id, token, row)
    app.dependency_overrides[get_db] = lambda: session
    response = client.post(
        "/api/v1/hazards",
        headers={
            "Authorization": f"Bearer {token}",
            "X-Device-ID": str(device_id),
            "Idempotency-Key": str(uuid4()),
        },
        json={
            "hazard_type": "pothole",
            "coordinates": {"latitude": 12.5, "longitude": 77.5},
            "description": "Different description",
        },
    )

    assert response.status_code == 409


def test_hazard_details_hide_expired_reports(client):
    session = HazardDetailSession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.get(f"/api/v1/hazards/{uuid4()}")

    assert response.status_code == 404
    assert "expires_at IS NULL OR expires_at > NOW()" in session.statements[0]


def test_guest_sync_replays_are_idempotent(client):
    device_id = uuid4()
    event_id = uuid4()
    token = "random-guest-token-from-install-registration"
    session = SyncSession(device_id, token)
    app.dependency_overrides[get_db] = lambda: session
    headers = {"Authorization": f"Bearer {token}", "X-Device-ID": str(device_id)}
    body = {
        "events": [
            {
                "event_id": str(event_id),
                "entity_type": "preferences",
                "operation": "upsert",
                "client_version": 0,
                "payload": {"preferences": {"avoid_tolls": True}},
            }
        ]
    }

    first = client.post("/api/v1/sync", headers=headers, json=body)
    second = client.post("/api/v1/sync", headers=headers, json=body)

    assert first.status_code == 200
    assert first.json()["data"][0]["status"] == "applied"
    assert second.json()["data"][0]["status"] == "duplicate"
    assert session.preference_writes == 1


def test_sync_event_id_cannot_be_reused_with_a_different_payload(client):
    device_id = uuid4()
    event_id = uuid4()
    token = "random-guest-token-from-install-registration"
    session = SyncSession(device_id, token)
    app.dependency_overrides[get_db] = lambda: session
    headers = {"Authorization": f"Bearer {token}", "X-Device-ID": str(device_id)}
    original_body = {
        "events": [
            {
                "event_id": str(event_id),
                "entity_type": "preferences",
                "operation": "upsert",
                "client_version": 0,
                "payload": {"preferences": {"avoid_tolls": True}},
            }
        ]
    }
    changed_body = {
        "events": [
            {
                **original_body["events"][0],
                "payload": {"preferences": {"avoid_tolls": False}},
            }
        ]
    }

    original = client.post("/api/v1/sync", headers=headers, json=original_body)
    changed = client.post("/api/v1/sync", headers=headers, json=changed_body)

    assert original.status_code == 200
    assert changed.status_code == 200
    assert changed.json()["data"][0]["status"] == "conflict"
    assert "new event ID" in changed.json()["data"][0]["message"]
    assert session.preference_writes == 1


def test_sync_payload_rejects_non_finite_numbers():
    with pytest.raises(ValidationError, match="finite JSON values"):
        SyncEventIn(
            event_id=uuid4(),
            entity_type="preferences",
            operation="upsert",
            payload={"preferences": {"unavailable_value": float("nan")}},
        )


def test_legacy_sync_event_without_payload_hash_is_not_accepted_as_duplicate(client):
    device_id = uuid4()
    event_id = uuid4()
    token = "random-guest-token-from-install-registration"
    session = SyncSession(device_id, token)
    session.events[event_id] = {
        "entity_id": device_id,
        "server_version": 1,
        "request_hash": None,
    }
    app.dependency_overrides[get_db] = lambda: session

    response = client.post(
        "/api/v1/sync",
        headers={"Authorization": f"Bearer {token}", "X-Device-ID": str(device_id)},
        json={
            "events": [
                {
                    "event_id": str(event_id),
                    "entity_type": "preferences",
                    "operation": "upsert",
                    "client_version": 0,
                    "payload": {"preferences": {"avoid_tolls": True}},
                }
            ]
        },
    )

    assert response.status_code == 200
    assert response.json()["data"][0]["status"] == "conflict"
    assert session.preference_writes == 0


def test_preference_delete_tombstone_rejects_stale_updates():
    device_id = uuid4()
    session = PreferenceTombstoneSession()
    delete = SyncEventIn(
        event_id=uuid4(),
        entity_type="preferences",
        operation="delete",
        client_version=0,
    )
    deleted = _sync_preferences(session, device_id, delete)

    assert deleted.status == "applied"
    assert deleted.server_version == 1
    assert session.deleted is True

    stale_update = SyncEventIn(
        event_id=uuid4(),
        entity_type="preferences",
        operation="upsert",
        client_version=0,
        payload={"preferences": {"avoid_tolls": True}},
    )
    conflicted = _sync_preferences(session, device_id, stale_update)

    assert conflicted.status == "conflict"
    assert conflicted.server_version == 1
    assert session.writes == 1


def test_sync_requires_exact_server_version_for_existing_records():
    assert _version_matches(None, None)
    assert _version_matches(0, None)
    assert not _version_matches(1, None)
    assert _version_matches(4, 4)
    assert not _version_matches(3, 4)
    assert not _version_matches(None, 4)


def test_saved_place_update_rejects_stale_version():
    device_id = uuid4()
    place_id = uuid4()
    session = SavedPlaceVersionSession(device_id, current_version=3)
    event = SyncEventIn(
        event_id=uuid4(),
        entity_type="saved_place",
        operation="upsert",
        client_version=2,
        payload={"id": str(place_id), "place_id": str(uuid4())},
    )

    result = _sync_saved_place(session, device_id, event)

    assert result.status == "conflict"
    assert result.server_version == 3


def test_delete_of_unknown_saved_place_persists_tombstone():
    device_id = uuid4()
    place_id = uuid4()
    session = SavedPlaceDeleteSession()
    event = SyncEventIn(
        event_id=uuid4(),
        entity_type="saved_place",
        operation="delete",
        client_version=0,
        payload={"id": str(place_id)},
    )

    result = _sync_saved_place(session, device_id, event)

    assert result.status == "applied"
    assert result.server_version == 1
    assert session.insert_params == {"id": place_id, "device_id": device_id}


def test_stale_saved_place_upsert_cannot_resurrect_tombstone():
    device_id = uuid4()
    place_id = uuid4()
    session = SavedPlaceVersionSession(device_id, current_version=1)
    event = SyncEventIn(
        event_id=uuid4(),
        entity_type="saved_place",
        operation="upsert",
        client_version=0,
        payload={"id": str(place_id), "place_id": str(uuid4())},
    )

    result = _sync_saved_place(session, device_id, event)

    assert result.status == "conflict"
    assert result.server_version == 1


def test_synchronized_hazard_submissions_share_the_atomic_device_limit():
    device_id = uuid4()
    event = SyncEventIn(
        event_id=uuid4(),
        entity_type="hazard_report",
        operation="upsert",
        payload={
            "hazard_type": "pothole",
            "coordinates": {"latitude": 12.5, "longitude": 77.5},
        },
    )
    session = HazardSyncRateSession(recent_count=20)

    result = _sync_hazard(session, device_id, event)

    assert result.status == "rejected"
    assert result.message == "Hazard report rate limit exceeded."
    assert any("pg_advisory_xact_lock" in sql for sql in session.statements)
    assert not any("INSERT INTO hazard_reports" in sql for sql in session.statements)


def test_synchronized_hazard_idempotent_retry_does_not_consume_quota():
    device_id = uuid4()
    event_id = uuid4()
    event = SyncEventIn(
        event_id=event_id,
        entity_type="hazard_report",
        operation="upsert",
        payload={
            "hazard_type": "pothole",
            "coordinates": {"latitude": 12.5, "longitude": 77.5},
        },
    )
    session = HazardSyncRateSession(
        existing={
            "id": uuid4(),
            "hazard_type": "pothole",
            "description": None,
            "direction_of_travel": None,
            "severity_reported": None,
            "latitude": 12.5,
            "longitude": 77.5,
        },
        recent_count=20,
    )

    result = _sync_hazard(session, device_id, event)

    assert result.status == "applied"
    assert not any("SELECT count(*) FROM hazard_reports" in sql for sql in session.statements)


def test_backend_accepts_android_hazard_category_ids():
    android_categories = (
        "pothole",
        "damaged_road",
        "road_construction",
        "waterlogging",
        "accident_obstruction",
        "fallen_tree",
        "road_blockage",
        "congestion",
        "unsafe_unlit_stretch",
        "lane_closure",
        "object_on_road",
        "low_visibility",
        "other_hazard",
    )

    for category in android_categories:
        report = HazardCreate.model_validate(
            {
                "hazard_type": category,
                "coordinates": {"latitude": 12.5, "longitude": 77.5},
            }
        )
        assert report.hazard_type.value == category


def test_sync_state_paginates_saved_places(client):
    device_id = uuid4()
    token = "random-guest-token-from-install-registration"
    now = datetime.now(timezone.utc)
    rows = [
        {
            "id": uuid4(),
            "place_id": None,
            "custom_name": f"Saved {index}",
            "version": 1,
            "created_at": now,
            "updated_at": now,
            "deleted_at": None,
            "latitude": 12.5,
            "longitude": 77.5,
        }
        for index in range(2)
    ]
    session = SyncStateSession(device_id, token, rows)
    app.dependency_overrides[get_db] = lambda: session

    response = client.get(
        "/api/v1/sync/state",
        params={"page_size": 1},
        headers={
            "Authorization": f"Bearer {token}",
            "X-Device-ID": str(device_id),
        },
    )

    assert response.status_code == 200
    assert len(response.json()["data"]["saved_places"]) == 1
    assert response.json()["data"]["saved_places_next_offset"] == 1
    assert any("ORDER BY updated_at DESC, id DESC" in sql for sql, _ in session.statements)


def test_guest_sync_requires_registered_device_credentials(client):
    session = PlaceQuerySession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.get("/api/v1/sync/state")

    assert response.status_code == 401
    assert response.json()["error"]["code"] == "http_401"
    assert not session.statements


def test_oversized_request_body_is_rejected(client):
    response = client.post("/api/v1/sync", content=b"x" * (1_048_577))

    assert response.status_code == 413
    assert response.json()["error"]["code"] == "request_too_large"


def test_device_registration_returns_token_once(client):
    device_id = uuid4()
    session = RegistrationSession()
    app.dependency_overrides[get_db] = lambda: session
    recovery_token = "R" * 43
    body = {
        "device_id": str(device_id),
        "recovery_token": recovery_token,
        "platform": "android",
        "app_version": "1.0",
    }

    first = client.post("/api/v1/devices", json=body)
    second = client.post("/api/v1/devices", json=body)

    assert first.status_code == 201
    access_token = first.json()["data"]["access_token"]
    assert len(access_token) >= 40
    assert session.token_hash == hashlib.sha256(access_token.encode()).hexdigest()
    assert session.recovery_token_hash == hashlib.sha256(recovery_token.encode()).hexdigest()
    assert recovery_token not in first.text
    assert first.headers["cache-control"] == "no-store"
    assert second.status_code == 200
    assert second.json()["data"]["created"] is False
    assert second.json()["data"]["access_token"] is None


def test_device_registration_rejects_malformed_recovery_secret(client):
    session = RegistrationSession()
    app.dependency_overrides[get_db] = lambda: session

    response = client.post(
        "/api/v1/devices",
        json={"device_id": str(uuid4()), "recovery_token": "not-a-random-secret"},
    )

    assert response.status_code == 422
    assert session.device_id is None


def test_guest_device_token_can_be_rotated_and_revoked(client):
    device_id = uuid4()
    old_token = "current-guest-token"
    session = DeviceLifecycleSession(device_id, old_token)
    app.dependency_overrides[get_db] = lambda: session
    headers = {
        "Authorization": f"Bearer {old_token}",
        "X-Device-ID": str(device_id),
    }

    rotated = client.post(
        f"/api/v1/devices/{device_id}/token/rotate",
        headers=headers,
        json={"recovery_token": "N" * 43},
    )

    assert rotated.status_code == 200
    new_token = rotated.json()["data"]["access_token"]
    assert new_token and new_token != old_token
    assert session.token_hash == hashlib.sha256(new_token.encode()).hexdigest()
    assert session.recovery_token_hash == hashlib.sha256(("N" * 43).encode()).hexdigest()
    assert rotated.headers["cache-control"] == "no-store"

    revoked = client.post(
        "/api/v1/devices/revoke",
        headers={
            "Authorization": f"Bearer {new_token}",
            "X-Device-ID": str(device_id),
        },
    )
    assert revoked.status_code == 204
    assert session.revoked
    assert session.recovery_token_hash is None


def test_expired_guest_token_can_be_recovered_with_client_secret(client):
    device_id = uuid4()
    recovery_token = "S" * 43
    session = DeviceLifecycleSession(device_id, "expired-guest-token")
    session.recovery_token_hash = hashlib.sha256(recovery_token.encode()).hexdigest()
    session.token_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
    app.dependency_overrides[get_db] = lambda: session

    response = client.post(
        f"/api/v1/devices/{device_id}/token/recover",
        json={"recovery_token": recovery_token},
    )

    assert response.status_code == 200
    new_token = response.json()["data"]["access_token"]
    assert new_token
    assert session.token_hash == hashlib.sha256(new_token.encode()).hexdigest()
    assert session.token_expires_at > datetime.now(timezone.utc)
    assert response.headers["cache-control"] == "no-store"

    retry = client.post(
        f"/api/v1/devices/{device_id}/token/recover",
        json={"recovery_token": recovery_token},
    )
    assert retry.status_code == 200
    retry_token = retry.json()["data"]["access_token"]
    assert retry_token != new_token
    assert session.token_hash == hashlib.sha256(retry_token.encode()).hexdigest()


@pytest.mark.parametrize(
    ("stored_recovery_token", "presented_recovery_token", "revoked"),
    [
        ("S" * 43, "W" * 43, False),
        ("S" * 43, "S" * 43, True),
    ],
)
def test_device_recovery_rejects_invalid_or_revoked_credentials(
    client,
    stored_recovery_token,
    presented_recovery_token,
    revoked,
):
    device_id = uuid4()
    session = DeviceLifecycleSession(device_id, "expired-guest-token")
    session.recovery_token_hash = hashlib.sha256(stored_recovery_token.encode()).hexdigest()
    session.revoked = revoked
    app.dependency_overrides[get_db] = lambda: session

    response = client.post(
        f"/api/v1/devices/{device_id}/token/recover",
        json={"recovery_token": presented_recovery_token},
    )

    assert response.status_code == 401
    assert "invalid or unavailable" in response.json()["error"]["message"]


def test_expired_guest_token_is_rejected(client):
    device_id = uuid4()
    session = DeviceLifecycleSession(device_id, "expired-guest-token")
    session.token_expires_at = datetime.now(timezone.utc) - timedelta(seconds=1)
    app.dependency_overrides[get_db] = lambda: session

    response = client.get(
        "/api/v1/sync/state",
        headers={
            "Authorization": "Bearer expired-guest-token",
            "X-Device-ID": str(device_id),
        },
    )

    assert response.status_code == 401
    assert response.json()["error"]["code"] == "http_401"


def test_traffic_endpoint_marks_empty_provider_data_unavailable(client):
    class EmptyTrafficSession:
        def execute(self, statement, params=None):
            if "SELECT count(*) FROM traffic_observations" in str(statement):
                return FakeResult(scalar=0)
            return FakeResult(rows=[])

    app.dependency_overrides[get_db] = lambda: EmptyTrafficSession()

    response = client.get(
        "/api/v1/traffic/nearby",
        params={"latitude": 12.5, "longitude": 77.5},
    )

    assert response.status_code == 200
    assert response.json()["data"] == []
    assert response.json()["meta"]["freshness"] == "unavailable"


class DeviceDeletionSession(DeviceLifecycleSession):
    def __init__(self, device_id, token):
        super().__init__(device_id, token)
        self.deletions = []

    def execute(self, statement, params=None):
        sql = str(statement)
        params = params or {}
        if "SELECT id FROM device_installations" in sql:
            assert params["device_id"] == self.device_id
            return FakeResult(rows=[{"id": self.device_id}])
        if sql.startswith("DELETE FROM "):
            assert params == {"device_id": self.device_id}
            self.deletions.append(sql)
            if "device_installations" in sql:
                self.revoked = True
            return FakeResult()
        if "SELECT token_hash, token_expires_at FROM device_installations" in sql and params.get("device_id") != self.device_id:
            return FakeResult()
        return super().execute(statement, params)


def test_delete_device_data_requires_owner_and_deletes_hazards_first(client):
    device_id, token = uuid4(), "device-secret-test"
    session = DeviceDeletionSession(device_id, token)
    app.dependency_overrides[get_db] = lambda: session
    url = "/api/v1/devices/me"
    assert client.delete(url).status_code == 401
    assert client.delete(url, headers={"X-Device-ID": str(uuid4()), "Authorization": f"Bearer {token}"}).status_code == 401
    assert not session.deletions
    headers = {"X-Device-ID": str(device_id), "Authorization": f"Bearer {token}"}
    result = client.delete(url, headers=headers)
    assert result.status_code == 204
    assert result.headers["cache-control"] == "no-store"
    assert session.deletions == [
        "DELETE FROM hazard_reports WHERE device_id = :device_id",
        "DELETE FROM device_installations WHERE id = :device_id",
    ]
    assert client.delete(url, headers=headers).status_code == 401
