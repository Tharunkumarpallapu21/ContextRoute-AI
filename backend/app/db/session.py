import logging
from typing import Generator
from sqlalchemy import create_engine
from sqlalchemy.orm import Session, sessionmaker
from app.core.config import settings

logger = logging.getLogger(__name__)

# Configure SQLAlchemy engine with free-tier-appropriate connection pool settings and pre-ping check
engine_kwargs = {
    "pool_pre_ping": True,
    "pool_recycle": 300,
}

# Add pool size limits and psycopg3 connect args if using PostgreSQL
if not settings.DATABASE_URL.startswith("sqlite"):
    engine_kwargs.update({
        "pool_size": 5,
        "max_overflow": 10,
        "pool_timeout": 30,
    })
    connect_args = {"options": "-c statement_timeout=15000"}
    if settings.DB_PREPARE_THRESHOLD is not None:
        connect_args["prepare_threshold"] = settings.DB_PREPARE_THRESHOLD
    engine_kwargs["connect_args"] = connect_args

engine = create_engine(settings.DATABASE_URL, **engine_kwargs)

SessionLocal = sessionmaker(
    autocommit=False,
    autoflush=False,
    bind=engine
)

def get_db() -> Generator[Session, None, None]:
    """Dependency for obtaining a database session per HTTP request."""
    db = SessionLocal()
    try:
        yield db
    finally:
        db.close()
