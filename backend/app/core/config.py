from functools import lru_cache

from pydantic import Field, SecretStr, field_validator, model_validator
from pydantic_settings import BaseSettings, SettingsConfigDict
from sqlalchemy.engine import make_url
from sqlalchemy.exc import ArgumentError

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="CONTEXTROUTE_", env_file=".env", extra="ignore")
    app_name: str = "ContextRoute AI API"
    environment: str = "development"
    api_v1_prefix: str = "/api/v1"
    database_url: str = "postgresql+psycopg://contextroute:change-this-local-development-password@localhost:5432/contextroute"
    cors_origins: list[str] = Field(default_factory=list)
    osrm_base_url: str | None = None
    osrm_timeout_seconds: float = Field(default=8.0, gt=0, le=60)
    max_nearby_radius_m: int = Field(default=50_000, ge=100, le=500_000)
    provider_stale_after_seconds: int = Field(default=3_600, ge=1)
    guest_token_lifetime_days: int = Field(default=90, ge=1, le=3650)
    admin_api_token: SecretStr | None = None
    device_registration_rate_limit_per_minute: int = Field(default=10, ge=1, le=1000)

    @property
    def OSRM_BASE_URL(self) -> str:
        return self.osrm_base_url or "https://router.project-osrm.org"

    @property
    def NOMINATIM_BASE_URL(self) -> str:
        return "https://nominatim.openstreetmap.org"

    @property
    def RATE_LIMIT_PER_MINUTE(self) -> int:
        return self.device_registration_rate_limit_per_minute

    @property
    def EXTERNAL_PROVIDER_TIMEOUT_SECONDS(self) -> float:
        return self.osrm_timeout_seconds

    @property
    def EXTERNAL_PROVIDER_USER_AGENT(self) -> str:
        return f"{self.app_name}/1.0"

    @field_validator("osrm_base_url")
    @classmethod
    def normalize_osrm_base_url(cls, value: str | None) -> str | None:
        if value is None or not value.strip():
            return None
        v = value.strip().rstrip("/")
        if v.endswith("/route/v1"):
            v = v[:-9].rstrip("/")
        return v if v else None

    @field_validator("admin_api_token", mode="before")
    @classmethod
    def empty_admin_token_is_unconfigured(cls, value: SecretStr | str | None) -> SecretStr | str | None:
        return None if value == "" else value

    @field_validator("environment")
    @classmethod
    def normalize_environment(cls, value: str) -> str:
        return value.strip().lower()

    @model_validator(mode="after")
    def validate_production_configuration(self) -> "Settings":
        if self.environment not in {"production", "prod"}:
            return self

        try:
            database_url = make_url(self.database_url)
        except (ArgumentError, TypeError, ValueError):
            raise ValueError("Production requires a valid PostgreSQL database URL.") from None

        if (
            database_url.drivername not in {"postgresql", "postgresql+psycopg"}
            or not database_url.host
            or not database_url.database
            or database_url.host.lower() in {"localhost", "127.0.0.1", "::1"}
            or self.database_url
            == "postgresql+psycopg://contextroute:change-this-local-development-password@localhost:5432/contextroute"
        ):
            raise ValueError("Production requires an explicitly configured, non-local PostgreSQL database URL.")

        if self.admin_api_token is not None and len(self.admin_api_token.get_secret_value()) < 32:
            raise ValueError("The production administrative token must be at least 32 characters.")
        return self

@lru_cache
def get_settings() -> Settings:
    return Settings()

settings = get_settings()
