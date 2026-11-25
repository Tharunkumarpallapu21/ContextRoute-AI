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
