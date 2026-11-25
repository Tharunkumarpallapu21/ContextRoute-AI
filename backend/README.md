# ContextRoute AI — Backend Service

Production-ready FastAPI backend for **ContextRoute AI** — Context-Aware Intelligent Route Recommendation System for Personalized and Safety-Aware Travel Planning.

---

## 🛠️ Technology Stack
- **Framework:** Python 3.12+, FastAPI, Pydantic v2
- **Database:** Supabase PostgreSQL with PostGIS extension (`SRID 4326`)
- **ORM & Driver:** SQLAlchemy 2.0, psycopg3, GeoAlchemy2, Alembic
- **Server & Deployment:** Uvicorn, Render Free Web Service
- **External Data Services:** OpenStreetMap, OSRM Routing, Nominatim Geocoding
- **Testing:** Pytest, HTTPX

---

## 📚 Documentation Index

1. [ARCHITECTURE.md](docs/ARCHITECTURE.md) — System layers, request lifecycle, guest-first auth flow, PostGIS spatial pipeline, OSRM/Nominatim caching & rate pacing, offline fallback architecture.
2. [ANDROID_API_CONTRACT.md](docs/ANDROID_API_CONTRACT.md) — Complete REST API contract specification, endpoints, JSON schemas, error envelopes, and Android ViewModel mappings.
3. [DATABASE_SCHEMA.md](docs/DATABASE_SCHEMA.md) — Normalized database ER schema, table columns, foreign keys, check constraints, and PostGIS geography types.
4. [DATABASE_MIGRATIONS.md](docs/DATABASE_MIGRATIONS.md) — Alembic migration commands, PostGIS extension setup, and offline SQL generation guide.
5. [SUPABASE_SETUP.md](docs/SUPABASE_SETUP.md) — Step-by-step guide to provisioning Supabase Free PostgreSQL, enabling PostGIS, Direct vs. Pooler connection strings, and SSL settings.
6. [RENDER_DEPLOYMENT.md](docs/RENDER_DEPLOYMENT.md) — Deploying `backend/` on Render Free Web Service using Blueprint `render.yaml` and environment variables.
7. [ANDROID_INTEGRATION.md](docs/ANDROID_INTEGRATION.md) — Connecting the Android application to the Render backend URL, implementing `DeviceTokenStore` for guest tokens, and Retrofit/OkHttp wiring.
8. [FREE_TIER_LIMITATIONS.md](docs/FREE_TIER_LIMITATIONS.md) — Honest documentation of free-tier operational boundaries across Render, Supabase, OSRM, and Nominatim.

---

## 🚀 Quickstart Guide

### 1. Local Environment Setup
```bash
# Clone and navigate to backend directory
cd backend

# Create virtual environment
python -m venv .venv
.venv\Scripts\activate   # On Windows PowerShell
# source .venv/bin/activate  # On Linux/macOS

# Install pinned dependencies
pip install -e .[dev]
```

### 2. Run Database Migrations
```bash
# Generate SQL script for review
alembic upgrade head --sql

# Apply migrations to live Supabase database
alembic upgrade head
```

### 3. Launch Development Server
```bash
uvicorn app.main:app --reload --port 8000
```
- Liveness Probe: `http://localhost:8000/health`
- Readiness Probe: `http://localhost:8000/health/ready`
- OpenAPI Docs: `http://localhost:8000/docs`

### 4. Run Automated Test Suite
```bash
# Run dependency check
pip check

# Run full unit test suite
pytest -v
```
