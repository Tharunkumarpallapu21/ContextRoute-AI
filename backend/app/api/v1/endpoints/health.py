from datetime import datetime, timezone
import logging
from fastapi import APIRouter, Depends
from sqlalchemy import text
from sqlalchemy.orm import Session
from app.api.dependencies import get_db_session
from app.core.exceptions import DatabaseUnavailableError

router = APIRouter()
logger = logging.getLogger(__name__)

@router.get("/health", summary="Liveness Probe", status_code=200)
async def health_liveness():
    """Pure liveness check probe. Returns 200 OK if FastAPI process is responsive."""
    return {
        "status": "healthy",
        "timestamp": datetime.now(timezone.utc).isoformat()
    }

@router.get("/health/ready", summary="Readiness Probe", status_code=200)
async def health_readiness(db: Session = Depends(get_db_session)):
    """Readiness probe. Checks PostgreSQL database connectivity and PostGIS extension status."""
    try:
        # Check basic database connectivity
        db.execute(text("SELECT 1"))
    except Exception as err:
        logger.error("Readiness check failed: Database connection error: %s", str(err))
        raise DatabaseUnavailableError("Database connectivity check failed.") from err

    postgis_available = False
    try:
        # Check PostGIS extension version
        result = db.execute(text("SELECT PostGIS_Version()")).scalar()
        if result:
            postgis_available = True
    except Exception as err:
        logger.warning("PostGIS extension check returned error/unavailable: %s", str(err))

    if not postgis_available:
        logger.error("Readiness check failed: PostGIS extension unavailable.")
        raise DatabaseUnavailableError("Database connection failed or PostGIS extension unavailable.")

    return {
        "status": "ready",
        "database": "connected",
        "postgis": "available",
        "timestamp": datetime.now(timezone.utc).isoformat()
    }
