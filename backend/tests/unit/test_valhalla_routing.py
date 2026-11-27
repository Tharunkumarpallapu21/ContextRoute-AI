import json
import httpx
import pytest

from app.services.valhalla import build_valhalla_request, calculate_valhalla_routes, decode_polyline6, parse_valhalla_response


def _shape() -> str:
    values = [12971600, 77594600, 8400, 5400]
    encoded = []
    for value in values:
        value = ~(value << 1) if value < 0 else value << 1
        while value >= 0x20:
            encoded.append(chr((0x20 | (value & 0x1F)) + 63))
            value >>= 5
        encoded.append(chr(value + 63))
    return "".join(encoded)


def _payload() -> dict:
    return {"trip": {"summary": {"length": 1.5, "time": 180.0}, "legs": [{
        "shape": _shape(), "maneuvers": [{"instruction": "Turn left onto Main Road.",
        "length": 1.5, "time": 180.0, "begin_shape_index": 0, "type": 1,
        "street_names": ["Main Road"]}]}]}, "alternates": []}


def test_valhalla_vehicle_and_supported_preferences_change_provider_request():
    payload, costing, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_vehicle":"heavy_vehicle","route_preferences":["avoid_highways","avoid_tolls","avoid_traffic"],
         "selected_purpose":"family_trip","travelling_with":["seniors"],"assistance_requirements":["pregnancy_support"]})
    assert costing == "truck"
    assert payload["costing"] == "truck"
    assert payload["costing_options"]["truck"]["use_highways"] == 0.0
    assert payload["costing_options"]["truck"]["use_tolls"] == 0.0
    assert payload["alternates"] == 2
    assert applied == ["avoid_highways","avoid_tolls"]
    assert any("actual height" in note for note in notes)
    assert any("Journey purpose" in note for note in notes)
    assert any("live traffic" in note for note in notes)


def test_walking_accessibility_uses_wheelchair_costing_with_explicit_limit():
    payload, costing, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_vehicle":"walking","route_preferences":["accessibility_support"]})
    assert costing == "pedestrian"
    assert payload["costing_options"]["pedestrian"]["type"] == "wheelchair"
    assert applied == []
    assert any("does not verify step-free access" in note for note in notes)


def test_polyline6_and_route_response_preserve_geometry_and_maneuvers():
    assert len(decode_polyline6(_shape())) == 2
    response = parse_valhalla_response(_payload(),"auto",["avoid_highways"],[])
    assert response.provider == "Valhalla"
    assert response.profile_used == "auto"
    assert response.provider_applied_preferences == ["avoid_highways"]
    assert len(response.routes) == 1
    assert len(response.routes[0].geometry.coordinates) == 2
    assert response.routes[0].distance_meters == 1500.0
    assert response.routes[0].steps[0].instruction == "Turn left onto Main Road."


@pytest.mark.asyncio
async def test_http_adapter_sends_real_costing_request_and_parses_provider_response(monkeypatch):
    monkeypatch.setattr("app.services.valhalla.settings.valhalla_base_url","https://valhalla.example.test")
    seen = {}
    async def handler(request: httpx.Request) -> httpx.Response:
        seen["payload"] = json.loads(request.url.params["json"])
        return httpx.Response(200,json=_payload())
    result = await calculate_valhalla_routes(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_vehicle":"two_wheeler","route_preferences":["avoid_highways"]},
        transport=httpx.MockTransport(handler))
    assert result.provider == "Valhalla"
    assert seen["payload"]["costing"] == "motor_scooter"
    assert seen["payload"]["costing_options"]["motor_scooter"]["use_highways"] == 0.0
    assert result.provider_applied_preferences == ["avoid_highways"]


def test_purpose_and_traveler_preferences_are_not_claimed_as_applied():
    _, _, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_purpose":"family_trip","travelling_with":["seniors","children"]})
    assert applied == []
    assert any("Journey purpose was recorded but is not a Valhalla costing input" in note for note in notes)
    assert any("Traveler context" in note and "was recorded" in note for note in notes)


@pytest.mark.asyncio
async def test_valhalla_health_probe_requires_a_valid_status_and_loaded_tiles(monkeypatch):
    monkeypatch.setattr("app.services.valhalla.settings.valhalla_base_url", "https://valhalla.example.test")

    async def healthy_handler(request: httpx.Request) -> httpx.Response:
        assert request.url.path == "/status"
        return httpx.Response(200, json={"version": "3.5.1", "tileset_last_modified": 1234})

    healthy = await __import__("app.services.valhalla", fromlist=["check_valhalla_health"]).check_valhalla_health(
        transport=httpx.MockTransport(healthy_handler)
    )
    assert healthy["configured"] is True
    assert healthy["healthy"] is True
    assert healthy["version"] == "3.5.1"

    async def no_tiles_handler(request: httpx.Request) -> httpx.Response:
        return httpx.Response(200, json={"version": "3.5.1", "has_tiles": False})

    not_ready = await __import__("app.services.valhalla", fromlist=["check_valhalla_health"]).check_valhalla_health(
        transport=httpx.MockTransport(no_tiles_handler)
    )
    assert not_ready["healthy"] is False
    assert "no routing tiles" in not_ready["reason"].lower()
