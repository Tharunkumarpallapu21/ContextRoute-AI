import asyncio
import httpx
import pytest

from app.core.config import settings
from app.services.osrm import (
    RoutingNoRouteFound,
    RoutingProviderUnavailable,
    calculate_routes,
    clear_osrm_cache,
)


@pytest.fixture(autouse=True)
def reset_cache():
    clear_osrm_cache()
    yield
    clear_osrm_cache()


def test_calculate_routes_identical_origin_and_destination(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")
    result = asyncio.run(
        calculate_routes(
            origin_latitude=12.9716,
            origin_longitude=77.5946,
            destination_latitude=12.9716,
            destination_longitude=77.5946,
            alternatives=True,
            max_alternatives=2,
        )
    )
    assert len(result.routes) == 1
    assert result.routes[0].distance_meters == 0.0
    assert result.routes[0].duration_seconds == 0.0
    assert result.routes[0].steps[0].instruction == "Arrive at destination"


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


def test_calculate_routes_handles_transient_502_with_retry(monkeypatch):
    monkeypatch.setattr(settings, "osrm_base_url", "https://routing.example")
    calls = 0

    def mock_handler(request: httpx.Request) -> httpx.Response:
        nonlocal calls
        calls += 1
        if calls == 1:
            return httpx.Response(502, text="Bad Gateway")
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
    assert calls == 2
    assert len(result.routes) == 1
    assert result.routes[0].distance_meters == 1000.0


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
