import asyncio
import httpx
import pytest

from app.core.config import settings
from app.services.osrm import (
    RoutingNoRouteFound,
    RoutingProviderUnavailable,
    calculate_routes,
    clear_osrm_cache,
    OSRMCache,
)
from app.schemas.routing import RouteResponse


@pytest.fixture(autouse=True)
def reset_cache():
    clear_osrm_cache()
    yield
    clear_osrm_cache()


def test_calculate_routes_identical_origin_and_destination():
    with pytest.raises(RoutingNoRouteFound, match="same location"):
        asyncio.run(
            calculate_routes(
                origin_latitude=12.9716,
                origin_longitude=77.5946,
                destination_latitude=12.9716,
                destination_longitude=77.5946,
                alternatives=True,
                max_alternatives=2,
            )
        )


def test_calculate_routes_invalid_coordinates():
    with pytest.raises(RoutingProviderUnavailable, match="out of valid geographical bounds"):
        asyncio.run(
            calculate_routes(
                origin_latitude=95.0,
                origin_longitude=77.5946,
                destination_latitude=12.9716,
                destination_longitude=77.5946,
                alternatives=False,
                max_alternatives=0,
            )
        )


def test_calculate_routes_handles_no_route(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")

    def mock_handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"code": "NoRoute", "routes": []})

    transport = httpx.MockTransport(mock_handler)
    with pytest.raises(RoutingNoRouteFound):
        asyncio.run(
            calculate_routes(
                origin_latitude=12.9716,
                origin_longitude=77.5946,
                destination_latitude=13.0000,
                destination_longitude=78.0000,
                alternatives=True,
                max_alternatives=2,
                transport=transport,
            )
        )


def test_calculate_routes_retries_transient_failures_with_bounded_backoff(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")
    calls = 0

    def mock_handler(request: httpx.Request) -> httpx.Response:
        nonlocal calls
        calls += 1
        if calls == 1:
            return httpx.Response(502, text="Bad Gateway")
        if calls == 2:
            return httpx.Response(503, text="Service Unavailable")
        return httpx.Response(
            200,
            json={
                "code": "Ok",
                "routes": [
                    {
                        "distance": 1000.0,
                        "duration": 120.0,
                        "geometry": {"type": "LineString", "coordinates": [[77.5946, 12.9716], [78.0, 13.0]]},
                        "legs": [
                            {
                                "steps": [
                                    {
                                        "name": "MG Road",
                                        "ref": "NH16",
                                        "distance": 1000.0,
                                        "duration": 120.0,
                                        "maneuver": {"type": "depart"},
                                    }
                                ]
                            }
                        ],
                    }
                ],
            },
        )

    transport = httpx.MockTransport(mock_handler)
    result = asyncio.run(
        calculate_routes(
            origin_latitude=12.9716,
            origin_longitude=77.5946,
            destination_latitude=13.0000,
            destination_longitude=78.0000,
            alternatives=False,
            max_alternatives=0,
            transport=transport,
        )
    )
    assert calls == 3
    assert len(result.routes) == 1
    assert result.routes[0].distance_meters == 1000.0
    assert result.routes[0].steps[0].ref == "NH16"


def test_calculate_routes_invalid_geometry(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")

    def mock_handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(
            200,
            json={
                "code": "Ok",
                "routes": [
                    {
                        "distance": 1000.0,
                        "duration": 120.0,
                        "geometry": {"type": "Polygon", "coordinates": []},
                        "legs": [],
                    }
                ],
            },
        )

    transport = httpx.MockTransport(mock_handler)
    with pytest.raises(RoutingProviderUnavailable, match="invalid route geometry"):
        asyncio.run(
            calculate_routes(
                origin_latitude=12.9716,
                origin_longitude=77.5946,
                destination_latitude=13.0000,
                destination_longitude=78.0000,
                alternatives=False,
                max_alternatives=0,
                transport=transport,
            )
        )



def test_osrm_cache_key_includes_endpoint_and_six_decimal_coordinates():
    cache = OSRMCache()
    response = RouteResponse(routes=[], provider="OSRM")
    cache.put(12.971611, 77.594611, 12.980011, 77.600011, True, 2, response, "https://one.example")
    assert cache.get(12.971611, 77.594611, 12.980011, 77.600011, True, 2, "https://one.example") is response
    assert cache.get(12.971611, 77.594611, 12.980011, 77.600011, True, 2, "https://two.example") is None
    assert cache.get(12.971612, 77.594611, 12.980011, 77.600011, True, 2, "https://one.example") is None
