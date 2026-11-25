from typing import Any

import httpx

from app.core.config import settings
from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse, RouteStepOut


class RoutingProviderUnavailable(Exception):
    pass


async def calculate_routes(
    origin_latitude: float,
    origin_longitude: float,
    destination_latitude: float,
    destination_longitude: float,
    alternatives: bool,
    max_alternatives: int,
    transport: httpx.AsyncBaseTransport | None = None,
) -> RouteResponse:
    base_url = settings.osrm_base_url
    if base_url is None:
        raise RoutingProviderUnavailable("OSRM is not configured.")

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

    try:
        async with httpx.AsyncClient(
            timeout=settings.osrm_timeout_seconds,
            follow_redirects=False,
            transport=transport,
        ) as client:
            response = await client.get(
                f"{base_url}/route/v1/driving/{coordinates}",
                params=params,
            )
        response.raise_for_status()
        if len(response.content) > 10_000_000:
            raise RoutingProviderUnavailable("OSRM response exceeded the size limit.")
        payload = response.json()
    except (httpx.HTTPError, ValueError):
        raise RoutingProviderUnavailable("OSRM did not return a usable response.") from None

    if not isinstance(payload, dict) or payload.get("code") != "Ok":
        raise RoutingProviderUnavailable("OSRM could not calculate this route.")
    raw_routes = payload.get("routes")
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
