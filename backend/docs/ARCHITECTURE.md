# ContextRoute AI — System Architecture Specification

## 1. Architectural Overview

ContextRoute AI Backend is a production-grade FastAPI application engineered with Python 3.12+, Pydantic v2, SQLAlchemy 2.0, and PostGIS.

```
+-------------------------------------------------------------------------+
|                    ContextRoute AI Android Client                       |
|         (Jetpack Compose, MVVM, DataStore Local Persistence)            |
+-------------------------------------------------------------------------+
                                     |
                                     | HTTPS (X-Guest-Token: <gt_...>)
                                     v
+-------------------------------------------------------------------------+
|                  Render Free Web Service (Uvicorn / FastAPI)             |
|                                                                         |
|  [RequestContextMiddleware] -> [RateLimitMiddleware] -> [APIRouter]      |
|                                                                         |
|  +--------------------+  +-------------------+  +--------------------+  |
|  | Guest Auth Service |  |  Routing Service  |  | Hazard/Sync Service|  |
|  +--------------------+  +-------------------+  +--------------------+  |
+-------------------------------------------------------------------------+
             |                       |                        |
             | SQLAlchemy 2.0        | Paced Outbound         |
             v                       v                        v
+------------------------+ +---------------------+ +----------------------+
| Supabase PostgreSQL    | | Public OSRM API     | | Public Nominatim API |
| PostGIS Spatial Index  | | (Routing & Geometry)| | (Geocoding & Search) |
+------------------------+ +---------------------+ +----------------------+
```

---

## 2. Core Architectural Layers

1. **API Router Layer (`app/api/v1/`):** Exposes versioned REST endpoints, enforces input validation via Pydantic v2, and manages HTTP status codes.
2. **Service Layer (`app/services/`):** Contains core business logic (token generation, hazard deduplication, batch offline sync, OSRM/Nominatim provider mapping, suitability calculations).
3. **Repository Layer (`app/repositories/`):** Data access abstraction encapsulating SQLAlchemy 2.0 queries, PostGIS spatial operations (`ST_DWithin`, `ST_MakePoint`), and cache operations.
4. **Data Access & ORM Layer (`app/db/` & `app/models/`):** Declarative SQLAlchemy ORM models backed by PostgreSQL PostGIS geography columns.
5. **External Provider Integration (`app/services/osrm_client.py` & `nominatim_client.py`):** Async HTTP clients with 1 req/sec pacing, timeout resilience, and DB caching in `provider_cache_entries`.

---

## 3. Request Lifecycle & Security Pipeline

1. **Request Ingestion:** Request enters FastAPI and passes through `RequestContextMiddleware` (attaching or preserving `X-Request-ID` correlation header).
2. **Rate Limiting Check:** `RateLimitMiddleware` checks client IP and path group in the sliding window. Rejection yields HTTP `429` with `Retry-After` header.
3. **Guest Session Authentication:** Dependencies (`get_current_guest_session`) extract `X-Guest-Token`, hash it using SHA-256 (`hash_token`), and verify active session in DB.
4. **Service Execution & Response:** Response returned as standard JSON. Uncaught exceptions produce the standard `{"error": {"code", "message", "details"}}` JSON envelope.

---
*End of System Architecture Specification.*
