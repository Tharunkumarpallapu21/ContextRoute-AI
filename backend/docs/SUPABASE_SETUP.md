# ContextRoute AI — Supabase PostgreSQL & PostGIS Setup Guide

This guide details step-by-step instructions for creating and configuring a free Supabase PostgreSQL database with PostGIS for ContextRoute AI.

---

## 1. Step-by-Step Supabase Creation

1. Go to [https://supabase.com](https://supabase.com) and click **New Project**.
2. Select your Organization, enter project name `ContextRoute-AI-Backend`, choose a region close to your target users (e.g., `South Asia (Mumbai)`), and generate a strong database password.
3. Once the database is provisioned, go to **Database** -> **Extensions** in the left sidebar.
4. Search for **postgis** and click **Enable**. (Or run `CREATE EXTENSION IF NOT EXISTS postgis;` in the Supabase SQL Editor).

---

## 2. Connection Strings & Port Guidance

Supabase provides two database connection modes under **Project Settings** -> **Database**:

1. **Direct Connection (Port `5432`):**
   - Used for running Alembic schema migrations locally:
     ```bash
     DATABASE_URL="postgresql+psycopg://postgres.ref:PASSWORD@aws-0-region.pooler.supabase.com:5432/postgres?sslmode=require"
     ```
2. **Transaction Pooler (Port `6543`):**
   - Recommended for application runtime deployed on Render to prevent connection exhaustion:
     ```bash
     DATABASE_URL="postgresql+psycopg://postgres.ref:PASSWORD@aws-0-region.pooler.supabase.com:6543/postgres?sslmode=require"
     DB_PREPARE_THRESHOLD=0
     ```

---

## 3. Applying Alembic Migrations

1. Configure `DATABASE_URL` in `backend/.env`.
2. Generate the static migration SQL for audit if needed:
   ```bash
   cd backend
   alembic upgrade head --sql
   ```
3. Apply migrations directly to Supabase:
   ```bash
   cd backend
   alembic upgrade head
   ```
4. Verify readiness probe:
   ```bash
   curl http://localhost:8000/health/ready
   ```
   Should return:
   ```json
   {
     "status": "ready",
     "database": "connected",
     "postgis": "available"
   }
   ```

---
*End of Supabase Setup Guide.*
