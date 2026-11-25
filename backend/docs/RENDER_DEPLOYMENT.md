# ContextRoute AI — Render Free Web Service Deployment Guide

This guide details how to deploy the ContextRoute AI FastAPI backend to a Render Free Web Service directly from GitHub.

---

## 1. Render Blueprint Deployment (`render.yaml`)

The repository includes a `render.yaml` Blueprint at the project root configured for Render Free Web Service:

```yaml
services:
  - type: web
    name: contextroute-backend
    env: python
    plan: free
    rootDir: backend
    buildCommand: "pip install --upgrade pip && pip install -r requirements.txt"
    startCommand: "uvicorn app.main:app --host 0.0.0.0 --port $PORT"
    healthCheckPath: /health
```

---

## 2. Step-by-Step Dashboard Deployment

1. Push your project repository to GitHub.
2. Log into [https://render.com](https://render.com) and click **New +** -> **Blueprint**.
3. Connect your GitHub repository. Render will automatically detect `render.yaml`.
4. Configure required Environment Variables in the Render Dashboard:
   - `PYTHON_VERSION`: `3.12.10`
   - `ENVIRONMENT`: `production`
   - `DEBUG`: `false`
   - `ALLOWED_HOSTS`: `*`
   - `DATABASE_URL`: `postgresql+psycopg://postgres.ref:PASSWORD@aws-0-region.pooler.supabase.com:6543/postgres?sslmode=require`
   - `DB_PREPARE_THRESHOLD`: `0`
   - `SECRET_KEY`: `<Generate a random 32-byte secret string>`
5. Click **Apply**. Render will trigger the initial build and deployment.

---

## 3. Verification & Health Monitoring

1. Once deployment succeeds, copy your Render Web Service URL (e.g., `https://contextroute-backend.onrender.com`).
2. Verify liveness probe:
   ```bash
   curl https://contextroute-backend.onrender.com/health
   ```
3. Verify readiness & database connectivity probe:
   ```bash
   curl https://contextroute-backend.onrender.com/health/ready
   ```

---
*End of Render Deployment Guide.*
