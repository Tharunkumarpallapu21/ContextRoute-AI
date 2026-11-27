# ContextRoute AI Backend

FastAPI backend for the native Android ContextRoute AI app. It uses PostgreSQL/PostGIS through the existing Supabase architecture. Android must never receive database credentials, service-role keys, or the Valhalla host/token.

## Local development

Use Python 3.12+, a PostgreSQL database with PostGIS, and an untracked `.env`.

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
python -m pip install -e ".[dev]"
cp .env.example .env
alembic current
alembic history
alembic upgrade head
uvicorn app.main:app --reload --host 0.0.0.0
```

Verify the target database revision before applying migrations. Do not stamp, downgrade or rerun the initial migration. Production database URL must use TLS and a trusted backend-only role.

## Environment variables

| Variable | Purpose |
|---|---|
| `CONTEXTROUTE_DATABASE_URL` | Trusted PostgreSQL URL using `postgresql+psycopg://`; secret |
| `CONTEXTROUTE_ENVIRONMENT` | development / staging / production |
| `CONTEXTROUTE_API_V1_PREFIX` | API prefix; default `/api/v1` |
| `CONTEXTROUTE_ROUTING_PROVIDER` | Valhalla only; default `valhalla` |
| `CONTEXTROUTE_VALHALLA_BASE_URL` | HTTPS authenticated proxy URL; server-side secret/config |
| `CONTEXTROUTE_VALHALLA_API_TOKEN` | 32+ character backend-to-proxy bearer token; secret |
| `CONTEXTROUTE_VALHALLA_GRAPH_VERSION` | Unique graph snapshot identifier; change on every graph update |
| `CONTEXTROUTE_VALHALLA_ENGINE_VERSION` | Expected Valhalla engine version |
| `CONTEXTROUTE_PROVIDER_CACHE_TTL_SECONDS` | Route/provider cache TTL |
| `CONTEXTROUTE_ADMIN_API_TOKEN` | Separate privileged hazard moderation token |

No OSRM configuration or fallback setting exists. If Valhalla is unconfigured/unavailable, route requests return HTTP 503. Android never connects directly to Valhalla.

## Route API

- `POST /api/v1/routing/routes`: validated origin/destination, supported Valhalla costing preferences, up to two alternatives, force refresh, actual geometry and maneuvers.
- `GET /api/v1/routing/provider-health`: Valhalla configured/healthy state, engine version and graph version.
- ETA is a static road-network estimate without live traffic adjustment. No simulated traffic, fabricated routes or safety scores.

## Deployment

The root Render Blueprint deploys the FastAPI backend only. Valhalla is a separate Linux service with persistent regional graph storage, loopback-only listener and authenticated TLS reverse proxy. Render Free (512 MB RAM, no persistent disk) cannot host Valhalla. No paid service is activated.

See:
- [Valhalla deployment and capacity](docs/VALHALLA_DEPLOYMENT_AND_CAPACITY.md)
- [Render backend deployment](docs/RENDER_DEPLOYMENT.md)
- [Current API contract](docs/API_CONTRACT_CURRENT.md)
- [Provider capabilities and limits](docs/PROVIDER_CAPABILITIES.md)

## Tests

Run `pytest`, `python -m compileall app`, and `alembic upgrade head` against a disposable PostgreSQL/PostGIS database. Controlled Valhalla transport fixtures test request/response mapping; they are not a substitute for live graph-host smoke tests.
