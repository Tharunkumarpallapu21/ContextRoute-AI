from unittest.mock import AsyncMock, patch

from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse, RouteStepOut
from app.services.routing_errors import RoutingNoRouteFound, RoutingProviderUnavailable


MOCK_NOMINATIM_SEARCH_PAYLOAD = [
    {
        "place_id": 1029384,
        "lat": "27.1751",
        "lon": "78.0421",
        "name": "Taj Mahal",
        "display_name": "Taj Mahal, Agra, Uttar Pradesh, India",
    }
]

MOCK_NOMINATIM_REVERSE_PAYLOAD = {
    "place_id": 1029384,
    "name": "Taj Mahal",
    "display_name": "Taj Mahal, Agra, Uttar Pradesh, India",
    "address": {"city": "Agra", "state": "Uttar Pradesh"},
}


def _route_response() -> RouteResponse:
    return RouteResponse(
        routes=[
            RouteOut(
                distance_meters=210500.0,
                duration_seconds=12900.0,
                geometry=RouteGeometryOut(
                    type="LineString",
                    coordinates=[(77.2090, 28.6139), (78.0421, 27.1751)],
                ),
                steps=[
                    RouteStepOut(
                        instruction="Continue",
                        name="NH 19",
                        distance_meters=450.0,
                        duration_seconds=60.0,
                        maneuver={"type": "continue"},
                    )
                ],
            )
        ],
        provider="Valhalla",
        estimate_type="static_route_estimate",
        traffic_aware=False,
    )


@patch("app.api.v1.endpoints.routing.calculate_valhalla_routes", new_callable=AsyncMock)
def test_routing_routes_success_with_mock_valhalla(mock_calculate_valhalla, client):
    mock_calculate.return_value = _route_response()
    payload = {
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "alternatives": True,
        "max_alternatives": 2,
    }

    response = client.post("/api/v1/routing/routes", json=payload)

    assert response.status_code == 200
    body = response.json()
    assert body["data"]["provider"] == "Valhalla"
    assert body["data"]["traffic_aware"] is False
    assert len(body["data"]["routes"]) == 1
    assert body["data"]["routes"][0]["distance_meters"] == 210500.0
    assert body["data"]["routes"][0]["geometry"]["coordinates"][0] == [77.209, 28.6139]
    mock_calculate.assert_awaited_once()


