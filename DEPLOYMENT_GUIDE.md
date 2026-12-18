# GrabNGo — Fresh Production Deployment Guide (Vercel + Render + TiDB Cloud)

This guide covers a completely fresh deployment of **GrabNGo** using:
- **Database:** TiDB Cloud Starter (MySQL 8.0-compatible, TLS required)
- **Backend:** Render Free Web Service (Docker, Java 21, Spring Boot 3.4.4)
- **Frontend:** Vercel Hobby (React 19, Vite 6, Tailwind CSS v4)

> **Security Rule:** Never commit real database passwords, JWT secrets, Razorpay keys, or CA certificates into Git. Enter all secrets only in Render / Vercel dashboard environment settings.

---

## 1. Create a Fresh TiDB Cloud Starter Project & Cluster

1. Sign in to [TiDB Cloud](https://tidbcloud.com/) and create a **new Project** (e.g. `grabngo-prod`).
2. Inside the project, click **Create Cluster** -> select **Serverless / Starter** (Free tier) and choose the region closest to your Render service (e.g. `Oregon (us-west-2)` or `Singapore (ap-southeast-1)`).
3. Wait for the cluster status to become **Available**.

## 2. Database Username, Password & Database Creation

1. Open the cluster -> **Connect** -> click **Generate Password** (or set a strong password for the cluster SQL user).
2. Save the **Host** (e.g. `gateway01.<region>.prod.aws.tidbcloud.com`), **Port** (`4000`), and **Username** (e.g. `<prefix>.root`).
3. Open the TiDB Cloud **SQL Editor** (or connect with a MySQL client) and create a dedicated database:
   ```sql
   CREATE DATABASE IF NOT EXISTS grabngo CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```

## 3. JDBC URL Configuration

Set `DB_URL` in Render using the TiDB Cloud host and `sslMode=VERIFY_IDENTITY`:

```text
jdbc:mysql://<TIDB_HOST>:4000/grabngo?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=Asia/Kolkata
```

- Do **not** use `useSSL=false` in production.
- `serverTimezone=Asia/Kolkata` keeps canteen slot times aligned with `app.canteen.timezone: Asia/Kolkata`.

## 4. TiDB SSL CA Certificate Setup

TiDB Cloud Starter uses a standard public root CA (`ISRG Root X1`), which is already trusted by the `eclipse-temurin:21-jre` JVM truststore inside `backend/Dockerfile`.

If your TiDB cluster requires a specific downloaded CA certificate (`.pem`):
- **Option A (Render Environment Variable):** Download the CA certificate from TiDB Cloud (**Connect -> CA Cert**) and paste the full PEM contents (including `-----BEGIN CERTIFICATE-----` and `-----END CERTIFICATE-----`) into Render env var `TIDB_CA_CERT`.
- **Option B (Render Secret File):** Upload the `.pem` file as a Render Secret File at `/etc/secrets/tidb-ca.pem` and set `TIDB_CA_CERT_FILE=/etc/secrets/tidb-ca.pem`.

`backend/docker-entrypoint.sh` imports the CA certificate into a runtime truststore at `/tmp/tidb-truststore.jks` as non-root `appuser` without modifying container system files.

## 5. Render Backend Service Creation

1. In [Render](https://render.com/), click **New + -> Web Service** and connect your GitHub repository (`Philips-Sujith/GrabNGo`).
2. Select branch: `fresh-prod-deploy` (or your merged production branch).
3. Configure service settings:
   - **Root Directory:** `backend`
   - **Language / Runtime:** `Docker` (Render automatically detects `backend/Dockerfile`)
   - **Instance Type:** `Free`
   - **Health Check Path:** `/api/public/health`
4. Do **not** hardcode `PORT`; Render injects `PORT` dynamically and Spring Boot binds via `server.port=${PORT:8080}`.

## 6. Required Render Environment Variables

| Variable | Value / Format | Notes |
| :--- | :--- | :--- |
| `SPRING_PROFILES_ACTIVE` | `prod` | Disables demo seeding & local defaults |
| `DB_URL` | `jdbc:mysql://<HOST>:4000/grabngo?sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&serverTimezone=Asia/Kolkata` | TiDB Cloud JDBC URL |
| `DB_USERNAME` | `<TIDB_USER>` | From TiDB Cloud Connect |
| `DB_PASSWORD` | `<TIDB_PASSWORD>` | From TiDB Cloud Connect |
| `DDL_AUTO` | `update` *(first boot)* -> `validate` *(after)* | Creates schema on empty DB, then locks schema validation |
| `JWT_SECRET` | `<64+ char random hex/base64 secret>` | Generate locally (`openssl rand -base64 48`) |
| `RAZORPAY_KEY_ID` | `<rzp_test_...>` | Razorpay Test Mode Key ID |
| `RAZORPAY_KEY_SECRET` | `<razorpay_key_secret>` | Backend only; never put in Vercel |
| `RAZORPAY_WEBHOOK_SECRET` | `<razorpay_webhook_secret>` | Must match Razorpay Dashboard webhook |
| `CORS_ALLOWED_ORIGINS` | `https://<your-app>.vercel.app` | Comma-separated exact origins (supports `https://*.vercel.app` if desired) |
| `BOOTSTRAP_ADMIN_ID` | `ADM-PROD-01` | Initial admin login ID (first boot) |
| `BOOTSTRAP_ADMIN_NAME` | `Canteen Administrator` | Display name for initial admin |
| `BOOTSTRAP_ADMIN_PASSWORD` | `<strong-admin-password>` | Hashed with BCrypt at startup; remove after first login if desired |
| `TIDB_CA_CERT` | *(optional)* PEM text | Only needed if custom CA cert is required |

## 7. Vercel Frontend Setup

1. In [Vercel](https://vercel.com/), click **Add New -> Project** and import `Philips-Sujith/GrabNGo`.
2. Configure project settings:
   - **Root Directory:** `frontend`
   - **Framework Preset:** `Vite`
   - **Build Command:** `npm run build`
   - **Output Directory:** `dist`
3. Add Environment Variable:
   - `VITE_API_BASE_URL` = `https://<your-render-backend>.onrender.com` (no trailing slash required; trailing slashes are automatically stripped).
4. `frontend/vercel.json` is included so React Router paths (`/menu`, `/orders`, `/admin/orders`, etc.) rewrite to `/index.html`.
5. Never place database credentials, JWT secrets, or Razorpay secrets in any `VITE_*` variable.

## 8. CORS Configuration

1. After Vercel assigns your production URL (e.g. `https://grabngo-canteen.vercel.app`), set `CORS_ALLOWED_ORIGINS` in Render to that exact URL (or comma-separated list such as `https://grabngo-canteen.vercel.app,https://*.vercel.app`).
2. Save and let Render redeploy/restart.

## 9. Health-Check Verification

1. Open `https://<your-render-backend>.onrender.com/api/public/health` — expected HTTP `200` JSON:
   ```json
   {
     "status": "UP",
     "service": "GrabNGo",
     "timestamp": "..."
   }
   ```
2. Open `https://<your-app>.vercel.app` and confirm the homepage loads public menu/slots without browser console CORS errors.

## 10. Initial Production Admin Creation & Schema Lock-Down

1. On first startup with `BOOTSTRAP_ADMIN_ID` and `BOOTSTRAP_ADMIN_PASSWORD` set, `DataInitializer` creates that admin account hashed with BCrypt (`ADM-001` / `ADM-002` and demo students are **not** created in `prod`).
2. Sign in at `/admin/login` using `BOOTSTRAP_ADMIN_ID` and `BOOTSTRAP_ADMIN_PASSWORD`.
3. Once initial tables are created and verified:
   - Change `DDL_AUTO` in Render from `update` to `validate`.
   - Optionally clear `BOOTSTRAP_ADMIN_PASSWORD` from Render env vars once the admin account is created in TiDB.

## 11. Deployment Troubleshooting

- **SSL / Certificate Error connecting to TiDB:** Verify `sslMode=VERIFY_IDENTITY` is in `DB_URL` and set `TIDB_CA_CERT` with the PEM downloaded from TiDB Cloud.
- **CORS Error in Browser:** Check that `CORS_ALLOWED_ORIGINS` in Render matches your exact Vercel `https://` origin (no trailing slash).
- **404 on Page Refresh in Vercel:** Confirm Root Directory in Vercel is `frontend` so `frontend/vercel.json` is active.
- **Render Cold Start Timeout:** Render Free tier sleeps after 15 minutes of inactivity; the first request after idle takes ~30–50 seconds.
- **401 / JWT Errors:** Ensure `JWT_SECRET` in Render is at least 32 characters and consistent across restarts.
