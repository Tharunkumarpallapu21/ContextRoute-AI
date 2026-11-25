import asyncio
import logging
import time
from typing import Any, Dict, List, Optional
import httpx
from app.core.config import settings
from app.core.exceptions import ExternalServiceUnavailableError

logger = logging.getLogger(__name__)

class NominatimClient:
    def __init__(self):
        self.base_url = settings.NOMINATIM_BASE_URL.rstrip("/")
        self.timeout = settings.EXTERNAL_PROVIDER_TIMEOUT_SECONDS
        self.user_agent = settings.EXTERNAL_PROVIDER_USER_AGENT
        self._lock = asyncio.Lock()
        self._last_request_time = 0.0

    async def _rate_limit_pace(self):
        """Enforces 1 request/second outbound rate limit for public Nominatim server."""
        async with self._lock:
            now = time.time()
            elapsed = now - self._last_request_time
            if elapsed < 1.0:
                await asyncio.sleep(1.0 - elapsed)
            self._last_request_time = time.time()

    async def search(self, query: str, limit: int = 8) -> List[Dict[str, Any]]:
        if not query or len(query.strip()) < 2:
            return []

        await self._rate_limit_pace()
        url = f"{self.base_url}/search"
        params = {
            "q": query.strip(),
            "format": "jsonv2",
            "countrycodes": "in",
            "addressdetails": "1",
            "limit": str(limit),
        }
        headers = {
            "User-Agent": self.user_agent,
            "Accept-Language": "en-IN,en",
        }

        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.get(url, params=params, headers=headers)
                if response.status_code != 200:
                    logger.error("Nominatim search HTTP %d: %s", response.status_code, response.text)
                    raise ExternalServiceUnavailableError("Nominatim")
                return response.json()
        except (httpx.TimeoutException, httpx.RequestError) as err:
            logger.error("Nominatim search network/timeout error: %s", str(err))
            raise ExternalServiceUnavailableError("Nominatim") from err

    async def reverse(self, lat: float, lon: float) -> Dict[str, Any]:
        await self._rate_limit_pace()
        url = f"{self.base_url}/reverse"
        params = {
            "lat": f"{lat:.6f}",
            "lon": f"{lon:.6f}",
            "format": "jsonv2",
            "addressdetails": "1",
        }
        headers = {
            "User-Agent": self.user_agent,
            "Accept-Language": "en-IN,en",
        }

        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.get(url, params=params, headers=headers)
                if response.status_code != 200:
                    logger.error("Nominatim reverse HTTP %d: %s", response.status_code, response.text)
                    raise ExternalServiceUnavailableError("Nominatim")
                return response.json()
        except (httpx.TimeoutException, httpx.RequestError) as err:
            logger.error("Nominatim reverse network/timeout error: %s", str(err))
            raise ExternalServiceUnavailableError("Nominatim") from err


nominatim_client = NominatimClient()
