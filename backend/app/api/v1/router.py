from fastapi import APIRouter
from app.api.v1.endpoints import context, emergency, geocoding, hazards, health, places, routing, sync

api_router = APIRouter()
api_router.include_router(health.router)
api_router.include_router(places.router)
api_router.include_router(emergency.router)
api_router.include_router(hazards.router)
api_router.include_router(context.router)
api_router.include_router(routing.router)
api_router.include_router(sync.router)
api_router.include_router(geocoding.router, prefix="/geocoding", tags=["geocoding"])
