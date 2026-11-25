from fastapi import APIRouter
from app.api.v1.endpoints import (
    auth,
    emergency,
    explore,
    geocoding,
    hazards,
    health,
    nearby,
    preferences,
    recent_searches,
    routing,
    saved_places,
)

api_router = APIRouter()

api_router.include_router(health.router, tags=["Health & Diagnostics"])
api_router.include_router(auth.router, prefix="/auth", tags=["Guest Authentication"])
api_router.include_router(preferences.router, prefix="/preferences", tags=["User Travel Preferences"])
api_router.include_router(saved_places.router, prefix="/saved-places", tags=["Saved Places"])
api_router.include_router(recent_searches.router, prefix="/recent-searches", tags=["Recent Searches"])
api_router.include_router(routing.router, prefix="/routing", tags=["Routing & Directions"])
api_router.include_router(geocoding.router, prefix="/geocoding", tags=["Geocoding & Location Search"])
api_router.include_router(hazards.router, prefix="/hazards", tags=["Hazard Reporting & Sync"])
api_router.include_router(explore.router, prefix="/explore", tags=["Explore & Catalog"])
api_router.include_router(nearby.router, prefix="/nearby", tags=["Nearby Facilities"])
api_router.include_router(emergency.router, prefix="/emergency", tags=["Emergency Facilities"])
