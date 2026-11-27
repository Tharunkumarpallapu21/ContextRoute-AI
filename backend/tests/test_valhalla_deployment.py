import json
from urllib.parse import parse_qs, urlparse

import pytest

from valhalla.smoke_test import run_route_smoke_tests, wait_for_ready


class FakeResponse:
    def __init__(self, body):
        self.body = json.dumps(body).encode()

    def __enter__(self):
        return self

    def __exit__(self, *_args):
        return False

    def read(self):
        return self.body


def _route_body():
    return {
        "trip": {
            "summary": {"length": 12.5, "time": 900.0},
            "legs": [{"shape": "encoded-polyline", "maneuvers": []}],
        },
        "alternates": [],
    }


def test_readiness_retries_until_graph_tiles_are_available():
    calls = {"count": 0}

    def opener(_url, timeout):
        assert timeout == 5
        calls["count"] += 1
        return FakeResponse(
            {"version": "3.5.1", "has_tiles": False}
            if calls["count"] == 1
            else {"version": "3.5.1", "tileset_last_modified": 1234}
        )

    result = wait_for_ready("http://localhost:8002", timeout_seconds=1, poll_seconds=0, opener=opener)
    assert result["version"] == "3.5.1"
    assert calls["count"] == 2


def test_readiness_does_not_accept_explicit_no_tiles():
    def opener(_url, timeout):
        return FakeResponse({"version": "3.5.1", "has_tiles": False})

    with pytest.raises(RuntimeError, match="has_tiles=false"):
        wait_for_ready("http://localhost:8002", timeout_seconds=0, poll_seconds=0, opener=opener)


def test_route_smoke_tests_call_all_three_live_corridors_and_report_actual_counts():
    requests = []

    def opener(request, timeout):
        assert timeout == 90
        parsed = urlparse(request.full_url)
        payload = json.loads(parse_qs(parsed.query)["json"][0])
        requests.append(payload)
        return FakeResponse(_route_body())

    results = run_route_smoke_tests("http://localhost:8002", opener=opener)
    assert [item["name"] for item in results] == [
        "Bengaluru-Chennai",
        "Hyderabad-Bengaluru",
        "Kochi-Chennai",
    ]
    assert len(requests) == 3
    assert all(request["costing"] == "auto" for request in requests)
    assert all(request["alternates"] == 2 for request in requests)
    assert all(item["alternatives_returned"] == 0 for item in results)
    assert all(item["distance_km"] == 12.5 for item in results)


def test_route_smoke_test_fails_when_geometry_is_missing():
    def opener(_request, timeout):
        return FakeResponse({
            "trip": {"summary": {"length": 1.0, "time": 60.0}, "legs": [{"maneuvers": []}]},
            "alternates": [],
        })

    with pytest.raises(RuntimeError, match="geometry is missing"):
        run_route_smoke_tests("http://localhost:8002", opener=opener)
