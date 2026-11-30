# ContextRoute AI — Database Migrations & Supabase Setup Guide

This document describes how database migrations are managed using **Alembic** and **Supabase PostgreSQL / PostGIS**.

---

## 1. Prerequisites & Supabase Setup

### 1.1 Step-by-Step Supabase Setup
1. Create a project at [https://supabase.com](https://supabase.com).
2. Go to **Database** -> **Extensions** in the Supabase Dashboard and enable **PostGIS**.
3. Obtain the connection string from **Project Settings** -> **Database**:
   - For direct migration execution: Use port `5432` (Direct Connection).
   - For application runtime on Render: Use port `6543` (Supabase Connection Pooler in Transaction Mode).

### 1.2 Environment Configuration
Set the connection URL in `.env` or environment variables:
```bash
# For direct migration execution
DATABASE_URL="postgresql+psycopg://postgres.your_project_ref:YOUR_PASSWORD@aws-0-region.pooler.supabase.com:5432/postgres?sslmode=require"

# For application runtime with pooler
DB_PREPARE_THRESHOLD=0
```

---

## 2. Running Alembic Migrations

### 2.1 Generating SQL Script for Review (Offline Migration)
To generate the raw SQL script without connecting directly to the database:
```bash
cd backend
alembic upgrade head --sql
```

### 2.2 Applying Migrations Directly
To execute migrations against your Supabase database:
```bash
cd backend
alembic upgrade head
```

### 2.3 Checking Current Migration Status
```bash
cd backend
alembic current
```

### 2.4 Creating New Migrations
When adding new models or altering schema:
```bash
cd backend
alembic revision --autogenerate -m "describe_your_changes"
```

---

## 3. PostGIS System Table Isolation in Migrations

Our `migrations/env.py` automatically ignores PostGIS system tables (`spatial_ref_sys`, `geography_columns`, `geometry_columns`, etc.) and integrates `geoalchemy2.alembic_helpers` so that Alembic does not attempt to create or drop PostGIS extension internals.

---

## 4. Production Deployment Best Practices (Render)

1. **Do NOT run `alembic upgrade head` automatically on application startup.** Running migrations automatically during app startup can cause race conditions when running multiple instances on Render.
2. **Execute migrations as a separate step** in your deployment pipeline or locally before launching new backend code releases.

---
*End of Database Migrations Guide.*


## Current project migration state (2026-11-28)

The local Alembic graph is linear through `0007_runtime_model_compatibility`. The two active Supabase projects currently inspected both report PostgreSQL 17.12 / PostGIS 3.3.7 and live Alembic revision `0005_device_recovery_hash`. Therefore 0006 (`provider_cache_entries`) and 0007 (runtime guest/hazard/search compatibility) are pending on both. The repository environment example references `idtcbgpujqiyimdvtpgg`, but another active ContextRoute project `bwjvewoprbebaaeoeozn` also exists. Both currently use `postgres` with `BYPASSRLS` and there are no public RLS policies. No live migration was applied. Resolve project identity and least-privilege runtime/migration roles before applying either migration. See [Phase 3 Supabase reconciliation](PHASE3_SUPABASE_RECONCILIATION.md).

Migration 0006 and 0007 are forward-only in the current repository; their downgrade handlers intentionally raise. Treat any rollback as a separately reviewed forward correction, not an automatic downgrade.
