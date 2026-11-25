from unittest.mock import AsyncMock, patch
from app.core.exceptions import ExternalServiceUnavailableError

MOCK_OSRM_OK_PAYLOAD = {
    "code": "Ok",
    "routes": [
        {
            "distance": 210500.0,
            "duration": 12900.0,
            "geometry": {
                "coordinates": [
                    [77.2090, 28.6139],
                    [78.0421, 27.1751]
                ]
            },
            "legs": [
                {
                    "steps": [
                        {
                            "name": "Radial Road",
                            "ref": "NH 19",
                            "distance": 450.0,
                            "duration": 60.0,
                            "maneuver": {"location": [77.2090, 28.6139]}
                        }
                    ]
                }
            ]
        }
    ]
}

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
    "address": {"city": "Agra", "state": "Uttar Pradesh"}
}


@patch("app.services.osrm_client.osrm_client.get_route", new_callable=AsyncMock)
def test_routing_calculate_success_with_mock_osrm(mock_get_route, client):
    mock_get_route.return_value = MOCK_OSRM_OK_PAYLOAD
    payload = {
        "start": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
        "preferences": {"selected_vehicle": "car"},
    }
    res = client.post("/api/v1/routing/calculate", json=payload)
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "SUCCESS"
    assert len(data["routes"]) == 1
    route = data["routes"][0]
    assert route["distance_km"] == 210.5
    assert route["provenance"] == "ACTUAL_PROVIDER"


@patch("app.services.osrm_client.osrm_client.get_route", new_callable=AsyncMock)
def test_routing_calculate_osrm_timeout_returns_503(mock_get_route, client):
    mock_get_route.side_effect = ExternalServiceUnavailableError("OSRM")
    payload = {
        "start": {"latitude": 28.6139, "longitude": 77.2090},
        "destination": {"latitude": 27.1751, "longitude": 78.0421},
    }
    res = client.post("/api/v1/routing/calculate", json=payload)
    assert res.status_code == 503
    assert res.json()["error"]["code"] == "PROVIDER_UNAVAILABLE"


@patch("app.services.nominatim_client.nominatim_client.search", new_callable=AsyncMock)
def test_geocoding_search_and_suggestions_with_mock(mock_search, client):
    mock_search.return_value = MOCK_NOMINATIM_SEARCH_PAYLOAD

    search_res = client.get("/api/v1/geocoding/search?query=Taj Mahal")
    assert search_res.status_code == 200
    search_data = search_res.json()
    assert search_data["status"] == "SUCCESS"
    assert len(search_data["places"]) == 1
    assert search_data["places"][0]["title"] == "Taj Mahal"

    sug_res = client.get("/api/v1/geocoding/suggestions?query=Taj Mahal&limit=5")
    assert sug_res.status_code == 200
    assert len(sug_res.json()["suggestions"]) == 1


@patch("app.services.nominatim_client.nominatim_client.reverse", new_callable=AsyncMock)
def test_geocoding_reverse_with_mock(mock_reverse, client):
    mock_reverse.return_value = MOCK_NOMINATIM_REVERSE_PAYLOAD

    res = client.get("/api/v1/geocoding/reverse?lat=27.1751&lon=78.0421")
    assert res.status_code == 200
    data = res.json()
    assert data["status"] == "SUCCESS"
    assert "Taj Mahal" in data["display_name"]
