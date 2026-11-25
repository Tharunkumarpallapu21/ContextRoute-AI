from unittest.mock import MagicMock
from app.api.dependencies import get_db_session
from app.main import app
from tests.conftest import override_get_db

def test_liveness_health_endpoint(client):
    """Verifies GET /health returns 200 OK and includes X-Request-ID header."""
    response = client.get("/health")
    assert response.status_code == 200
    data = response.json()
    assert data["status"] == "healthy"
    assert "timestamp" in data
    assert "X-Request-ID" in response.headers

def test_readiness_health_endpoint_success(client):
    """Verifies GET /health/ready returns 200 OK when database connection succeeds."""
    mock_db = MagicMock()
    mock_db.execute.return_value.scalar.return_value = "POSTGIS=\"3.4.0\""

    app.dependency_overrides[get_db_session] = lambda: mock_db
    try:
        response = client.get("/health/ready")
        assert response.status_code == 200
        data = response.json()
        assert data["status"] == "ready"
        assert data["database"] == "connected"
        assert data["postgis"] == "available"
        assert "X-Request-ID" in response.headers
    finally:
        app.dependency_overrides[get_db_session] = override_get_db

def test_readiness_health_endpoint_db_failure(client):
    """Verifies GET /health/ready returns 503 Service Unavailable when DB fails."""
    def mock_failing_db():
        mock_db = MagicMock()
        mock_db.execute.side_effect = Exception("Connection refused")
        yield mock_db

    app.dependency_overrides[get_db_session] = mock_failing_db
    try:
        response = client.get("/health/ready")
        assert response.status_code == 503
        data = response.json()
        assert "error" in data
        assert data["error"]["code"] == "DATABASE_UNAVAILABLE"
        assert "Database connectivity check failed" in data["error"]["message"]
        assert "X-Request-ID" in response.headers
    finally:
        app.dependency_overrides[get_db_session] = override_get_db

def test_readiness_health_endpoint_postgis_failure(client):
    """Verifies GET /health/ready returns 503 when PostGIS extension is unavailable."""
    def mock_no_postgis_db():
        mock_db = MagicMock()
        def mock_execute(stmt, *args, **kwargs):
            mock_res = MagicMock()
            if "PostGIS_Version" in str(stmt):
                raise Exception("function postgis_version() does not exist")
            mock_res.scalar.return_value = 1
            return mock_res
        mock_db.execute.side_effect = mock_execute
        yield mock_db

    app.dependency_overrides[get_db_session] = mock_no_postgis_db
    try:
        response = client.get("/health/ready")
        assert response.status_code == 503
        data = response.json()
        assert "error" in data
        assert data["error"]["code"] == "DATABASE_UNAVAILABLE"
        assert "Database connection failed or PostGIS extension unavailable" in data["error"]["message"]
    finally:
        app.dependency_overrides[get_db_session] = override_get_db

def test_error_envelope_formatting_404(client):
    """Verifies 404 responses conform to the standard error JSON envelope."""
    response = client.get("/api/v1/non-existent-route")
    assert response.status_code == 404
    data = response.json()
    assert "error" in data
    assert data["error"]["code"] == "RESOURCE_NOT_FOUND"
    assert "message" in data["error"]

def test_request_id_preservation(client):
    """Verifies custom X-Request-ID passed in request header is preserved in response."""
    custom_id = "test-correlation-id-12345"
    response = client.get("/health", headers={"X-Request-ID": custom_id})
    assert response.status_code == 200
    assert response.headers.get("X-Request-ID") == custom_id
