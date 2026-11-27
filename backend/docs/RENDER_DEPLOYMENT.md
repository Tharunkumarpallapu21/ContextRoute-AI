# ContextRoute AI — Render backend deployment

Render deploys the FastAPI backend only. It does not host Valhalla graph generation or graph tiles. Supabase PostgreSQL/PostGIS remains the application database.

## Render backend environment

Configure in the Render dashboard:
- `CONTEXTROUTE_DATABASE_URL`: trusted Supabase PostgreSQL URL with TLS.
- `CONTEXTROUTE_VALHALLA_BASE_URL`: HTTPS URL of the separately hosted authenticated Valhalla proxy. Leave unset until that service exists; route requests return HTTP 503 while unconfigured.
- `CONTEXTROUTE_VALHALLA_API_TOKEN`: random 32+ character secret shared only with the Valhalla reverse proxy.
- `CONTEXTROUTE_ADMIN_API_TOKEN`: separate privileged hazard-moderation token.

Blueprint config sets `CONTEXTROUTE_ROUTING_PROVIDER=valhalla` and `CONTEXTROUTE_VALHALLA_GRAPH_VERSION`.

## Separate Valhalla host

Render Free has 512 MB RAM and no persistent disk, so it cannot host the graph. Deploy `backend/valhalla/docker-compose.yml` on a dedicated Linux host with persistent storage. Bind Valhalla to loopback and use `backend/valhalla/Caddyfile` for authenticated TLS. Never expose port 8002 directly.

See [Valhalla deployment and capacity](VALHALLA_DEPLOYMENT_AND_CAPACITY.md) for PBF sizes, regional strategy and resource constraints.

## Verification

```bash
curl https://<backend-host>/health
curl https://<backend-host>/api/v1/routing/provider-health
```

Provider health must report Valhalla configured and healthy with the expected graph version. Then run the real route smoke tests on the graph host. A FastAPI liveness check alone does not prove route generation.

No Render or Valhalla service was deployed by this code change. No paid service was activated.
