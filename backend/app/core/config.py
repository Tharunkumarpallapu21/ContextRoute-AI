from functools import lru_cache
from pydantic_settings import BaseSettings, SettingsConfigDict

class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_prefix="CONTEXTROUTE_", env_file=".env", extra="ignore")
    app_name: str = "ContextRoute AI API"
    environment: str = "development"
    api_v1_prefix: str = "/api/v1"
    database_url: str = "postgresql+psycopg://contextroute:change-this-local-development-password@localhost:5432/contextroute"
    cors_origins: list[str] = []

@lru_cache
def get_settings() -> Settings:
    return Settings()

settings = get_settings()
