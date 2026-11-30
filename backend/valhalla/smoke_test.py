"""Live Valhalla deployment smoke checks; no canned route data is used here."""
from __future__ import annotations

import argparse
import json
import os
import time
import urllib.error
import urllib.parse
import urllib.request
from collections.abc import Callable
from typing import Any

def _authorized_target(url: str, api_token: str | None) -> str | urllib.request.Request:
    """Attach the proxy bearer token without logging or exposing it in CLI arguments."""
    if not api_token:
        return url
    return urllib.request.Request(url, headers={"Authorization": f"Bearer {api_token}"})


SOUTHERN_ZONE_ROUTES = (
    ("Bengaluru-Chennai", (12.9716, 77.5946), (13.0827, 80.2707)),
    ("Hyderabad-Bengaluru", (17.3850, 78.4867), (12.9716, 77.5946)),
    ("Kochi-Chennai", (9.9312, 76.2673), (13.0827, 80.2707)),
)


def wait_for_ready(
    base_url: str,
    timeout_seconds: int = 1800,
    poll_seconds: int = 5,
    opener: Callable[..., Any] = urllib.request.urlopen,
    api_token: str | None = None,
) -> dict[str, Any]:
    """Wait for /status; an explicit has_tiles=false is never considered ready."""
    deadline = time.monotonic() + timeout_seconds
    last_error = "not started"
    while time.monotonic() < deadline:
        try:
            status_url = f"{base_url.rstrip('/')}/status"
            target = _authorized_target(status_url, api_token)
            with opener(target, timeout=5) as response:
                body = json.loads(response.read().decode("utf-8"))
            if not isinstance(body, dict):
                raise ValueError("/status returned a non-object JSON response")
            if body.get("has_tiles") is False:
                raise RuntimeError("Valhalla reports has_tiles=false; graph build is incomplete")
            return body
        except (OSError, ValueError, RuntimeError, urllib.error.URLError) as exc:
            last_error = str(exc)
            if poll_seconds:
                time.sleep(poll_seconds)
    raise RuntimeError(f"Valhalla did not become ready within {timeout_seconds}s: {last_error}")


def _route_payload(origin: tuple[float, float], destination: tuple[float, float]) -> dict[str, Any]:
    return {
        "locations": [
            {"lat": origin[0], "lon": origin[1], "type": "break"},
            {"lat": destination[0], "lon": destination[1], "type": "break"},
        ],
        "costing": "auto",
        "directions_type": "instructions",
        "units": "kilometers",
        "alternates": 2,
    }


def run_route_smoke_tests(
    base_url: str,
    opener: Callable[..., Any] = urllib.request.urlopen,
    api_token: str | None = None,
) -> list[dict[str, Any]]:
    """Call Valhalla for three real corridors and validate route metrics and geometry."""
    results: list[dict[str, Any]] = []
    for name, origin, destination in SOUTHERN_ZONE_ROUTES:
        payload = _route_payload(origin, destination)
        query = urllib.parse.urlencode({"json": json.dumps(payload, separators=(",", ":"))})
        headers = {"User-Agent": "ContextRouteAI-Valhalla-SmokeTest/1.0"}
        if api_token:
            headers["Authorization"] = f"Bearer {api_token}"
        request = urllib.request.Request(
            f"{base_url.rstrip('/')}/route?{query}",
            headers=headers,
        )
        with opener(request, timeout=90) as response:
            body = json.loads(response.read().decode("utf-8"))

        trip = body.get("trip") if isinstance(body, dict) else None
        summary = trip.get("summary") if isinstance(trip, dict) else None
        legs = trip.get("legs") if isinstance(trip, dict) else None
        if not isinstance(summary, dict) or not isinstance(legs, list) or not legs:
            detail = body.get("status_message") or body.get("error") if isinstance(body, dict) else None
            raise RuntimeError(f"{name} smoke test failed: {detail or 'missing trip summary/legs'}")
        if not any(
            isinstance(leg, dict) and isinstance(leg.get("shape"), str) and leg["shape"]
            for leg in legs
        ):
            raise RuntimeError(f"{name} smoke test failed: route geometry is missing")

        try:
            distance_km = float(summary["length"])
            duration_seconds = float(summary["time"])
        except (KeyError, TypeError, ValueError) as exc:
            raise RuntimeError(f"{name} smoke test failed: invalid route metrics") from exc
        if not (distance_km > 0 and duration_seconds > 0):
            raise RuntimeError(f"{name} smoke test failed: distance and ETA must be positive")

        alternates = body.get("alternates") or []
        alternate_count = sum(
            1 for item in alternates
            if isinstance(item, dict) and isinstance(item.get("trip"), dict)
        )
        result = {
            "name": name,
            "distance_km": distance_km,
            "duration_seconds": duration_seconds,
            "alternatives_returned": alternate_count,
        }
        results.append(result)
        print(
            f"PASS {name}: {distance_km:.1f} km, {duration_seconds / 60:.1f} min, "
            f"{alternate_count} provider-returned alternative(s)"
        )
    return results


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--base-url", default="http://127.0.0.1:8002")
    parser.add_argument("--startup-timeout-seconds", type=int, default=1800)
    args = parser.parse_args()
    api_token = os.environ.get("VALHALLA_API_TOKEN")
    status = wait_for_ready(
        args.base_url,
        timeout_seconds=args.startup_timeout_seconds,
        api_token=api_token,
    )
    print("Valhalla /status is reachable:")
    print(json.dumps(status, indent=2))
    run_route_smoke_tests(args.base_url, api_token=api_token)
    print("All three live Valhalla route smoke tests passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
