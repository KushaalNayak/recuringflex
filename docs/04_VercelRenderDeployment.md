# Vercel + Render Deployment Steps

This repository now contains a Render Blueprint (`render.yaml`) and Vercel SPA config (`frontend/vercel.json`).

## 1. TiDB Cloud database

The backend uses TiDB Cloud; do not create a Render MySQL database.

1. Open `https://tidbcloud.com/tidbs?orgId=1372813089209395933` and open your TiDB Cloud Starter/Essential instance.
2. Click **Connect**, choose **General** and **Public** endpoint.
3. If no password exists, click **Create password** and save it.
4. Copy **Host**, **Port** (usually `4000`), **User** (often `<prefix>.root`), and **Password**.
5. Enable public access for Render. Either allow `0.0.0.0/0` in the TiDB access list, or add your Render static outbound IP. Public TiDB Cloud connections require TLS.
6. Connect to TiDB with a MySQL client or SQL editor and create the schema:
   ```sql
   CREATE DATABASE IF NOT EXISTS RecurringFlex;
   ```
7. Make sure the TiDB user can read and write `RecurringFlex`.

## 2. Render backend

1. Create **New → Blueprint**, connect `https://github.com/sainani-1/recuringflex`, branch `main`.
2. Render detects root `render.yaml` and creates five Docker services:
   - `recurringflex-eureka` (private)
   - `recurringflex-gateway` (public)
   - `recurringflex-user-service` (private)
   - `recurringflex-subscription-service` (private)
   - `recurringflex-payment-service` (private)
3. When prompted for `sync: false` values, use:

| Variable | Applies to | Value |
|---|---|---|
| `CORS_ALLOWED_ORIGINS` | gateway | Your Vercel URL, e.g. `https://recurringflex.vercel.app`. Add more origins as a comma-separated list. |
| `SPRING_DATASOURCE_URL` | user, subscription, payment | `jdbc:mysql://<tidb-host>:4000/RecurringFlex?useSSL=true&requireSSL=true&sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3&allowPublicKeyRetrieval=true&serverTimezone=UTC` |
| `SPRING_DATASOURCE_USERNAME` | user, subscription, payment | From the TiDB **Connect** dialog, for example `<prefix>.root` |
| `SPRING_DATASOURCE_PASSWORD` | user, subscription, payment | TiDB password created in the **Connect** dialog |
| `GOOGLE_OAUTH2_ENABLED` | user | `true` after Google credentials are configured, otherwise `false` |
| `GOOGLE_CLIENT_ID` | user | Google OAuth client ID |
| `GOOGLE_CLIENT_SECRET` | user | Google OAuth client secret |
| `GOOGLE_REDIRECT_URI` | user | `https://<recurringflex-gateway-url>/login/oauth2/code/google` |
| `FRONTEND_URL` | user | Final frontend origin, for example `https://domain.stackryze.com` |
| `MAIL_ENABLED` | subscription | `true` to enable Gmail SMTP reminders and admin mail, otherwise `false` |
| `MAIL_FROM` | subscription | Sender address shown on outgoing mail, usually the Gmail account |
| `MAIL_FROM_NAME` | subscription | Sender name shown on outgoing mail, for example `RecurringFlex` |
| `GMAIL_USERNAME` | subscription | Gmail account used as the SMTP username |
| `GMAIL_APP_PASSWORD` | subscription | Gmail App Password; this is not the Google OAuth client secret |

Gmail SMTP requires 2-Step Verification on the Google account and a 16-character App Password created in the Google Account security settings. Use that App Password for `GMAIL_APP_PASSWORD`; the Google OAuth `GOOGLE_CLIENT_SECRET` is unrelated.

`APP_JWT_SECRET` is generated once in the shared environment group, so the gateway and all three business services validate the same tokens. Do not replace it with different values per service.

Use `Starter` or higher for these services. Free instances sleep, and a sleeping Eureka/gateway makes the first request fail or take a long time.

Verify the public gateway:

```text
https://<recurringflex-gateway-url>/actuator/health
```

Expected body: `{"status":"UP"}`.

## 3. Vercel frontend

1. In Vercel, choose **Add New → Project** and import `https://github.com/sainani-1/recuringflex`.
2. Set **Root Directory** to `frontend`.
3. Vercel detects Vite. Confirm:
   - Build Command: `npm run build`
   - Output Directory: `dist`
4. Add an environment variable:

```text
VITE_API_URL=https://<recurringflex-gateway-url>/api
VITE_GOOGLE_AUTH_ENABLED=true
```

5. Deploy. `frontend/vercel.json` provides the SPA fallback for React Router.
6. After the first Vercel deployment, copy the final Vercel URL into the gateway's `CORS_ALLOWED_ORIGINS`, then redeploy only `recurringflex-gateway`.

## 4. Google OAuth setup

1. In Google Cloud Console, create an OAuth 2.0 Client of type **Web application**.
2. Add `https://<recurringflex-gateway-url>/login/oauth2/code/google` as an authorized redirect URI.
3. Set `GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GOOGLE_REDIRECT_URI`, `FRONTEND_URL`, and `GOOGLE_OAUTH2_ENABLED=true` on `recurringflex-user-service`.
4. Set `VITE_GOOGLE_AUTH_ENABLED=true` on Vercel only when backend OAuth is enabled.
5. Redeploy `recurringflex-user-service` and the frontend. Login and Register will then show **Continue with Google**.
6. If using the custom domain `https://domain.stackryze.com`, use that exact origin for `FRONTEND_URL`, `CORS_ALLOWED_ORIGINS`, and the Google authorized JavaScript origin.

## 5. Database migration

Apply `database/migrations/V1__google_oauth_notifications.sql` once to the `RecurringFlex` database if the target database was created before Google login/notifications. Apply `database/migrations/V2__admin_notifications.sql` once if the target database was created before admin in-app notifications; it widens `notifications.type` to `VARCHAR(30)` and allows `subscription_id` to be null. Hibernate `ddl-auto: update` normally creates the same schema automatically on startup, but it does not reliably alter existing MySQL column definitions.

The local-only `backend\.env` file is not used on Render. Set the same mail keys in the `recurringflex-subscription-service` environment dashboard.

## 6. First login and smoke test

* Admin account seeded by User Service: `admin` / `admin123`. Change this password before sharing the deployment.
* Register normal users through `POST /api/auth/register`.
* Confirm in the browser: login → plans → activate → subscriptions → payments/invoices.

## 7. Common failures

| Symptom | Fix |
|---|---|
| Browser CORS error | Update gateway `CORS_ALLOWED_ORIGINS` with the exact Vercel origin, no trailing slash, then redeploy the gateway. |
| `401` after login | `APP_JWT_SECRET` differs between gateway and business services, or the browser kept an old token. Clear localStorage and confirm one shared secret. |
| `502` / connection refused from gateway | Check private service logs and that all services are in the same Render region; confirm Eureka registration. |
| TiDB `Access denied` or SSL error | Recopy the public endpoint values from TiDB **Connect**, confirm the Render IP is allowed, and keep `useSSL=true&requireSSL=true&sslMode=VERIFY_IDENTITY&enabledTLSProtocols=TLSv1.2,TLSv1.3`. |
| First request is very slow | Free services are sleeping. Upgrade to Starter or keep the gateway/Eureka always on. |

## 8. Local validation before deploying

```powershell
cd "D:\ABC SOA PROJECT\backend"
.\mvnw.cmd clean test
.\mvnw.cmd package -DskipTests -q

cd "D:\ABC SOA PROJECT\frontend"
npm install
npm test
npm run build
```
