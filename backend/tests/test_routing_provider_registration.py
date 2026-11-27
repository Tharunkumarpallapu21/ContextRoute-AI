"""Regression guard that OSRM has no active route implementation."""

from app.api.v1.endpoints import routing
from app.core.config import Settings, settings


def test_active_routing_configuration_is_valhalla_only():
    assert settings.routing_provider == "valhalla"
    assert str(Settings.model_fields["routing_provider"].annotation) == "typing.Literal['valhalla']"


def test_route_endpoint_has_no_osrm_provider_or_fallback_binding():
    assert callable(routing.calculate_valhalla_routes)
    assert not hasattr(routing, "calculate_routes")
    assert not hasattr(routing, "routing_fallback_to_osrm")
