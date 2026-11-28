# Vercel + Render Deployment Steps

This repository now contains a Render Blueprint (`render.yaml`) and Vercel SPA config (`frontend/vercel.json`).

## 1. Render backend

Render Blueprints do not create MySQL databases, so create the database first.

1. In Render, create **MySQL**.
2. Set the database name to `RecurringFlex` and save the generated **Internal Host**, **Port**, **Username**, and **Password**.
3. Create **New → Blueprint**, connect `https://github.com/sainani-1/recuringflex`, branch `main`.
4. Render detects root `render.yaml` and creates five Docker services:
   - `recurringflex-eureka` (private)
   - `recurringflex-gateway` (public)
   - `recurringflex-user-service` (private)
   - `recurringflex-subscription-service` (private)
   - `recurringflex-payment-service` (private)
5. When prompted for `sync: false` values, use:

| Variable | Applies to | Value |
|---|---|---|
| `CORS_ALLOWED_ORIGINS` | gateway | Your Vercel URL, e.g. `https://recurringflex.vercel.app`. Add more origins as a comma-separated list. |
| `SPRING_DATASOURCE_URL` | user, subscription, payment | `jdbc:mysql://<internal-host>:<port>/RecurringFlex?useSSL=true&requireSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `SPRING_DATASOURCE_USERNAME` | user, subscription, payment | From the Render MySQL dashboard |
| `SPRING_DATASOURCE_PASSWORD` | user, subscription, payment | From the Render MySQL dashboard |

`APP_JWT_SECRET` is generated once in the shared environment group, so the gateway and all three business services validate the same tokens. Do not replace it with different values per service.

Use `Starter` or higher for these services. Free instances sleep, and a sleeping Eureka/gateway makes the first request fail or take a long time.

Verify the public gateway:

```text
https://<recurringflex-gateway-url>/actuator/health
```

Expected body: `{"status":"UP"}`.

## 2. Vercel frontend

1. In Vercel, choose **Add New → Project** and import `https://github.com/sainani-1/recuringflex`.
2. Set **Root Directory** to `frontend`.
3. Vercel detects Vite. Confirm:
   - Build Command: `npm run build`
   - Output Directory: `dist`
4. Add an environment variable:

```text
VITE_API_URL=https://<recurringflex-gateway-url>/api
```

5. Deploy. `frontend/vercel.json` provides the SPA fallback for React Router.
6. After the first Vercel deployment, copy the final Vercel URL into the gateway's `CORS_ALLOWED_ORIGINS`, then redeploy only `recurringflex-gateway`.

## 3. First login and smoke test

* Admin account seeded by User Service: `admin` / `admin123`. Change this password before sharing the deployment.
* Register normal users through `POST /api/auth/register`.
* Confirm in the browser: login → plans → activate → subscriptions → payments/invoices.

## 4. Common failures

| Symptom | Fix |
|---|---|
| Browser CORS error | Update gateway `CORS_ALLOWED_ORIGINS` with the exact Vercel origin, no trailing slash, then redeploy the gateway. |
| `401` after login | `APP_JWT_SECRET` differs between gateway and business services, or the browser kept an old token. Clear localStorage and confirm one shared secret. |
| `502` / connection refused from gateway | Check private service logs and that all services are in the same Render region; confirm Eureka registration. |
| MySQL `Access denied` or SSL error | Recopy the internal connection values; keep `useSSL=true&requireSSL=true&allowPublicKeyRetrieval=true`. |
| First request is very slow | Free services are sleeping. Upgrade to Starter or keep the gateway/Eureka always on. |

## 5. Local validation before deploying

```powershell
cd "D:\ABC SOA PROJECT\backend"
.\mvnw.cmd clean test
.\mvnw.cmd package -DskipTests -q

cd "D:\ABC SOA PROJECT\frontend"
npm install
npm run build
```
