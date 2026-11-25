import logging
from typing import Any
from pydantic import field_validator
from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    PROJECT_NAME: str = "ContextRoute AI Backend"
    API_V1_STR: str = "/api/v1"
    ENVIRONMENT: str = "development"
    DEBUG: bool = True
    LOG_LEVEL: str = "INFO"
    ALLOWED_HOSTS: str = "*"

    DATABASE_URL: str = "postgresql+psycopg://postgres:postgres@localhost:5432/postgres"
    DB_PREPARE_THRESHOLD: int | None = None

    SECRET_KEY: str = "default_development_secret_key_change_in_production_32bytes"
    TOKEN_EXPIRE_DAYS: int = 365
    RATE_LIMIT_PER_MINUTE: int = 100

    OSRM_BASE_URL: str = "https://router.project-osrm.org"
    NOMINATIM_BASE_URL: str = "https://nominatim.openstreetmap.org"
    EXTERNAL_PROVIDER_USER_AGENT: str = "ContextRouteAI-Backend/1.0 (BTech-Project)"
    EXTERNAL_PROVIDER_TIMEOUT_SECONDS: float = 10.0
    PROVIDER_CACHE_TTL_SECONDS: int = 3600

    model_config = SettingsConfigDict(
        env_file=".env",
        env_file_encoding="utf-8",
        case_sensitive=True,
        extra="ignore"
    )

    @field_validator("DATABASE_URL", mode="before")
    @classmethod
    def assemble_db_connection(cls, v: Any) -> str:
        if not isinstance(v, str):
            return "postgresql+psycopg://postgres:postgres@localhost:5432/postgres"
        url = v.trim() if hasattr(v, "trim") else v.strip()

        # Normalize database protocol prefix to use SQLAlchemy + psycopg3 driver
        if url.startswith("postgres://"):
            url = url.replace("postgres://", "postgresql+psycopg://", 1)
        elif url.startswith("postgresql://") and not url.startswith("postgresql+psycopg://"):
            url = url.replace("postgresql://", "postgresql+psycopg://", 1)

        return url

    @property
    def cors_origins(self) -> list[str]:
        if self.ALLOWED_HOSTS == "*":
            return ["*"]
        return [host.strip() for host in self.ALLOWED_HOSTS.split(",") if host.strip()]

settings = Settings()
