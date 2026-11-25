from fastapi import APIRouter
from fastapi.responses import JSONResponse
from sqlalchemy import text
from sqlalchemy.exc import SQLAlchemyError
from app.db.session import engine

router = APIRouter(tags=["health"])

@router.get("/health/live", summary="Process liveness")
def liveness() -> dict[str, str]:
    return {"status": "alive"}

@router.get("/health/ready", summary="Database and PostGIS readiness")
def readiness():
    try:
        with engine.connect() as connection:
            version = connection.execute(text("SELECT PostGIS_Version()")).scalar_one()
        return {"status": "ready", "database": "connected", "postgis": version}
    except SQLAlchemyError:
        return JSONResponse(status_code=503, content={
            "status": "not_ready",
            "database": "unavailable",
            "detail": "Database/PostGIS readiness check failed.",
        })
