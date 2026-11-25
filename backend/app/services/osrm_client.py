import asyncio
import logging
import time
from typing import Any, Dict
import httpx
from app.core.config import settings
from app.core.exceptions import ExternalServiceUnavailableError

logger = logging.getLogger(__name__)

class OsrmClient:
    def __init__(self):
        self.base_url = settings.OSRM_BASE_URL.rstrip("/")
        self.timeout = settings.EXTERNAL_PROVIDER_TIMEOUT_SECONDS
        self.user_agent = settings.EXTERNAL_PROVIDER_USER_AGENT
        self._lock = asyncio.Lock()
        self._last_request_time = 0.0

    async def _rate_limit_pace(self):
        """Enforces 1 request/second outbound rate limit for public OSRM server."""
        async with self._lock:
            now = time.time()
            elapsed = now - self._last_request_time
            if elapsed < 1.0:
                await asyncio.sleep(1.0 - elapsed)
            self._last_request_time = time.time()

    async def get_route(
        self,
        start_lat: float,
        start_lon: float,
        dest_lat: float,
        dest_lon: float,
        profile: str = "driving",
    ) -> Dict[str, Any]:
        await self._rate_limit_pace()
        url = (
            f"{self.base_url}/route/v1/{profile}/"
            f"{start_lon:.6f},{start_lat:.6f};{dest_lon:.6f},{dest_lat:.6f}"
            f"?alternatives=true&overview=full&geometries=geojson&steps=true"
        )
        headers = {"User-Agent": self.user_agent}

        try:
            async with httpx.AsyncClient(timeout=self.timeout) as client:
                response = await client.get(url, headers=headers)
                if response.status_code != 200:
                    logger.error("OSRM HTTP %d: %s", response.status_code, response.text)
                    raise ExternalServiceUnavailableError("OSRM")
                return response.json()
        except (httpx.TimeoutException, httpx.RequestError) as err:
            logger.error("OSRM network/timeout error: %s", str(err))
            raise ExternalServiceUnavailableError("OSRM") from err


osrm_client = OsrmClient()
