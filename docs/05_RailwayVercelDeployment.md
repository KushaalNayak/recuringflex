# Railway + Vercel Deployment Guide

This guide walks you through deploying **RecurringFlex** with:
- **Backend & MySQL Database** on **Railway**
- **Frontend (React + Vite SPA)** on **Vercel**

---

## Architecture Overview

```
 [ Vercel ]
  React (Vite SPA)
  https://recurringflex.vercel.app
          │
          │ HTTPS (API requests)
          ▼
 [ Railway - API Gateway on $PORT ]
  https://recurringflex-production.up.railway.app
          │
          ├──► Eureka Server (:8761)
          ├──► User Service (:8081)
          ├──► Subscription Service (:8082)
          └──► Payment Service (:8083)
                     │
                     ▼
          [ Railway MySQL Database ]
```

---

## Part 1: Deploy Backend & Database on Railway

### Step 1.1: Push Your Code to GitHub
Ensure all recent changes are pushed to your GitHub repository:
```bash
git add .
git commit -m "Configure Railway deployment and Vercel CORS"
git push origin main
```

---

### Step 1.2: Create a New Project on Railway
1. Go to [railway.app](https://railway.app) and log in with your GitHub account.
2. Click **New Project** $\rightarrow$ **Provision MySQL**.
3. Railway will spin up a managed MySQL database instance.

---

### Step 1.3: Deploy the Backend Service
1. In the same Railway project canvas, click **+ Create** $\rightarrow$ **GitHub Repo**.
2. Select your repository: `recuringflex`.
3. Railway will detect `railway.json` and the root `Dockerfile`.
4. Click on the newly created service card $\rightarrow$ open **Variables** tab $\rightarrow$ click **Add Variable Reference** (or add raw variables):
   
   | Variable | Value | Description |
   |---|---|---|
   | `SPRING_DATASOURCE_URL` | `jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC` | Connects to the Railway MySQL instance |
   | `SPRING_DATASOURCE_USERNAME` | `${{MySQL.MYSQLUSER}}` | Railway MySQL username |
   | `SPRING_DATASOURCE_PASSWORD` | `${{MySQL.MYSQLPASSWORD}}` | Railway MySQL password |
   | `APP_JWT_SECRET` | `RecurringFlexSuperSecretKeyForJWT2024JwtHmacSha256` | Shared JWT secret key (or generate your own secure 256-bit string) |
   | `CORS_ALLOWED_ORIGINS` | `http://localhost:5173,http://localhost:3000,https://*.vercel.app` | Allows requests from Vercel |

> **Note on Railway Variable References**: Using `${{MySQL.MYSQLHOST}}` automatically pulls the host from your MySQL service. If you renamed your MySQL service, use `${{<ServiceName>.MYSQLHOST}}`.

5. Go to the **Settings** tab of your backend service:
   - Scroll down to **Networking** $\rightarrow$ **Public Networking**.
   - Click **Generate Domain**.
   - Railway will provide a public URL like:
     `https://recurringflex-production.up.railway.app`

6. Wait for the build and deployment to complete (takes ~2-4 minutes for initial Maven build).
7. Test the healthcheck endpoint in your browser:
   ```text
   https://<your-railway-domain>/actuator/health
   ```
   **Expected Response:** `{"status":"UP"}`

---

## Part 2: Deploy Frontend on Vercel

### Step 2.1: Import Project in Vercel
1. Go to [vercel.com](https://vercel.com) and log in.
2. Click **Add New...** $\rightarrow$ **Project**.
3. Select your GitHub repository `recuringflex` and click **Import**.

### Step 2.2: Configure Build Settings
In the **Configure Project** screen:
1. **Root Directory**: Click **Edit**, select `frontend`, and click **Continue**.
2. **Framework Preset**: Vite (auto-detected).
3. **Build and Output Settings**: Leave as default (`npm run build` and `dist`).

### Step 2.3: Set Environment Variables
Expand **Environment Variables** and add:

| Name | Value | Example |
|---|---|---|
| `VITE_API_URL` | `https://<your-railway-domain>/api` | `https://recurringflex-production.up.railway.app/api` |
| `VITE_GOOGLE_AUTH_ENABLED` | `false` | Set to `true` only if you configure Google OAuth credentials |

> ⚠️ **Important**: Do **not** omit `/api` at the end of `VITE_API_URL`. The API Gateway routes all microservice endpoints through `/api/*`.

4. Click **Deploy**.
5. Once deployment finishes, Vercel gives you a URL like:
   `https://recurringflex.vercel.app`

---

## Part 3: Verification & Smoke Test

1. Open your Vercel URL: `https://<your-project>.vercel.app`
2. **Default Admin Login**:
   - Username: `admin`
   - Password: `admin123`
   *(Auto-seeded by User Service on first startup)*
3. **Smoke Test Checklist**:
   - [ ] Login as `admin`
   - [ ] Navigate to **Plans** (confirm default plans: Basic, Pro, Enterprise, Student are visible)
   - [ ] Navigate to **Subscriptions** (test plan activation & mock payment)
   - [ ] Navigate to **Payments** (confirm transaction ledger entry)
   - [ ] Navigate to **Insights / Analytics** (verify spending and subscription status metrics)

---

## Optional: Google OAuth2 Setup

If you want to enable Google Sign-In:
1. Go to [Google Cloud Console](https://console.cloud.google.com/) $\rightarrow$ **APIs & Services** $\rightarrow$ **Credentials**.
2. Create an **OAuth 2.0 Client ID** (Application type: **Web application**).
3. Set **Authorized JavaScript origins**:
   - `https://<your-vercel-domain>.vercel.app`
4. Set **Authorized redirect URIs**:
   - `https://<your-railway-domain>/login/oauth2/code/google`
5. On Railway backend service variables, add:
   - `GOOGLE_OAUTH2_ENABLED=true`
   - `GOOGLE_CLIENT_ID=<your-client-id>`
   - `GOOGLE_CLIENT_SECRET=<your-client-secret>`
   - `GOOGLE_REDIRECT_URI=https://<your-railway-domain>/login/oauth2/code/google`
   - `FRONTEND_URL=https://<your-vercel-domain>.vercel.app`
6. On Vercel frontend environment variables:
   - Set `VITE_GOOGLE_AUTH_ENABLED=true` and redeploy.

---

## Troubleshooting & FAQ

| Problem | Cause | Solution |
|---|---|---|
| **CORS error in browser console** | Frontend origin not permitted by API Gateway | Set `CORS_ALLOWED_ORIGINS` in Railway backend variables to include your Vercel domain, e.g. `https://your-app.vercel.app`. |
| **`401 Unauthorized` on API calls** | JWT token mismatch or expired | Ensure `APP_JWT_SECRET` is identical across backend services. Log out and log back in on the frontend. |
| **Railway deployment fails or restarts** | Out of Memory or health check timeout | The `railway.json` file is configured with `healthcheckTimeout: 120` and JVM memory optimization flags (`-XX:+UseSerialGC -Xmx160m`) to stay well within Railway free limits. |
| **Vercel returns 404 on page refresh** | SPA route rewrite missing | `frontend/vercel.json` contains `rewrites: [{ "source": "/(.*)", "destination": "/index.html" }]`. Ensure Root Directory is set to `frontend`. |
| **Database connection error** | MySQL credentials or host incorrect | Verify that `SPRING_DATASOURCE_URL` references `${{MySQL.MYSQLHOST}}` correctly and that the MySQL service is healthy. |
