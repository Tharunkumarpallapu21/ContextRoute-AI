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
    buildCommand: "pip install --upgrade pip && pip install ."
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
   - `CONTEXTROUTE_ENVIRONMENT`: `production`
   - `CONTEXTROUTE_DATABASE_URL`: `postgresql+psycopg://postgres.idtcbgpujqiyimdvtpgg:<YOUR_URL_ENCODED_PASSWORD>@aws-1-ap-south-1.pooler.supabase.com:5432/postgres?sslmode=require`
   - `CONTEXTROUTE_OSRM_BASE_URL`: `https://router.project-osrm.org`
   - `CONTEXTROUTE_OSRM_TIMEOUT_SECONDS`: `8.0`
   - `CONTEXTROUTE_ADMIN_API_TOKEN`: `<Generate a random 32+ character secret string>`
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
   curl https://contextroute-backend.onrender.com/api/v1/health/ready
   ```

---
*End of Render Deployment Guide.*
