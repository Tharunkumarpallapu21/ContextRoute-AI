import asyncio
import json
import httpx
from pydantic import SecretStr
from app.core.config import settings
from app.repositories.provider_cache_repository import ProviderCacheRepository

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
    assert response.graph_version == settings.valhalla_graph_version
    assert response.profile_used == "auto"
    assert response.provider_applied_preferences == ["avoid_highways"]
    assert len(response.routes) == 1
    assert len(response.routes[0].geometry.coordinates) == 2
    assert response.routes[0].distance_meters == 1500.0
    assert response.routes[0].steps[0].instruction == "Turn left onto Main Road."


def test_http_adapter_sends_real_costing_request_and_parses_provider_response(monkeypatch):
    monkeypatch.setattr("app.services.valhalla.settings.valhalla_base_url","https://valhalla.example.test")
    seen = {}
    async def handler(request: httpx.Request) -> httpx.Response:
        seen["payload"] = json.loads(request.url.params["json"])
        return httpx.Response(200,json=_payload())
    async def run():
        return await calculate_valhalla_routes(12.9716,77.5946,12.98,77.6,True,2,
            {"selected_vehicle":"two_wheeler","route_preferences":["avoid_highways"]},
            transport=httpx.MockTransport(handler))
    result = asyncio.run(run())
    assert result.provider == "Valhalla"
    assert seen["payload"]["costing"] == "motor_scooter"
    assert seen["payload"]["costing_options"]["motor_scooter"]["use_highways"] == 0.0
    assert result.provider_applied_preferences == ["avoid_highways"]


def test_purpose_and_traveler_preferences_are_not_claimed_as_applied():
    _, _, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_purpose":"family_trip","travelling_with":["seniors","children"]})
    assert applied == []
    assert any("Journey purpose was recorded but is not a Valhalla costing input" in note for note in notes)
    assert any("Traveler context children, seniors was recorded" in note for note in notes)



def test_taxi_profile_applies_supported_highway_and_toll_costing():
    payload, costing, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_vehicle":"taxi","route_preferences":["avoid_highways","avoid_tolls"]})
    assert costing == "taxi"
    assert payload["costing_options"]["taxi"]["use_highways"] == 0.0
    assert payload["costing_options"]["taxi"]["use_tolls"] == 0.0
    assert applied == ["avoid_highways","avoid_tolls"]
    assert not any("taxi costing profile does not expose" in note for note in notes)
    assert any("soft" in note.lower() and "guarantee" in note.lower() for note in notes)


def test_pedestrian_senior_pregnancy_and_night_context_change_costing_options():
    payload, costing, applied, notes = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,
        {"selected_vehicle":"walking","selected_purpose":"night_travel",
         "travelling_with":["seniors"],"assistance_requirements":["pregnancy_support"]})
    assert costing == "pedestrian"
    options = payload["costing_options"]["pedestrian"]
    assert options["use_hills"] == 0.0
    assert options["step_penalty"] == 300.0
    assert options["use_lit"] == 1.0
    assert applied == []
    assert any("flatter routes and fewer mapped steps" in note for note in notes)
    assert any("use_lit=1" in note for note in notes)
    assert not any("Traveler context seniors" in note for note in notes)
    assert not any("pregnancy_support was recorded but is not applied" in note for note in notes)



def test_valhalla_retries_transient_gateway_errors_with_bounded_backoff(monkeypatch):
    monkeypatch.setattr("app.services.valhalla.settings.valhalla_base_url", "https://valhalla.example.test")
    calls = {"count": 0}
    async def handler(request: httpx.Request) -> httpx.Response:
        calls["count"] += 1
        if calls["count"] == 1:
            return httpx.Response(503, json={"status_message": "temporarily unavailable"})
        if calls["count"] == 2:
            return httpx.Response(502, json={"status_message": "bad gateway"})
        return httpx.Response(200, json=_payload())
    async def run():
        return await calculate_valhalla_routes(12.9716,77.5946,12.98,77.6,True,2,
            {"selected_vehicle":"car"},transport=httpx.MockTransport(handler))
    result = asyncio.run(run())
    assert calls["count"] == 3
    assert result.provider == "Valhalla"



def test_valhalla_cache_key_includes_canonical_full_preferences_and_endpoint():
    from app.services.valhalla import _valhalla_cache_key, build_valhalla_request
    payload, _, _, _ = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,{})
    first = _valhalla_cache_key("https://valhalla.example.test", payload, {
        "selected_purpose":"family_trip", "travelling_with":["children","seniors"],
        "route_preferences":["avoid_tolls","avoid_highways"]})
    reordered = _valhalla_cache_key("https://valhalla.example.test/", payload, {
        "route_preferences":["avoid_highways","avoid_tolls"], "travelling_with":["seniors","children"],
        "selected_purpose":"family_trip"})
    different_context = _valhalla_cache_key("https://valhalla.example.test", payload, {
        "selected_purpose":"tourism", "travelling_with":["children","seniors"],
        "route_preferences":["avoid_tolls","avoid_highways"]})
    different_endpoint = _valhalla_cache_key("https://other.example.test", payload, {
        "selected_purpose":"family_trip", "travelling_with":["children","seniors"],
        "route_preferences":["avoid_tolls","avoid_highways"]})
    assert first == reordered
    assert first != different_context
    assert first != different_endpoint


def test_valhalla_cache_identity_changes_with_graph_and_engine_version(monkeypatch):
    from app.services.valhalla import _valhalla_cache_key
    payload, _, _, _ = build_valhalla_request(12.9716,77.5946,12.98,77.6,True,2,{})
    monkeypatch.setattr(settings, "valhalla_engine_version", "3.9.3")
    first = _valhalla_cache_key("https://valhalla.example.test", payload, {}, "southern-20261126")
    other_graph = _valhalla_cache_key("https://valhalla.example.test", payload, {}, "southern-20261127")
    monkeypatch.setattr(settings, "valhalla_engine_version", "3.9.4")
    other_engine = _valhalla_cache_key("https://valhalla.example.test", payload, {}, "southern-20261126")
    assert first != other_graph
    assert first != other_engine


def test_persistent_route_cache_hit_returns_cached_valhalla_result(monkeypatch):
    from app.services.valhalla import calculate_valhalla_routes
    monkeypatch.setattr(settings, "valhalla_base_url", "https://valhalla.example.test")
    cached = parse_valhalla_response(_payload(), "auto", [], []).model_dump(mode="json")
    calls = {"count": 0}

    def get_cached_payload(db, cache_key):
        calls["count"] += 1
        return cached

    monkeypatch.setattr(ProviderCacheRepository, "get_cached_payload", staticmethod(get_cached_payload))

    async def run():
        return await calculate_valhalla_routes(
            12.9716, 77.5946, 12.98, 77.6, True, 2, {}, db=object()
        )

    result = asyncio.run(run())
    assert calls["count"] == 1
    assert result.provider == "Valhalla"
    assert result.is_cached is True


def test_force_refresh_bypasses_persistent_cache_and_uses_authenticated_backend_request(monkeypatch):
    from app.services.valhalla import calculate_valhalla_routes
    monkeypatch.setattr(settings, "valhalla_base_url", "https://valhalla.example.test")
    monkeypatch.setattr(settings, "valhalla_api_token", SecretStr("t" * 40))
    cache_reads = {"count": 0}
    seen = {}

    def fail_if_cache_read(db, cache_key):
        cache_reads["count"] += 1
        raise AssertionError("force_refresh must bypass persistent cache reads")

    monkeypatch.setattr(ProviderCacheRepository, "get_cached_payload", staticmethod(fail_if_cache_read))

    async def handler(request: httpx.Request) -> httpx.Response:
        seen["authorization"] = request.headers.get("authorization")
        seen["path"] = request.url.path
        return httpx.Response(200, json=_payload())

    async def run():
        return await calculate_valhalla_routes(
            12.9716, 77.5946, 12.98, 77.6, True, 2, {},
            transport=httpx.MockTransport(handler), db=object(), force_refresh=True,
        )

    result = asyncio.run(run())
    assert result.provider == "Valhalla"
    assert cache_reads["count"] == 0
    assert seen["authorization"] == "Bearer " + "t" * 40
    assert seen["path"] == "/route"


def test_route_parser_keeps_only_primary_and_provider_returned_alternatives():
    payload = _payload()
    alternate_one = _payload()["trip"]
    alternate_one["summary"] = {"length": 2.1, "time": 240.0}
    alternate_two = _payload()["trip"]
    alternate_two["summary"] = {"length": 2.8, "time": 300.0}
    payload["alternates"] = [{"trip": alternate_one}, {"trip": alternate_two}]
    result = parse_valhalla_response(payload, "auto", [], [])
    assert len(result.routes) == 3
    assert [route.distance_meters for route in result.routes] == [1500.0, 2100.0, 2800.0]


def test_route_parser_accepts_fewer_alternatives_and_never_synthesizes_missing_routes():
    payload = _payload()
    payload["alternates"] = [{"trip": _payload()["trip"]}]
    result = parse_valhalla_response(payload, "auto", [], [])
    assert len(result.routes) == 2


def test_route_parser_reports_zero_routes_as_no_route():
    from app.services.routing_errors import RoutingNoRouteFound
    import pytest
    with pytest.raises(RoutingNoRouteFound):
        parse_valhalla_response({"status_message": "No route found"}, "auto", [], [])


def test_route_parser_rejects_all_malformed_provider_alternatives():
    from app.services.routing_errors import RoutingProviderUnavailable
    import pytest
    with pytest.raises(RoutingProviderUnavailable):
        parse_valhalla_response({"trip": {"summary": {}, "legs": []}, "alternates": []}, "auto", [], [])


def test_concurrent_identical_route_requests_share_one_provider_call(monkeypatch):
    from app.services import valhalla

    monkeypatch.setattr(settings, "valhalla_base_url", "https://singleflight.example.test")
    calls = {"count": 0}
    original_client = httpx.AsyncClient

    async def handler(request: httpx.Request) -> httpx.Response:
        calls["count"] += 1
        await asyncio.sleep(0.05)
        return httpx.Response(200, json=_payload())

    def client_factory(*args, **kwargs):
        kwargs["transport"] = httpx.MockTransport(handler)
        return original_client(*args, **kwargs)

    monkeypatch.setattr(valhalla.httpx, "AsyncClient", client_factory)

    async def run():
        with valhalla._cache_lock:
            valhalla._cache.clear()
        first, second = await asyncio.gather(
            calculate_valhalla_routes(12.1111, 77.2222, 12.3333, 77.4444, True, 2, {}),
            calculate_valhalla_routes(12.1111, 77.2222, 12.3333, 77.4444, True, 2, {}),
        )
        return first, second

    first, second = asyncio.run(run())
    assert calls["count"] == 1
    assert {first.is_cached, second.is_cached} == {False, True}


def test_valhalla_road_quality_preference_excludes_mapped_unpaved_roads_for_motorized_profiles():
    payload, costing, applied, notes = build_valhalla_request(
        12.9716, 77.5946, 12.98, 77.6, True, 2,
        {"selected_vehicle": "car", "route_preferences": ["better_road_quality"]},
    )
    assert costing == "auto"
    assert payload["costing_options"]["auto"]["exclude_unpaved"] is True
    assert "better_road_quality" in applied
    assert any("OSM-tagged unpaved" in note for note in notes)


def test_valhalla_does_not_apply_unpaved_vehicle_option_to_pedestrian_costing():
    payload, costing, applied, notes = build_valhalla_request(
        12.9716, 77.5946, 12.98, 77.6, True, 2,
        {"selected_vehicle": "walking", "route_preferences": ["better_road_quality"]},
    )
    assert costing == "pedestrian"
    assert "better_road_quality" not in applied
    assert "costing_options" not in payload
    assert any("not a pedestrian costing option" in note for note in notes)
