import logging
from typing import Any, Dict, List, Optional
from sqlalchemy.orm import Session

from app.core.config import settings
from app.repositories.catalog_repository import CatalogRepository
from app.repositories.provider_cache_repository import ProviderCacheRepository
from app.schemas.geocoding import (
    GeocodedPlaceSchema,
    GeocodingSearchResponse,
    GeocodingSuggestionsResponse,
    ReverseGeocodeResponse,
)
from app.schemas.routing import GeoPointSchema
from app.services.nominatim_client import nominatim_client

logger = logging.getLogger(__name__)

class GeocodingService:
    @staticmethod
    async def search_places(db: Session, query: str) -> GeocodingSearchResponse:
        trimmed = query.strip()
        if len(trimmed) < 2:
            return GeocodingSearchResponse(status="SUCCESS", note="Query too short", places=[])

        cache_key = f"nom_search_{trimmed.lower()}"
        cached = ProviderCacheRepository.get_cached_payload(db, cache_key)

        if cached is not None:
            raw_dtos = cached
        else:
            raw_dtos = await nominatim_client.search(query=trimmed, limit=8)
            ProviderCacheRepository.set_cached_payload(
                    db=db,
                    cache_key=cache_key,
                    provider_name="Nominatim",
                    endpoint_type="search",
                    payload=raw_dtos,
                    ttl_seconds=settings.provider_cache_ttl_seconds,
                )

        parsed_places: List[GeocodedPlaceSchema] = []
        for i, dto in enumerate(raw_dtos):
            try:
                lat = float(dto.get("lat"))
                lon = float(dto.get("lon"))
            except (ValueError, TypeError):
                continue

            display_name = (dto.get("display_name") or "").strip()
            short_name = (dto.get("name") or "").strip()
            place_id = str(dto.get("place_id") or i)

            title = short_name or display_name.split(",")[0].strip() or "Selected Place"
            subtitle = display_name.split(",", 1)[-1].strip() if "," in display_name else "India"

            # Check if this matches a local catalog destination
            linked_dest_id = None
            dests, _ = CatalogRepository.get_destinations(db, query=title, limit=1)
            if dests:
                linked_dest_id = dests[0].destination_id

            parsed_places.append(
                GeocodedPlaceSchema(
                    id=f"osm_{place_id}",
                    title=title,
                    subtitle=subtitle,
                    coordinates=GeoPointSchema(latitude=lat, longitude=lon),
                    provenance="ACTUAL_PROVIDER",
                    linked_destination_id=linked_dest_id,
                )
            )

        return GeocodingSearchResponse(
            status="SUCCESS",
            note="OpenStreetMap Nominatim via ContextRoute API",
            places=parsed_places,
        )

    @staticmethod
    async def get_suggestions(
        db: Session, query: str, limit: int = 5, lat: Optional[float] = None, lon: Optional[float] = None
    ) -> GeocodingSuggestionsResponse:
        trimmed = query.strip()
        if len(trimmed) < 2:
            return GeocodingSuggestionsResponse(suggestions=[])
        # Public Nominatim does not permit client-side autocomplete. Suggestions may use
        # only results already cached by an explicit user-submitted search.
        cached = ProviderCacheRepository.get_cached_payload(db, f"nom_search_{trimmed.lower()}")
        if cached is None:
            return GeocodingSuggestionsResponse(suggestions=[])
        search_res = await GeocodingService.search_places(db=db, query=trimmed)
        return GeocodingSuggestionsResponse(suggestions=search_res.places[:min(limit, 10)])

    @staticmethod
    async def reverse_geocode(db: Session, lat: float, lon: float) -> ReverseGeocodeResponse:
        cache_key = f"nom_rev_{lat:.4f}_{lon:.4f}"
        cached = ProviderCacheRepository.get_cached_payload(db, cache_key)

        if cached is not None:
            raw_dto = cached
        else:
            raw_dto = await nominatim_client.reverse(lat=lat, lon=lon)
            if raw_dto:
                ProviderCacheRepository.set_cached_payload(
                    db=db,
                    cache_key=cache_key,
                    provider_name="Nominatim",
                    endpoint_type="reverse",
                    payload=raw_dto,
                    ttl_seconds=settings.PROVIDER_CACHE_TTL_SECONDS,
                )

        if not raw_dto or raw_dto.get("error"):
            return ReverseGeocodeResponse(
                status="SUCCESS",
                display_name=f"Location ({lat:.4f}, {lon:.4f})",
                subtitle="Location details unavailable",
            )

        address = raw_dto.get("address", {})
        display_name = (raw_dto.get("display_name") or "").strip()
        primary_name = (raw_dto.get("name") or "").strip() or address.get("road") or address.get("suburb") or "Location"
        city_state = ", ".join(filter(None, [address.get("city") or address.get("town"), address.get("state")]))

        return ReverseGeocodeResponse(
            status="SUCCESS",
            display_name=f"{primary_name}, {city_state}" if city_state else display_name,
            subtitle=city_state or "OpenStreetMap location",
        )
