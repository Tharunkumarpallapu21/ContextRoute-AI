"""Route-wide community hazard evidence using the active PostGIS schema.

This module annotates provider-returned routes only. Community reports never become
hard road closures or safety scores, and unverified reports never change ranking.
"""
from sqlalchemy import text
from sqlalchemy.orm import Session

from app.core.config import settings
from app.schemas.routing import RouteOut

def route_hazard_evidence_notes(
    db: Session,
    routes: list[RouteOut],
    corridor_meters: int = 500,
) -> list[str]:
    """Summarize unexpired reports near each actual route LineString."""
    notes: list[str] = []
    for index, route in enumerate(routes, start=1):
        coordinates = route.geometry.coordinates
        if len(coordinates) < 2:
            notes.append(
                f"Alternative {index}: route-wide community hazard evidence is unavailable because geometry is incomplete."
            )
            continue
        wkt = "SRID=4326;LINESTRING(" + ", ".join(
            f"{longitude:.7f} {latitude:.7f}"
            for longitude, latitude in coordinates
        ) + ")"
        rows = db.execute(
            text(
                "SELECT status, COUNT(*) AS report_count "
                "FROM hazard_reports "
                "WHERE source = 'community' "
                "AND status IN ('submitted', 'pending_review', 'verified') "
                "AND submitted_at >= NOW() - make_interval(secs => :stale_after_seconds) "
                "AND (expires_at IS NULL OR expires_at > NOW()) "
                "AND ST_DWithin(location, ST_GeogFromText(:route_line), :corridor_meters) "
                "GROUP BY status"
            ),
            {"route_line": wkt, "corridor_meters": corridor_meters, "stale_after_seconds": settings.provider_stale_after_seconds},
        ).mappings().all()
        counts = {str(row["status"]): int(row["report_count"]) for row in rows}
        verified = counts.get("verified", 0)
        pending = counts.get("pending_review", 0) + counts.get("submitted", 0)
        total = verified + pending
        if total == 0:
            notes.append(
                f"Alternative {index}: no fresh, unexpired community reports were found within "
                f"{corridor_meters} m of the returned route geometry; absence of reports is not evidence of road safety."
            )
        else:
            notes.append(
                f"Alternative {index}: {verified} fresh platform-verified and {pending} fresh unverified/pending "
                f"community report(s) were found within {corridor_meters} m of the returned route geometry. "
                "Platform verification is not official road-authority confirmation; reports do not prove a road closure."
            )
    return notes
