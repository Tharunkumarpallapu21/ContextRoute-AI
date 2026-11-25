# ContextRoute AI — Free Tier Limitations & Operational Boundaries

This document provides transparent documentation of the free-tier operational boundaries across all external infrastructure components used by ContextRoute AI.

---

## 1. Render Free Web Service
- **Instance Inactivity Sleeping:** Render Free Web Services automatically spin down (sleep) after 15 minutes of inactivity.
- **Cold Start Latency:** The first request after an idle spin-down experiences a cold start delay of **20 to 40 seconds** while the Python container boots up.
- **Monthly Usage Allowance:** 750 free instance hours per month.
- **RAM Memory Ceiling:** 512 MB RAM max. (Mitigated by our 1 MB base64 photo payload limit and in-memory rate limiter cleanup).
- **Rule:** **No artificial pinging / keep-alive cron jobs** are used to prevent service sleeping, respecting Render usage policies.

---

## 2. Supabase Free PostgreSQL
- **Storage Cap:** 500 MB database storage limit.
- **Egress Limit:** 2 GB monthly bandwidth limit.
- **Inactivity Pausing:** Supabase free projects pause automatically after 7 days of inactivity. Projects can be manually unpaused in 1 click from the Supabase Dashboard.
- **Connection Limits:** Uses Supabase Transaction Pooler (port `6543`) with `DB_PREPARE_THRESHOLD=0` to stay cleanly within connection thresholds.

---

## 3. Public OSRM & Nominatim Services
- **OSRM Public Server (`router.project-osrm.org`):**
  - Subject to fair-use rate limits (1 req/sec pacing enforced by backend).
  - Provides static routing geometry and turn-by-turn steps.
  - **No Live Traffic:** Public OSRM does NOT provide live traffic conditions or dynamic toll costs.
- **Nominatim Public Server (`nominatim.openstreetmap.org`):**
  - Outbound rate limit of max 1 request/second strictly enforced with mandatory descriptive `User-Agent`.
  - Upstream search results are cached locally in `provider_cache_entries` (`PROVIDER_CACHE_TTL_SECONDS=3600`) to minimize redundant requests.

---
*End of Free Tier Limitations Document.*
