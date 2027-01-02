# Deploying MediStock Backend to Render (Supabase PostgreSQL + Google AI Studio)

This guide deploys `medistock-backend/` as a Docker-backed **Render Web Service** connected to your **Supabase PostgreSQL** database and configured for cross-origin requests from a **Google AI Studio** React frontend.

---

## 1. Render Web Service Settings

In the Render Dashboard, choose **New → Web Service → Build and deploy from a Git repository**, select `SeshaSai07/MediStock`, and configure:

| Setting | Value |
| --- | --- |
| **Name** | `medistock-backend` (or your preferred name) |
| **Branch** | `main` |
| **Root Directory** | `medistock-backend` |
| **Runtime** | `Docker` |
| **Dockerfile Path** | `Dockerfile` *(relative to Root Directory)* |
| **Instance Type** | `Free` *(or Starter for zero cold starts)* |
| **Health Check Path** | `/api/health` |
| **Auto-Deploy** | `Yes` *(On Commit)* |

> The multi-stage [Dockerfile](medistock-backend/Dockerfile) builds with `maven:3.9.9-eclipse-temurin-21-alpine`, runs on `eclipse-temurin:21-jre-alpine` as a non-root user, binds to `0.0.0.0`, and automatically honors Render's injected `PORT` env var (`-Dserver.port=${PORT:-8080}`).

---

## 2. Required Render Environment Variables

Add these under **Environment** in your Render Web Service *(never commit real passwords or `.env` files to Git)*:

> **Important:** `DB_URL` **must** start with `jdbc:postgresql://` (not `postgresql://`) and must **not** contain the username or password inside the URL. Put credentials in `DB_USERNAME` and `DB_PASSWORD`.

| Key | Value | Notes |
| --- | --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Activates `application-prod.yml` (`sslmode=require`, `ddl-auto=validate`, tuned Hikari pool) |
| `DB_URL` | `jdbc:postgresql://aws-0-<REGION>.pooler.supabase.com:6543/postgres?prepareThreshold=0&sslmode=require` | Use the **Supabase Pooler** URL (`6543` Transaction or `5432` Session) — avoids IPv6 failures |
| `DB_USERNAME` | `postgres.<YOUR-PROJECT-REF>` | Exact username from Supabase Pooler connection string |
| `DB_PASSWORD` | `<YOUR-SUPABASE-DB-PASSWORD>` | Mark as secret in Render |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,https://*.googleusercontent.com,https://*.aistudio.google.com,https://*.run.app` | Supports local Vite + dynamic HTTPS Google AI Studio previews; add your custom frontend URL if deployed elsewhere |

### Optional Overrides
| Key | Default (`prod`) | When to Override |
| --- | --- | --- |
| `JPA_DDL_AUTO` | `validate` | Only set to `update` temporarily if deploying against a brand-new empty Supabase DB; switch back to `validate` once tables exist |
| `DB_SSLMODE` | `require` | SSL is enforced automatically even if omitted from `DB_URL` |
| `DB_POOL_MAX_SIZE` | `5` | Safe limit for Supabase Free/Pooler connections |
| `JAVA_OPTS` | `-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0` | Tuned for Render's 512 MB Free tier |

---

## 3. Smoke Test Commands (After Deploy)

Replace `<your-service>` with your Render URL (e.g., `medistock-backend.onrender.com`).

*(In Windows PowerShell, use `curl.exe` instead of `curl`.)*

```bash
# 1. Health check (200 OK, no auth required, no DB hit)
curl -i https://<your-service>.onrender.com/api/health

# 2. Categories list from Supabase (200 OK)
curl -i https://<your-service>.onrender.com/api/categories

# 3. Alert KPI summary from Supabase (200 OK)
curl -i https://<your-service>.onrender.com/api/alerts/summary

# 4. CORS preflight check for a Google AI Studio HTTPS preview origin (200 OK)
curl -i -X OPTIONS https://<your-service>.onrender.com/api/health \
  -H "Origin: https://medistock-preview.googleusercontent.com" \
  -H "Access-Control-Request-Method: GET"
```

Expected health response:
```json
{"status":"UP","service":"MediStock API"}
```

Expected CORS response header on the preflight call:
```http
Access-Control-Allow-Origin: https://medistock-preview.googleusercontent.com
```

---

## 4. Google AI Studio Frontend Integration & Cold-Start Note

- Point your Google AI Studio React frontend's API base URL to:
  ```text
  https://<your-service>.onrender.com/api
  ```
- **Render Free-Tier Cold Starts:** Render Free Web Services spin down after ~15 minutes of inactivity. The **first** request after sleep takes roughly **30–60 seconds** while the JVM starts and connects to Supabase (subsequent requests are fast).
  - Set your frontend HTTP client timeout to at least **`60000` ms (`60s`)** instead of `10s`.
  - Show a friendly `"Waking up server…"` indicator while the initial `GET /api/health` request is pending, and add 1 retry on timeout/network failure so users don't mistake a cold start for an outage.
  - Because `GET /api/health` does not query the database, hitting it on app load wakes the container quickly.
