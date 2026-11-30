# ContextRoute AI — Free-tier and infrastructure limits

## Render API service

Render Free web services provide 0.1 CPU / 512 MB RAM, no persistent disk, may restart and spin down when idle. This is suitable only for the lightweight FastAPI prototype, not Valhalla graph generation or reliable graph serving.

Render lists 4 CPU / 16 GB as a paid compute tier; persistent disks are charged separately. No paid service is activated.

## Supabase PostgreSQL/PostGIS

Supabase stores guest sessions, preferences, saved places, hazard reports, spatial indexes/evidence and provider-cache JSON. It does not store or serve Valhalla graph tiles. Verify production schema, RLS, grants and secrets against the user's Supabase project before deployment.

## Valhalla / OSM

- Geofabrik Southern Zone PBF: about 535 MB compressed.
- India-wide PBF: about 1.6 GB compressed.
- Generated Valhalla tiles and build scratch are additional and not measured here.
- Initial plan: Southern Zone regional graph only; no nationwide coverage claim.
- A separate Linux host, persistent graph storage and authenticated TLS endpoint are required.
- No public demo routing service is used for production.

## Current deployment status

No Valhalla host, graph volume, proxy URL/token or live provider endpoint is configured. Routing returns HTTP 503 until provisioning. Android does not fall back to OSRM or invent a route.

See [Valhalla deployment and capacity](VALHALLA_DEPLOYMENT_AND_CAPACITY.md).
