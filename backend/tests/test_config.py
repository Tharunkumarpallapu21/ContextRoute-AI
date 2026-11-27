import pytest
from pydantic import SecretStr, ValidationError

from app.core.config import Settings


def test_production_rejects_default_local_database_url(monkeypatch):
    monkeypatch.delenv("CONTEXTROUTE_DATABASE_URL", raising=False)

    with pytest.raises(ValidationError, match="non-local PostgreSQL"):
        Settings(environment="production", _env_file=None)


@pytest.mark.parametrize(
    "database_url",
    [
        "sqlite:///./context-route.db",
        "postgresql+psycopg://user:password@localhost:5432/contextroute",
        "postgresql+psycopg://user:password@127.0.0.1:5432/contextroute",
    ],
)
def test_production_rejects_unsupported_or_local_database_urls(database_url):
    with pytest.raises(ValidationError, match="non-local PostgreSQL"):
        Settings(environment="prod", database_url=database_url, _env_file=None)


def test_production_accepts_explicit_remote_postgresql_url():
    settings = Settings(
        environment=" Production ",
        database_url="postgresql+psycopg://backend:password@db.example.test:5432/context_route",
        _env_file=None,
    )

    assert settings.environment == "production"


def test_production_rejects_short_admin_token():
    with pytest.raises(ValidationError, match="at least 32 characters"):
        Settings(
            environment="production",
            database_url="postgresql+psycopg://backend:password@db.example.test:5432/context_route",
            admin_api_token=SecretStr("short"),
            _env_file=None,
        )


def test_device_registration_limit_has_safe_bounds():
    settings = Settings(
        device_registration_rate_limit_per_minute=10,
        _env_file=None,
    )
    assert settings.device_registration_rate_limit_per_minute == 10


def test_production_valhalla_requires_https_token_and_explicit_graph_version():
    base = {
        "environment": "production",
        "database_url": "postgresql+psycopg://backend:password@db.example.test:5432/context_route",
        "valhalla_base_url": "https://routing.example.test",
        "valhalla_api_token": SecretStr("t" * 40),
        "valhalla_graph_version": "southern-zone-20261126-r1",
        "_env_file": None,
    }
    configured = Settings(**base)
    assert configured.valhalla_base_url == "https://routing.example.test"
    assert configured.valhalla_graph_version == "southern-zone-20261126-r1"

    with pytest.raises(ValidationError, match="32\+ character"):
        Settings(**{**base, "valhalla_api_token": SecretStr("short")})

    with pytest.raises(ValidationError, match="HTTPS"):
        Settings(**{**base, "valhalla_base_url": "http://routing.example.test"})

    with pytest.raises(ValidationError, match="explicit graph version"):
        Settings(**{**base, "valhalla_graph_version": "unprovisioned"})


def test_production_backend_can_start_without_valhalla_but_routing_remains_unconfigured():
    configured = Settings(
        environment="production",
        database_url="postgresql+psycopg://backend:password@db.example.test:5432/context_route",
        _env_file=None,
    )
    assert configured.routing_provider == "valhalla"
    assert configured.valhalla_base_url is None
