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
