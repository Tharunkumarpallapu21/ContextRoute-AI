"""Regression guard that OSRM has no active route implementation."""

from app.api.v1.endpoints import routing
from pathlib import Path

from app.core.config import Settings, settings


def test_active_routing_configuration_is_valhalla_only():
    assert settings.routing_provider == "valhalla"
    assert str(Settings.model_fields["routing_provider"].annotation) == "typing.Literal['valhalla']"


def test_route_endpoint_has_no_osrm_provider_or_fallback_binding():
    assert callable(routing.calculate_valhalla_routes)
    assert not hasattr(routing, "calculate_routes")
    assert not hasattr(routing, "routing_fallback_to_osrm")


def test_active_android_and_backend_sources_contain_no_osrm_route_implementation():
    repository_root = Path(__file__).resolve().parents[2]
    source_roots = [
        repository_root / "backend" / "app",
        repository_root / "app" / "src" / "main" / "java" / "com" / "example" / "data" / "provider",
        repository_root / "app" / "src" / "main" / "java" / "com" / "example" / "ui" / "navigation",
    ]
    offenders = []
    for root in source_roots:
        for source in root.rglob("*"):
            if source.is_file() and source.suffix in {".py", ".kt"}:
                if "osrm" in source.read_text(encoding="utf-8").lower():
                    offenders.append(str(source.relative_to(repository_root)))
    assert offenders == []
