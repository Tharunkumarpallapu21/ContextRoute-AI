from unittest.mock import AsyncMock, patch

from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse, RouteStepOut
from app.services.osrm import RoutingNoRouteFound, RoutingProviderUnavailable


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
        provider="OSRM",
        estimate_type="static_route_estimate",
        traffic_aware=False,
    )


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
def test_routing_routes_success_with_mock_osrm(mock_calculate, client):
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
    assert body["data"]["provider"] == "OSRM"
    assert body["data"]["traffic_aware"] is False
    assert len(body["data"]["routes"]) == 1
    assert body["data"]["routes"][0]["distance_meters"] == 210500.0
    assert body["data"]["routes"][0]["geometry"]["coordinates"][0] == [77.209, 28.6139]
    mock_calculate.assert_awaited_once()


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
def test_routing_no_route_returns_400(mock_calculate, client):
    mock_calculate.side_effect = RoutingNoRouteFound("No drivable route found.")
    payload = {
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
    }

    response = client.post("/api/v1/routing/routes", json=payload)

    assert response.status_code == 400


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
def test_routing_provider_unavailable_returns_503(mock_calculate, client):
    mock_calculate.side_effect = RoutingProviderUnavailable("OSRM unavailable")
    payload = {
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
    }

    response = client.post("/api/v1/routing/routes", json=payload)

    assert response.status_code == 503


@patch("app.repositories.catalog_repository.CatalogRepository.get_destinations", return_value=([], None))
@patch("app.repositories.provider_cache_repository.ProviderCacheRepository.set_cached_payload")
@patch("app.repositories.provider_cache_repository.ProviderCacheRepository.get_cached_payload", return_value=None)
@patch("app.services.nominatim_client.nominatim_client.search", new_callable=AsyncMock)
def test_geocoding_search_is_explicit_and_suggestions_are_cache_only(
    mock_search, mock_get_cache, mock_set_cache, mock_catalog, client
):
    mock_search.return_value = MOCK_NOMINATIM_SEARCH_PAYLOAD

    search_response = client.get("/api/v1/geocoding/search?query=Taj%20Mahal")
    assert search_response.status_code == 200
    search_body = search_response.json()
    assert search_body["status"] == "SUCCESS"
    assert len(search_body["places"]) == 1
    assert search_body["places"][0]["title"] == "Taj Mahal"

    suggestions_response = client.get("/api/v1/geocoding/suggestions?query=Another%20Place&limit=5")
    assert suggestions_response.status_code == 200
    assert suggestions_response.json()["suggestions"] == []
    # Only the explicit /search request may call public Nominatim.
    mock_search.assert_awaited_once()


@patch("app.repositories.provider_cache_repository.ProviderCacheRepository.set_cached_payload")
@patch("app.repositories.provider_cache_repository.ProviderCacheRepository.get_cached_payload", return_value=None)
@patch("app.services.nominatim_client.nominatim_client.reverse", new_callable=AsyncMock)
def test_geocoding_reverse_with_mock(mock_reverse, mock_get_cache, mock_set_cache, client):
    mock_reverse.return_value = MOCK_NOMINATIM_REVERSE_PAYLOAD

    response = client.get("/api/v1/geocoding/reverse?lat=27.1751&lon=78.0421")

    assert response.status_code == 200
    body = response.json()
    assert body["status"] == "SUCCESS"
    assert "Taj Mahal" in body["display_name"]
    mock_reverse.assert_awaited_once()


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
@patch("app.api.v1.endpoints.routing.calculate_valhalla_routes", new_callable=AsyncMock)
def test_valhalla_unavailable_falls_back_to_osrm_with_explicit_limitations(
    mock_valhalla, mock_osrm, client, monkeypatch
):
    from app.api.v1.endpoints.routing import settings

    monkeypatch.setattr(settings, "routing_provider", "valhalla")
    monkeypatch.setattr(settings, "routing_fallback_to_osrm", True)
    mock_valhalla.side_effect = RoutingProviderUnavailable("Valhalla offline")
    mock_osrm.return_value = _route_response()

    response = client.post("/api/v1/routing/routes", json={
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "preferences": {"selected_vehicle": "car", "route_preferences": ["avoid_tolls"]},
    })

    assert response.status_code == 200
    body = response.json()["data"]
    assert body["provider"] == "OSRM"
    assert body["provider_applied_preferences"] == []
    assert any("Valhalla was unavailable" in note for note in body["provider_notes"])
    assert any("avoid_tolls" in note and "not applied" in note for note in body["provider_notes"])
    mock_valhalla.assert_awaited_once()
    mock_osrm.assert_awaited_once()


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
@patch("app.api.v1.endpoints.routing.calculate_valhalla_routes", new_callable=AsyncMock)
def test_valhalla_unavailable_does_not_fallback_for_walking(
    mock_valhalla, mock_osrm, client, monkeypatch
):
    from app.api.v1.endpoints.routing import settings

    monkeypatch.setattr(settings, "routing_provider", "valhalla")
    monkeypatch.setattr(settings, "routing_fallback_to_osrm", True)
    mock_valhalla.side_effect = RoutingProviderUnavailable("Valhalla offline")

    response = client.post("/api/v1/routing/routes", json={
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "preferences": {"selected_vehicle": "walking"},
    })

    assert response.status_code == 503
    mock_valhalla.assert_awaited_once()
    mock_osrm.assert_not_awaited()


@patch("app.api.v1.endpoints.routing.check_valhalla_health", new_callable=AsyncMock)
def test_routing_provider_health_reports_valhalla_readiness(mock_health, client, monkeypatch):
    from app.api.v1.endpoints.routing import settings

    monkeypatch.setattr(settings, "routing_provider", "valhalla")
    monkeypatch.setattr(settings, "routing_fallback_to_osrm", True)
    mock_health.return_value = {
        "configured": True,
        "healthy": True,
        "version": "3.5.1",
        "tileset_last_modified": 1234,
    }

    response = client.get("/api/v1/routing/provider-health")

    assert response.status_code == 200
    body = response.json()
    assert body["provider"] == "Valhalla"
    assert body["healthy"] is True
    assert body["fallback_enabled"] is True
    mock_health.assert_awaited_once()


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
def test_osrm_discloses_that_context_preferences_are_not_applied(mock_osrm, client, monkeypatch):
    from app.api.v1.endpoints.routing import settings

    monkeypatch.setattr(settings, "routing_provider", "osrm")
    mock_osrm.return_value = _route_response()

    response = client.post("/api/v1/routing/routes", json={
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "preferences": {
            "selected_vehicle": "car",
            "selected_purpose": "family_trip",
            "route_preferences": ["avoid_tolls", "avoid_highways"],
            "travelling_with": ["family", "children"],
            "assistance_requirements": ["senior_support"],
        },
    })

    assert response.status_code == 200
    body = response.json()["data"]
    assert body["provider"] == "OSRM"
    assert body["provider_applied_preferences"] == []
    assert any("avoid_tolls" in note and "not applied" in note for note in body["provider_notes"])
    assert any("Journey purpose" in note for note in body["provider_notes"])
    assert any("Traveler composition" in note for note in body["provider_notes"])
    assert any("Assistance requirements" in note for note in body["provider_notes"])
    mock_osrm.assert_awaited_once()


@patch("app.api.v1.endpoints.routing.calculate_routes", new_callable=AsyncMock)
def test_osrm_rejects_non_car_vehicle_profiles(mock_osrm, client, monkeypatch):
    from app.api.v1.endpoints.routing import settings

    monkeypatch.setattr(settings, "routing_provider", "osrm")

    response = client.post("/api/v1/routing/routes", json={
        "origin": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "preferences": {"selected_vehicle": "bus"},
    })

    assert response.status_code == 503
    mock_osrm.assert_not_awaited()
