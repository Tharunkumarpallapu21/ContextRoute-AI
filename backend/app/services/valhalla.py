"""Exclusive Valhalla routing adapter used by the ContextRoute backend."""
import asyncio
import hashlib
import json
import logging
import math
import threading
import time
import weakref
from typing import Any

import httpx

from app.core.config import settings
from app.schemas.routing import RouteGeometryOut, RouteOut, RouteResponse, RouteStepOut
from app.services.routing_errors import RoutingNoRouteFound, RoutingProviderUnavailable
from app.repositories.provider_cache_repository import ProviderCacheRepository
from sqlalchemy.orm import Session

logger = logging.getLogger(__name__)
_CACHE_MAX_ITEMS = 100
_cache: dict[str, tuple[float, RouteResponse]] = {}
_cache_lock = threading.RLock()
_route_lock_registry: weakref.WeakValueDictionary[tuple[int, str], asyncio.Lock] = weakref.WeakValueDictionary()
_route_lock_registry_guard = threading.Lock()


def _route_lock_for_key(cache_key: str) -> asyncio.Lock:
    registry_key = (id(asyncio.get_running_loop()), cache_key)
    with _route_lock_registry_guard:
        lock = _route_lock_registry.get(registry_key)
        if lock is None:
            lock = asyncio.Lock()
            _route_lock_registry[registry_key] = lock
        return lock


def build_valhalla_request(origin_latitude: float, origin_longitude: float,
    destination_latitude: float, destination_longitude: float, alternatives: bool,
    max_alternatives: int, preferences: dict[str, Any] | None = None
) -> tuple[dict[str, Any], str, list[str], list[str]]:
    prefs = preferences or {}
    vehicle = str(prefs.get("selected_vehicle") or "car").lower()
    costing_by_vehicle = {
        "two_wheeler": "motor_scooter", "car": "auto", "auto": "auto",
        "taxi": "taxi", "bus": "bus", "suv": "auto",
        "heavy_vehicle": "truck", "walking": "pedestrian",
    }
    costing = costing_by_vehicle.get(vehicle)
    if costing is None:
        raise RoutingProviderUnavailable("Unsupported vehicle profile requested.")

    selected = set(prefs.get("route_preferences") or [])
    costing_options: dict[str, Any] = {}
    applied: list[str] = []
    notes: list[str] = []
    assistance = set(prefs.get("assistance_requirements") or [])
    travelers = set(prefs.get("travelling_with") or [])
    purpose = prefs.get("selected_purpose")
    if costing == "pedestrian":
        pedestrian_options: dict[str, Any] = {}
        wheelchair_requested = "accessibility_support" in selected or "accessibility" in assistance
        if wheelchair_requested:
            pedestrian_options["type"] = "wheelchair"
            notes.append("Valhalla pedestrian wheelchair costing was requested. This changes routing defaults only; it does not verify step-free access, curb ramps, lifts or accessible facilities.")
        mobility_context = bool(
            assistance.intersection({"mobility_support", "senior_support", "pregnancy_support"})
            or "seniors" in travelers
        )
        if mobility_context:
            pedestrian_options["use_hills"] = 0.0
            if not wheelchair_requested:
                pedestrian_options["step_penalty"] = 300.0
            notes.append("Valhalla pedestrian costing applied a soft preference for flatter routes and fewer mapped steps for senior/mobility context. This depends on available elevation and OSM step tags and is not a medical, gradient or step-free guarantee.")
        if purpose == "night_travel":
            pedestrian_options["use_lit"] = 1.0
            notes.append("Valhalla pedestrian costing applied use_lit=1 for night travel. This depends on OSM lighting tags and does not guarantee lighting or personal safety.")
        if pedestrian_options:
            costing_options["pedestrian"] = pedestrian_options
    elif costing in {"auto", "bus", "taxi", "truck", "motor_scooter"}:
        # Valhalla's AutoCostingOptions schema is shared by auto, bus, taxi and
        # truck; motor_scooter also exposes use_highways/use_tolls.
        options: dict[str, Any] = {}
        if "avoid_highways" in selected:
            options["use_highways"] = 0.0
            applied.append("avoid_highways")
        if "avoid_tolls" in selected:
            options["use_tolls"] = 0.0
            applied.append("avoid_tolls")
        if "better_road_quality" in selected and costing in {"auto", "bus", "taxi", "truck", "motor_scooter"}:
            options["exclude_unpaved"] = True
            applied.append("better_road_quality")
            notes.append("Valhalla excludes OSM-tagged unpaved segments where mapped; missing or inaccurate surface tags and potholes/roughness are not detected by this option.")
        if options:
            costing_options[costing] = options

    payload: dict[str, Any] = {
        "locations": [
            {"lat": origin_latitude, "lon": origin_longitude, "type": "break"},
            {"lat": destination_latitude, "lon": destination_longitude, "type": "break"},
        ],
        "costing": costing, "directions_type": "instructions",
        "units": "kilometers", "language": "en-US",
        "alternates": min(max(max_alternatives, 0), 2) if alternatives else 0,
    }
    if costing_options:
        payload["costing_options"] = costing_options

    if vehicle == "heavy_vehicle":
        notes.append("Valhalla truck costing checks mapped truck access and default/configured vehicle dimensions. ContextRoute does not collect this vehicle's actual height, width, length or weight; confirm restrictions for the specific vehicle.")
    elif vehicle == "two_wheeler":
        notes.append("Valhalla motor_scooter costing uses mapped motor-scooter access tags; it is not a legal road-access guarantee for every two-wheeler.")
    elif vehicle == "auto":
        notes.append("The selected auto-rickshaw context maps to Valhalla's generic auto profile; this integration has no dedicated three-wheeler costing profile.")
    elif vehicle == "suv":
        notes.append("SUV context maps to Valhalla's generic auto profile; no SUV-specific dimensions or clearance constraints were supplied.")

    if purpose and not (purpose == "night_travel" and costing == "pedestrian"):
        notes.append("Journey purpose was recorded but is not a Valhalla costing input and did not affect route selection.")
    supported_pedestrian_assistance = {"accessibility", "mobility_support", "senior_support", "pregnancy_support"}
    supported_travelers = {"seniors"} if costing == "pedestrian" else set()
    unsupported_travelers = travelers - supported_travelers
    if unsupported_travelers:
        notes.append("Traveler context " + ", ".join(sorted(unsupported_travelers)) + " was recorded but has no validated traveler-specific route/facility costing input.")
    unsupported_assistance = assistance - (supported_pedestrian_assistance if costing == "pedestrian" else set())
    if unsupported_assistance:
        notes.append("Assistance context " + ", ".join(sorted(unsupported_assistance)) + " was recorded but is not applied by this Valhalla costing profile.")
    if "accessibility_support" in selected and costing != "pedestrian":
        notes.append("Accessibility preference was recorded but this vehicle profile has no verified accessibility routing dataset.")
    if "avoid_traffic" in selected:
        notes.append("No live traffic feed is configured; traffic avoidance did not affect route selection.")
    if "avoid_low_clearance_roads" in selected:
        notes.append("No verified bridge/road clearance dataset or user vehicle dimensions are configured; low-clearance avoidance did not affect route selection.")
    if "better_road_quality" in selected and costing == "pedestrian":
        notes.append("Unpaved-road exclusion is not a pedestrian costing option; road-quality preference did not affect this route.")
    if "consider_community_reports" in selected:
        notes.append("Community reports are not supplied to Valhalla costing and do not affect route selection; consult their separately labelled status and freshness.")
    if "avoid_highways" in selected and costing == "pedestrian":
        notes.append("Highway avoidance is not exposed as a pedestrian costing control and did not affect this route.")
    if "avoid_tolls" in selected and costing == "pedestrian":
        notes.append("Toll avoidance is not exposed as a pedestrian costing control and did not affect this route.")
    if applied:
        notes.append("Valhalla highway/toll avoidance uses soft costing preferences; they reduce willingness but do not guarantee exclusion.")
    notes.append("Valhalla route responses do not expose the OSM graph/tile update timestamp; the underlying map-data freshness cannot be verified from this response.")
    notes.append("Toll, highway and rough-surface flags are derived from OSM graph tags and may be incomplete; they are not official road-condition verification.")
    return payload, costing, sorted(set(applied)), notes


def _canonical_preferences(preferences: dict[str, Any] | None) -> dict[str, Any]:
    prefs = preferences or {}
    return {
        "selected_vehicle": prefs.get("selected_vehicle"),
        "selected_purpose": prefs.get("selected_purpose"),
        "route_preferences": sorted(set(prefs.get("route_preferences") or [])),
        "travelling_with": sorted(set(prefs.get("travelling_with") or [])),
        "assistance_requirements": sorted(set(prefs.get("assistance_requirements") or [])),
    }


def _valhalla_cache_key(base_url: str, request_payload: dict[str, Any], preferences: dict[str, Any] | None, graph_version: str | None = None) -> str:
    cache_material = json.dumps(
        {"provider": "Valhalla", "url": base_url.rstrip("/"), "graph_version": graph_version or settings.valhalla_graph_version, "engine_version": settings.valhalla_engine_version, "request": request_payload, "preferences": _canonical_preferences(preferences)},
        sort_keys=True,
        separators=(",", ":"),
    )
    return hashlib.sha256(cache_material.encode()).hexdigest()


def decode_polyline6(encoded: str) -> list[tuple[float, float]]:
    if not encoded or len(encoded) > 2_000_000:
        raise ValueError("Valhalla returned an empty or oversized route shape.")
    index = 0
    latitude = longitude = 0
    points: list[tuple[float, float]] = []
    def read_delta() -> int:
        nonlocal index
        result = shift = 0
        while True:
            if index >= len(encoded) or shift > 30:
                raise ValueError("Invalid encoded Valhalla polyline.")
            value = ord(encoded[index]) - 63
            index += 1
            if value < 0 or value > 63:
                raise ValueError("Invalid encoded Valhalla polyline.")
            result |= (value & 0x1F) << shift
            shift += 5
            if value < 0x20:
                break
        return ~(result >> 1) if result & 1 else (result >> 1)
    while index < len(encoded):
        latitude += read_delta()
        longitude += read_delta()
        lat, lon = latitude / 1_000_000.0, longitude / 1_000_000.0
        if not (-90 <= lat <= 90 and -180 <= lon <= 180):
            raise ValueError("Valhalla route shape contains invalid coordinates.")
        points.append((lon, lat))
        if len(points) > 100_000:
            raise ValueError("Valhalla route shape exceeds the point limit.")
    if len(points) < 2:
        raise ValueError("Valhalla route shape contains fewer than two points.")
    return points


def _parse_trip(trip: dict[str, Any]) -> RouteOut:
    summary = trip.get("summary")
    if not isinstance(summary, dict):
        raise ValueError("Valhalla route summary is missing.")
    length_km, duration = float(summary.get("length")), float(summary.get("time"))
    distance = length_km * 1000.0
    if not (math.isfinite(distance) and math.isfinite(duration) and 0 < distance <= 50_000_000 and 0 < duration <= 10_000_000):
        raise ValueError("Valhalla route metrics are outside supported bounds.")
    legs = trip.get("legs")
    if not isinstance(legs, list) or not legs:
        raise ValueError("Valhalla route legs are missing.")
    coordinates: list[tuple[float, float]] = []
    steps: list[RouteStepOut] = []
    for leg in legs:
        if not isinstance(leg, dict):
            continue
        if not coordinates and isinstance(leg.get("shape"), str):
            coordinates = decode_polyline6(leg["shape"])
        for maneuver in leg.get("maneuvers") or []:
            if not isinstance(maneuver, dict):
                continue
            instruction = str(maneuver.get("instruction") or "").strip()
            if not instruction:
                continue
            begin = maneuver.get("begin_shape_index")
            location = [coordinates[begin][0], coordinates[begin][1]] if isinstance(begin, int) and 0 <= begin < len(coordinates) else None
            street_names = maneuver.get("street_names") or []
            road_name = ", ".join(str(name) for name in street_names if str(name).strip())
            step_distance = float(maneuver.get("length") or 0.0) * 1000.0
            step_duration = float(maneuver.get("time") or 0.0)
            if not math.isfinite(step_distance) or not math.isfinite(step_duration):
                continue
            maneuver_data: dict[str, Any] = {"type": str(maneuver.get("type") or "continue")}
            if location is not None:
                maneuver_data["location"] = location
            for flag in ("toll", "highway", "rough", "gate", "ferry"):
                if maneuver.get(flag) is True:
                    maneuver_data[flag] = True
            for field in ("travel_mode", "travel_type"):
                if isinstance(maneuver.get(field), str):
                    maneuver_data[field] = maneuver[field]
            steps.append(RouteStepOut(instruction=instruction, name=road_name,
                distance_meters=max(0.0, step_distance), duration_seconds=max(0.0, step_duration),
                maneuver=maneuver_data))
    if len(coordinates) < 2:
        raise ValueError("Valhalla returned no usable route geometry.")
    return RouteOut(distance_meters=distance, duration_seconds=duration,
        geometry=RouteGeometryOut(type="LineString", coordinates=coordinates), steps=steps)


def parse_valhalla_response(payload: dict[str, Any], costing: str,
    applied_preferences: list[str], provider_notes: list[str]) -> RouteResponse:
    trip = payload.get("trip")
    if not isinstance(trip, dict):
        message = str(payload.get("status_message") or payload.get("error") or "Valhalla returned no route.")
        if "no suitable edges" in message.lower() or "no route" in message.lower():
            raise RoutingNoRouteFound(message)
        raise RoutingProviderUnavailable(message)
    trips = [trip] + [item["trip"] for item in payload.get("alternates") or []
                      if isinstance(item, dict) and isinstance(item.get("trip"), dict)]
    routes: list[RouteOut] = []
    for raw_trip in trips[:3]:
        try:
            routes.append(_parse_trip(raw_trip))
        except (KeyError, TypeError, ValueError, OverflowError) as error:
            logger.warning("Skipping malformed Valhalla alternative: %s", error)
    if not routes:
        raise RoutingProviderUnavailable("Valhalla returned no alternatives with valid geometry and metrics.")
    return RouteResponse(routes=routes, provider="Valhalla", graph_version=settings.valhalla_graph_version, profile_used=costing,
        provider_applied_preferences=applied_preferences, provider_notes=provider_notes,
        traffic_aware=False)


async def calculate_valhalla_routes(origin_latitude: float, origin_longitude: float,
    destination_latitude: float, destination_longitude: float, alternatives: bool,
    max_alternatives: int, preferences: dict[str, Any] | None = None,
    transport: httpx.AsyncBaseTransport | None = None, db: Session | None = None,
    force_refresh: bool = False, _singleflight_lock_held: bool = False) -> RouteResponse:
    if not (-90 <= origin_latitude <= 90 and -180 <= origin_longitude <= 180
            and -90 <= destination_latitude <= 90 and -180 <= destination_longitude <= 180):
        raise RoutingProviderUnavailable("Route coordinates are outside valid geographical bounds.")
    if abs(origin_latitude - destination_latitude) < 1e-5 and abs(origin_longitude - destination_longitude) < 1e-5:
        raise RoutingNoRouteFound("Origin and destination are the same location.")
    base_url = settings.valhalla_base_url
    if not base_url:
        raise RoutingProviderUnavailable("Valhalla is selected but CONTEXTROUTE_VALHALLA_BASE_URL is not configured.")
    request_payload, costing, applied, notes = build_valhalla_request(
        origin_latitude, origin_longitude, destination_latitude, destination_longitude,
        alternatives, max_alternatives, preferences)
    cache_key = _valhalla_cache_key(base_url, request_payload, preferences, settings.valhalla_graph_version)
    if transport is None and not force_refresh and not _singleflight_lock_held:
        async with _route_lock_for_key(cache_key):
            return await calculate_valhalla_routes(
                origin_latitude, origin_longitude, destination_latitude, destination_longitude,
                alternatives, max_alternatives, preferences, db=db, force_refresh=force_refresh,
                _singleflight_lock_held=True,
            )
    if transport is None and not force_refresh and db is not None:
        try:
            persisted = ProviderCacheRepository.get_cached_payload(db, cache_key)
            if isinstance(persisted, dict):
                return RouteResponse.model_validate(persisted).model_copy(update={"is_cached": True})
        except Exception:
            db.rollback()
            logger.exception("Persistent Valhalla route cache read failed; continuing to provider")
    if transport is None and not force_refresh:
        with _cache_lock:
            cached = _cache.get(cache_key)
            if cached and time.monotonic() - cached[0] < settings.provider_cache_ttl_seconds:
                return cached[1].model_copy(update={"is_cached": True})
            _cache.pop(cache_key, None)
    url = f"{base_url.rstrip('/')}/route"
    params = {"json": json.dumps(request_payload, separators=(",", ":"))}
    last_error: Exception | None = None
    for attempt in range(3):
        try:
            async with httpx.AsyncClient(timeout=settings.external_provider_timeout_seconds,
                    follow_redirects=False, transport=transport) as client:
                headers = {
                    "User-Agent": settings.external_provider_user_agent,
                    "X-Client-Id": "ContextRouteAI",
                }
                if settings.valhalla_api_token is not None:
                    headers["Authorization"] = f"Bearer {settings.valhalla_api_token.get_secret_value()}"
                response = await client.get(url, params=params, headers=headers)
            if response.status_code in (429, 500, 502, 503, 504) and attempt < 2:
                await asyncio.sleep(min(0.25 * (2 ** attempt), 1.0))
                continue
            if response.status_code >= 400:
                detail = "Valhalla routing provider returned an HTTP error."
                try:
                    body = response.json()
                    detail = str(body.get("status_message") or body.get("error") or detail)
                except ValueError:
                    pass
                if "no suitable edges" in detail.lower() or "no route" in detail.lower():
                    raise RoutingNoRouteFound(detail)
                raise RoutingProviderUnavailable(detail)
            if len(response.content) > 10_000_000:
                raise RoutingProviderUnavailable("Valhalla response exceeded the 10 MB safety limit.")
            try:
                body = response.json()
            except ValueError:
                raise RoutingProviderUnavailable("Valhalla returned invalid JSON.") from None
            if not isinstance(body, dict):
                raise RoutingProviderUnavailable("Valhalla returned an invalid response envelope.")
            result = parse_valhalla_response(body, costing, applied, notes)
            if transport is None:
                if db is not None:
                    try:
                        ProviderCacheRepository.set_cached_payload(
                            db=db, cache_key=cache_key, provider_name="Valhalla",
                            endpoint_type="route", payload=result.model_dump(mode="json"),
                            ttl_seconds=settings.provider_cache_ttl_seconds,
                        )
                    except Exception:
                        db.rollback()
                        logger.exception("Persistent Valhalla route cache write failed; returning provider result")
                async with _cache_lock:
                    if len(_cache) >= _CACHE_MAX_ITEMS:
                        oldest = min(_cache, key=lambda key: _cache[key][0])
                        _cache.pop(oldest, None)
                    _cache[cache_key] = (time.monotonic(), result)
            return result
        except asyncio.CancelledError:
            raise
        except RoutingNoRouteFound:
            raise
        except (httpx.TimeoutException, httpx.NetworkError, httpx.HTTPError) as error:
            last_error = error
            if attempt < 2:
                await asyncio.sleep(min(0.25 * (2 ** attempt), 1.0))
                continue
            break
    logger.warning("Valhalla request failed: %s", last_error)
    raise RoutingProviderUnavailable("Valhalla did not return a usable route response.") from None


async def check_valhalla_health(
    transport: httpx.AsyncBaseTransport | None = None,
) -> dict[str, Any]:
    """Probe Valhalla's documented /status endpoint without exposing its host."""
    base_url = settings.valhalla_base_url
    if not base_url:
        return {"configured": False, "healthy": False, "reason": "Valhalla base URL is not configured."}

    try:
        headers = {}
        if settings.valhalla_api_token is not None:
            headers["Authorization"] = f"Bearer {settings.valhalla_api_token.get_secret_value()}"
        async with httpx.AsyncClient(
            timeout=httpx.Timeout(settings.external_provider_timeout_seconds),
            follow_redirects=False,
            transport=transport,
        ) as client:
            response = await client.get(f"{base_url.rstrip('/')}/status", headers=headers)
        if response.status_code != 200:
            return {
                "configured": True,
                "healthy": False,
                "reason": f"Valhalla status endpoint returned HTTP {response.status_code}.",
            }
        payload = response.json()
        if not isinstance(payload, dict) or not payload.get("version"):
            return {"configured": True, "healthy": False, "reason": "Valhalla returned an invalid status payload."}
        if payload.get("has_tiles") is False:
            return {"configured": True, "healthy": False, "reason": "Valhalla reports that no routing tiles are loaded."}
        return {
            "configured": True,
            "healthy": True,
            "version": str(payload["version"]),
            "tileset_last_modified": payload.get("tileset_last_modified"),
        }
    except (httpx.HTTPError, ValueError) as exc:
        logger.warning("Valhalla health probe failed: %s", type(exc).__name__)
        return {"configured": True, "healthy": False, "reason": "Valhalla status endpoint could not be reached or parsed."}
