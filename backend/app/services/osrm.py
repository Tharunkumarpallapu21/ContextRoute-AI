import asyncio
import logging
import time
from typing import Any, ClassVar
from urllib.parse import urlparse

import httpx

from app.core.config import settings
from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse, RouteStepOut

logger = logging.getLogger(__name__)


class RoutingProviderUnavailable(Exception):
    pass


class RoutingNoRouteFound(RoutingProviderUnavailable):
    pass


class OSRMCache:
    CACHE_TTL_SECONDS: ClassVar[float] = 30.0
    MAX_CACHE_SIZE: ClassVar[int] = 100

    def __init__(self) -> None:
        self._cache: dict[tuple[float, float, float, float, bool, int], tuple[float, RouteResponse]] = {}
        self._in_flight: dict[tuple[float, float, float, float, bool, int], asyncio.Future[RouteResponse]] = {}
        self._lock = asyncio.Lock()

    def _make_key(
        self,
        orig_lat: float,
        orig_lon: float,
        dest_lat: float,
        dest_lon: float,
        alternatives: bool,
        max_alternatives: int,
    ) -> tuple[float, float, float, float, bool, int]:
        return (
            round(orig_lat, 4),
            round(orig_lon, 4),
            round(dest_lat, 4),
            round(dest_lon, 4),
            alternatives,
            max_alternatives,
        )

    def get(
        self,
        orig_lat: float,
        orig_lon: float,
        dest_lat: float,
        dest_lon: float,
        alternatives: bool,
        max_alternatives: int,
    ) -> RouteResponse | None:
        key = self._make_key(orig_lat, orig_lon, dest_lat, dest_lon, alternatives, max_alternatives)
        if key in self._cache:
            timestamp, cached_res = self._cache[key]
            if time.monotonic() - timestamp < self.CACHE_TTL_SECONDS:
                return cached_res
            del self._cache[key]
        return None

    def put(
        self,
        orig_lat: float,
        orig_lon: float,
        dest_lat: float,
        dest_lon: float,
        alternatives: bool,
        max_alternatives: int,
        response: RouteResponse,
    ) -> None:
        key = self._make_key(orig_lat, orig_lon, dest_lat, dest_lon, alternatives, max_alternatives)
        if len(self._cache) >= self.MAX_CACHE_SIZE:
            oldest_key = min(self._cache.keys(), key=lambda k: self._cache[k][0])
            del self._cache[oldest_key]
        self._cache[key] = (time.monotonic(), response)

    def clear(self) -> None:
        self._cache.clear()
        self._in_flight.clear()


_osrm_cache = OSRMCache()
_osrm_demo_rate_limit_lock = asyncio.Lock()
_osrm_demo_last_request_at = 0.0
_OSRM_DEMO_HOSTS = {"router.project-osrm.org", "routing.openstreetmap.de"}


async def _respect_public_osrm_demo_rate_limit(base_url: str) -> None:
    """The public OSRM demo asks clients not to exceed one request per second."""
    global _osrm_demo_last_request_at
    if urlparse(base_url).hostname not in _OSRM_DEMO_HOSTS:
        return
    async with _osrm_demo_rate_limit_lock:
        elapsed = time.monotonic() - _osrm_demo_last_request_at
        if elapsed < 1.0:
            await asyncio.sleep(1.0 - elapsed)
        _osrm_demo_last_request_at = time.monotonic()


def clear_osrm_cache() -> None:
    _osrm_cache.clear()


async def calculate_routes(
    origin_latitude: float,
    origin_longitude: float,
    destination_latitude: float,
    destination_longitude: float,
    alternatives: bool,
    max_alternatives: int,
    transport: httpx.AsyncBaseTransport | None = None,
) -> RouteResponse:
    if not (-90 <= origin_latitude <= 90 and -180 <= origin_longitude <= 180):
        raise RoutingProviderUnavailable("Origin coordinates are out of valid geographical bounds.")
    if not (-90 <= destination_latitude <= 90 and -180 <= destination_longitude <= 180):
        raise RoutingProviderUnavailable("Destination coordinates are out of valid geographical bounds.")

    # Check identical or near-identical locations (< ~1 meter)
    if abs(origin_latitude - destination_latitude) < 1e-5 and abs(origin_longitude - destination_longitude) < 1e-5:
        zero_geometry = RouteGeometryOut(
            type="LineString",
            coordinates=[(origin_longitude, origin_latitude), (destination_longitude, destination_latitude)],
        )
        zero_step = RouteStepOut(
            instruction="Arrive at destination",
            name="Destination Point",
            distance_meters=0.0,
            duration_seconds=0.0,
            maneuver={"type": "arrive"},
        )
        zero_route = RouteOut(
            distance_meters=0.0,
            duration_seconds=0.0,
            geometry=zero_geometry,
            steps=[zero_step],
        )
        return RouteResponse(routes=[zero_route], provider="OSRM", traffic_aware=False)

    base_url = settings.osrm_base_url
    if base_url is None or not base_url.strip():
        raise RoutingProviderUnavailable("OSRM is not configured.")

    # Check short-lived cache (only when no custom transport is injected for tests)
    if transport is None:
        cached = _osrm_cache.get(
            origin_latitude, origin_longitude, destination_latitude, destination_longitude, alternatives, max_alternatives
        )
        if cached is not None:
            return cached

    key = _osrm_cache._make_key(
        origin_latitude, origin_longitude, destination_latitude, destination_longitude, alternatives, max_alternatives
    )

    async with _osrm_cache._lock:
        if transport is None and key in _osrm_cache._in_flight:
            fut = _osrm_cache._in_flight[key]
            return await fut

        fut = asyncio.get_running_loop().create_future()
        if transport is None:
            _osrm_cache._in_flight[key] = fut

    try:
        res = await _fetch_routes_from_osrm(
            base_url=base_url.rstrip("/"),
            origin_latitude=origin_latitude,
            origin_longitude=origin_longitude,
            destination_latitude=destination_latitude,
            destination_longitude=destination_longitude,
            alternatives=alternatives,
            max_alternatives=max_alternatives,
            transport=transport,
        )
        if transport is None:
            _osrm_cache.put(
                origin_latitude, origin_longitude, destination_latitude, destination_longitude, alternatives, max_alternatives, res
            )
        if not fut.done():
            fut.set_result(res)
        return res
    except Exception as exc:
        if not fut.done():
            fut.set_exception(exc)
            fut.exception()
        raise
    finally:
        async with _osrm_cache._lock:
            _osrm_cache._in_flight.pop(key, None)


async def _fetch_routes_from_osrm(
    base_url: str,
    origin_latitude: float,
    origin_longitude: float,
    destination_latitude: float,
    destination_longitude: float,
    alternatives: bool,
    max_alternatives: int,
    transport: httpx.AsyncBaseTransport | None = None,
) -> RouteResponse:
    coordinates = (
        f"{origin_longitude:.6f},{origin_latitude:.6f};"
        f"{destination_longitude:.6f},{destination_latitude:.6f}"
    )
    alternative_count = max_alternatives if alternatives else 0
    params = {
        "alternatives": str(alternative_count) if alternative_count else "false",
        "overview": "full",
        "geometries": "geojson",
        "steps": "true",
    }

    max_attempts = 2
    response_payload: Any = None

    for attempt in range(1, max_attempts + 1):
        try:
            if transport is None:
                await _respect_public_osrm_demo_rate_limit(base_url)
            async with httpx.AsyncClient(
                timeout=settings.osrm_timeout_seconds,
                follow_redirects=False,
                transport=transport,
            ) as client:
                response = await client.get(
                    f"{base_url}/route/v1/driving/{coordinates}",
                    params=params,
                    headers={"User-Agent": "ContextRouteAI/1.0 (+https://github.com/Tharunkumarpallapu21/New-context-Ai-App)"},
                )

            if response.status_code in (502, 503, 504) and attempt < max_attempts:
                logger.warning(f"OSRM returned HTTP {response.status_code} on attempt {attempt}, retrying...")
                await asyncio.sleep(0.3)
                continue

            try:
                if len(response.content) > 10_000_000:
                    raise RoutingProviderUnavailable("OSRM response exceeded the size limit.")
                response_payload = response.json()
            except ValueError:
                raise RoutingProviderUnavailable("OSRM did not return a usable response.") from None

            if response.status_code in (400, 404):
                if isinstance(response_payload, dict) and response_payload.get("code") in ("NoRoute", "NoSegment"):
                    raise RoutingNoRouteFound("No drivable route found between these locations.")
                msg = response_payload.get("message") if isinstance(response_payload, dict) else None
                raise RoutingProviderUnavailable(f"OSRM calculation failed: {msg or 'Invalid query'}")

            if response.status_code >= 400:
                raise RoutingProviderUnavailable("OSRM did not return a usable response.")

            break
        except (httpx.TimeoutException, httpx.NetworkError, httpx.ConnectError):
            if attempt < max_attempts:
                logger.warning(f"OSRM request failed on attempt {attempt}, retrying...")
                await asyncio.sleep(0.3)
                continue
            raise RoutingProviderUnavailable("OSRM did not return a usable response.") from None
        except httpx.HTTPError:
            raise RoutingProviderUnavailable("OSRM did not return a usable response.") from None

    if response_payload is None:
        raise RoutingProviderUnavailable("OSRM did not return a usable response.")

    if not isinstance(response_payload, dict):
        raise RoutingProviderUnavailable("OSRM could not calculate this route.")

    code = response_payload.get("code")
    if code in ("NoRoute", "NoSegment"):
        raise RoutingNoRouteFound("No drivable route found between these locations.")
    if code != "Ok":
        msg = str(response_payload.get("message") or "OSRM could not calculate this route.")
        raise RoutingProviderUnavailable(f"OSRM could not calculate this route: {msg}")

    raw_routes = response_payload.get("routes")
    if not isinstance(raw_routes, list) or not raw_routes:
        raise RoutingProviderUnavailable("OSRM returned no routes.")

    parsed_routes = [_parse_route(item) for item in raw_routes[: max_alternatives + 1]]
    return RouteResponse(routes=parsed_routes, provider="OSRM", traffic_aware=False)


def _parse_route(raw: Any) -> RouteOut:
    if not isinstance(raw, dict):
        raise RoutingProviderUnavailable("OSRM returned invalid route data.")
    geometry = raw.get("geometry")
    if not isinstance(geometry, dict) or geometry.get("type") != "LineString":
        raise RoutingProviderUnavailable("OSRM returned invalid route geometry.")
    try:
        parsed_geometry = RouteGeometryOut.model_validate(geometry)
    except ValueError:
        raise RoutingProviderUnavailable("OSRM returned invalid route geometry.") from None
    raw_legs = raw.get("legs")
    if not isinstance(raw_legs, list):
        raise RoutingProviderUnavailable("OSRM returned invalid route steps.")

    steps: list[RouteStepOut] = []
    for leg in raw_legs:
        if not isinstance(leg, dict):
            continue
        for raw_step in leg.get("steps", []):
            if not isinstance(raw_step, dict):
                continue
            maneuver = raw_step.get("maneuver")
            steps.append(
                RouteStepOut(
                    instruction=_instruction(maneuver),
                    name=str(raw_step.get("name") or ""),
                    distance_meters=float(raw_step.get("distance") or 0),
                    duration_seconds=float(raw_step.get("duration") or 0),
                    maneuver=maneuver if isinstance(maneuver, dict) else {},
                )
            )

    try:
        distance = float(raw["distance"])
        duration = float(raw["duration"])
    except (KeyError, TypeError, ValueError):
        raise RoutingProviderUnavailable("OSRM returned invalid route metrics.") from None
    if not (0 <= distance <= 50_000_000 and 0 <= duration <= 10_000_000):
        raise RoutingProviderUnavailable("OSRM returned invalid route metrics.")
    return RouteOut(
        distance_meters=distance,
        duration_seconds=duration,
        geometry=parsed_geometry,
        steps=steps,
    )


def _instruction(maneuver: Any) -> str:
    if not isinstance(maneuver, dict):
        return "Continue along the route"
    maneuver_type = str(maneuver.get("type") or "continue").replace("_", " ")
    modifier = str(maneuver.get("modifier") or "").replace("_", " ")
    if maneuver_type == "depart":
        return "Start"
    if maneuver_type == "arrive":
        return "Arrive at your destination"
    return f"{maneuver_type.capitalize()} {modifier}".strip()
