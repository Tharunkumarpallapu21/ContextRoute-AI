# ContextRoute AI Backend

Phase 3 foundation: FastAPI, PostgreSQL/PostGIS, Alembic and Docker Compose.

Copy `.env.example` to `.env` in this directory. If changing the development password, update both `POSTGRES_PASSWORD` and the password in `CONTEXTROUTE_DATABASE_URL` so the database and API credentials match. From repository root run:

```bash
docker compose -f backend/docker-compose.yml up --build
```

Liveness: http://localhost:8000/api/v1/health/live  
Database/PostGIS readiness: http://localhost:8000/api/v1/health/ready  
OpenAPI: http://localhost:8000/docs

For local tests use Python 3.12, run `pip install -e ".[dev]"` from this directory, then `pytest`.

The initial migration enables PostGIS and creates places, emergency facilities, guest installations, saved places, preferences, hazards and status history, provider metadata, regional import runs, traffic observations, road conditions and sync events.

OSM data is not automatically verified. Traffic is unavailable without a configured provider. Regional imports are periodic. Guest installation IDs are pseudonymous, not authentication credentials. Cached data must not be labelled live.

This phase does not modify Android files, integrate the app, import India OSM extracts, configure a traffic provider, deploy public infrastructure or claim production readiness.
