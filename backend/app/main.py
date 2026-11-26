import logging

from fastapi import FastAPI
from fastapi.exceptions import RequestValidationError
from fastapi.responses import JSONResponse
from fastapi.middleware.cors import CORSMiddleware
from starlette.exceptions import HTTPException as StarletteHTTPException
from sqlalchemy.exc import IntegrityError, SQLAlchemyError

from app.api.v1.router import api_router
from app.core.config import settings
from app.core.middleware import RegistrationRateLimitMiddleware, RequestSizeLimitMiddleware

logger = logging.getLogger(__name__)


def create_app() -> FastAPI:
    application = FastAPI(
        title=settings.app_name,
        version="0.1.0",
        description="ContextRoute AI backend. Dynamic data must expose provenance and freshness; unavailable data must not be fabricated.",
    )
    if settings.cors_origins:
        application.add_middleware(
            CORSMiddleware,
            allow_origins=settings.cors_origins,
            allow_credentials=False,
            allow_methods=["GET", "POST", "PUT", "PATCH", "DELETE"],
            allow_headers=["*"],
        )
    application.add_middleware(
        RegistrationRateLimitMiddleware,
        max_attempts=settings.device_registration_rate_limit_per_minute,
        registration_path=f"{settings.api_v1_prefix.rstrip('/')}/devices",
    )
    application.add_middleware(RequestSizeLimitMiddleware, max_bytes=1_048_576)
    application.include_router(api_router, prefix=settings.api_v1_prefix)

    @application.get("/health", summary="Root health check for cloud services/Render", tags=["health"])
    async def root_health() -> dict[str, str]:
        return {"status": "alive"}

    @application.exception_handler(RequestValidationError)
    async def validation_error_handler(_, exc: RequestValidationError) -> JSONResponse:
        return JSONResponse(
            status_code=422,
            content={
                "error": {
                    "code": "validation_error",
                    "message": "Request validation failed.",
                    "fields": [
                        {
                            "location": [str(part) for part in error["loc"]],
                            "message": error["msg"],
                            "type": error["type"],
                        }
                        for error in exc.errors()
                    ],
                }
            },
        )

    @application.exception_handler(StarletteHTTPException)
    async def http_error_handler(_, exc: StarletteHTTPException) -> JSONResponse:
        detail = exc.detail if isinstance(exc.detail, str) else "The request could not be completed."
        return JSONResponse(
            status_code=exc.status_code,
            headers=exc.headers,
            content={
                "error": {
                    "code": f"http_{exc.status_code}",
                    "message": detail,
                }
            },
        )

    @application.exception_handler(SQLAlchemyError)
    async def database_error_handler(_, __) -> JSONResponse:
        logger.error("Database operation failed.")
        return JSONResponse(
            status_code=503,
            content={
                "error": {
                    "code": "database_unavailable",
                    "message": "The requested database operation is temporarily unavailable.",
                }
            },
        )

    @application.exception_handler(IntegrityError)
    async def integrity_error_handler(_, __) -> JSONResponse:
        return JSONResponse(
            status_code=409,
            content={
                "error": {
                    "code": "data_conflict",
                    "message": "The requested change conflicts with existing data.",
                }
            },
        )

    return application

app = create_app()
