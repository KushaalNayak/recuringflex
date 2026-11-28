# RecurringFlex — Recurring Revenue & Subscription Lifecycle Management Engine

A microservices-based subscription management platform for **RecurringFlex Systems** that handles
recurring billing plans, user plan activation, automated renewals, lifecycle status tracking
(`ACTIVE`, `EXPIRED`, `CANCELLED`), and mock payment authorization — with JWT security,
an API Gateway, and Eureka service discovery.

---

## 1. Architecture

```
                        ┌──────────────────────────┐
   React (Vite, JS) ──► │   API GATEWAY :8080      │  JWT validation on /api/users, /api/plans,
    localhost:5173       │  (Spring Cloud Gateway) │  /api/subscriptions, /api/payments
                        └───────────┬──────────────┘
                                    │ lb:// (load-balanced, discovered via Eureka)
        ┌──────────────┬────────────┴──────────────┬──────────────┐
        ▼              ▼                            ▼              ▼
 USER-SERVICE    SUBSCRIPTION-SERVICE          PAYMENT-SERVICE   EUREKA-SERVER
   :8081                :8082                       :8083           :8761
  JWT issue/        plans + subscription         mock payment      service registry
  validate, users   lifecycle engine             authorization
        │              │  Feign (service JWT)        ▲
        └──────────────┴─────────────────────────────┘
                    MySQL  (single schema: RecurringFlex)
              users · plans · subscriptions · payments
```

| Service | Port | Responsibility |
|---|---|---|
| `EUREKA-SERVER` | 8761 | Service discovery / registry |
| `API-GATEWAY` | 8080 | Single entry point, route predicates, JWT guard, CORS |
| `USER-SERVICE` | 8081 | Register/login, BCrypt, issues JWTs, user CRUD |
| `SUBSCRIPTION-SERVICE` | 8082 | Plans, activation, renewal, cancellation, auto-renewal and expiry scheduler |
| `PAYMENT-SERVICE` | 8083 | Mock payment authorization + payment ledger |
| Frontend | 5173 | React (JavaScript) subscription workspace |

**Service-to-service communication** uses **Feign** (load-balanced against Eureka) with a
service-level JWT injected via a `RequestInterceptor` (`FeignClientConfig.java`).

---

## 2. Tech Stack

- **Backend:** Java 21, Spring Boot 3.2.5, Spring Cloud 2023.0.1
  - Eureka `spring-cloud-starter-netflix-eureka-server`
  - Gateway `spring-cloud-starter-gateway`
  - OpenFeign, Spring Data JPA, Spring Security, JJWT 0.11.5
- **Database:** MySQL 8. All three services share one schema: **`RecurringFlex`**
  (tables `users`, `plans`, `subscriptions`, `payments`).
- **Frontend:** React 18, Vite 5, React Router 6, Axios (JavaScript)

---

## 3. Prerequisites

- JDK 21
- MySQL 8 running locally (only needed for the MySQL profile)
- Node.js 18+ / npm

---

## 4. Database Setup (MySQL)

Create the single schema (optional — services auto-create it with
`createDatabaseIfNotExist=true`):

```sql
-- db/init.sql
CREATE DATABASE IF NOT EXISTS RecurringFlex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

> **Important:** set your real DB credentials in each service's
> `src/main/resources/application.yml` (`spring.datasource.username` / `.password`).
> Example: `backend/user-service/src/main/resources/application.yml`

The `subscription` service seeds default plans (Basic, Pro, Enterprise, Student) on first start.

---

## 5. Run Instructions

> **Default manager account** (auto-seeded on first start of User Service): `admin` / `admin123`.
> Authorized workspace managers create accounts from the **User management** page in the same user panel.

### 5.1 Build the backend

```powershell
cd backend
.\mvnw.cmd clean package -DskipTests     # or: .\build.bat
```

### 5.2 Start the backend

MySQL (only profile):

```powershell
cd backend
.\start-all.bat
```

Startup order is handled by the script: `Eureka (15s)` → `Gateway (20s)` → the 3 services.

### 5.3 Start the frontend

```powershell
cd frontend
npm install
npm run dev        # http://localhost:5173
```

The Vite dev server proxies `/api` to the gateway on `localhost:8080` (`vite.config.js`).

---

## 6. Testing the Lifecycle

Run the React app, open `http://localhost:5173`, register a user, then:

1. **Workspace overview** — see active/expired/cancelled counts, collected revenue, recent payments, and available plans.
2. **Plans** → click **Subscribe** on any plan. Authorized managers can create or update plans and activate them for a selected account from the same panel.
   Activation calls **User Service** (validate user) → **Payment Service** (charge) → creates an
   `ACTIVE` subscription with `endDate = now + plan.durationDays`.
3. **Subscriptions** → **Renew** extends `endDate` and increments `renewalCount`
   (2nd payment authorization); **Cancel** sets `CANCELLED`.
4. **Automatic lifecycle** — the scheduler renews auto-renew subscriptions within 24 hours of expiry and flips other due `ACTIVE` subscriptions to `EXPIRED`.
   Workspace managers can also run the same check from the overview.

### Sample API walkthrough

```powershell
# register / login (open route)
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" `
  -d '{"username":"alice","email":"alice@rf.com","password":"secret123"}'

# capture the returned token, then use it below
curl http://localhost:8080/api/plans -H "Authorization: Bearer <TOKEN>"

curl -X POST http://localhost:8080/api/subscriptions/activate -H "Authorization: Bearer <TOKEN>" `
  -H "Content-Type: application/json" -d '{"userId":1,"planId":1,"autoRenew":true}'

curl -X POST http://localhost:8080/api/subscriptions/1/renew    -H "Authorization: Bearer <TOKEN>"
curl -X POST http://localhost:8080/api/subscriptions/1/cancel   -H "Authorization: Bearer <TOKEN>"
curl http://localhost:8080/api/payments -H "Authorization: Bearer <TOKEN>"
```

**Security check:** any protected route without a Bearer token returns
`401 Missing or malformed Authorization header` from the gateway.

---

## 7. API Reference (all via gateway :8080)

### User Service
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/auth/register` | – | register as a member + JWT |
| POST | `/api/auth/login` | – | login + JWT |
| GET | `/api/users` | manager JWT | list users |
| POST | `/api/users` | manager JWT | create a user or manager account |
| GET | `/api/users/{id}` | manager/service JWT`*` | user by id (used internally) |

### Subscription Service
| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/plans?all=false` | JWT | active plans (managers may request `all=true`) |
| POST | `/api/plans` | manager JWT | create plan |
| PUT/DELETE | `/api/plans/{id}` | manager JWT | update / deactivate plan |
| POST | `/api/subscriptions/activate` | JWT | activate own or manager-selected account (charges via Payment) |
| POST | `/api/subscriptions/{id}/renew` | owner/manager JWT | renew (extends + charges) |
| POST | `/api/subscriptions/{id}/cancel` | owner/manager JWT | cancel |
| GET | `/api/subscriptions` | manager JWT | all subscriptions |
| GET | `/api/subscriptions/user/{userId}` | owner/manager JWT | user's subscriptions |
| POST | `/api/subscriptions/expire-due` | manager JWT | create reminders, send expiry emails, renew due auto-renew subscriptions, and expire the rest |
| POST | `/api/notifications/send-mail` | manager JWT | send an email through the configured Gmail SMTP account |
| POST | `/api/notifications/send` | manager JWT | send in-app notifications to selected users |

### Payment Service (mock)
| Method | Path | Auth | Description |
|---|---|---|---|
| POST | `/api/payments/charge` | owner/manager/service JWT`*` | authorize + record payment |
| GET | `/api/payments` | manager JWT | all payments |
| GET | `/api/payments/user/{userId}` | owner/manager/service JWT | user's payments |

`*` internal service calls use a service-level JWT generated with the shared secret, so
USER-SERVICE and PAYMENT-SERVICE accept requests from SUBSCRIPTION-SERVICE transparently.

---

## 8. Project Structure

```
D:\ABC SOA PROJECT
├── backend/                      # Maven multi-module
│   ├── pom.xml                   # parent aggregator (+ Spring Cloud BOM)
│   ├── mvnw, mvnw.cmd            # Maven wrapper
│   ├── build.bat, start-all.bat
│   ├── eureka-server/
│   ├── api-gateway/              # JwtAuthFilter (GlobalFilter), CorsConfig, routes
│   ├── user-service/             # JWT issue, security, users
│   ├── subscription-service/     # lifecycle engine, scheduler, Feign clients
│   └── payment-service/          # mock gateway
├── frontend/                     # React (JavaScript) + Vite
│   └── src/
│       ├── context/AuthContext.jsx
│       ├── services/api.js + apiClient.js
│       ├── components/Layout.jsx
│       └── pages/{Login,Register,Dashboard,Plans,Subscriptions,Payments,Users}.jsx
└── db/
    └── init.sql
```

---

## 9. Inter-Service & Security Notes

- **Shared JWT secret:** configured once per service as `app.jwt.secret`
  (`RecurringFlexSuperSecretKeyForJWT2024JwtHmacSha256`) — all services + gateway validate
  the same tokens (HMAC-SHA256, JJWT).
- **Gmail SMTP:** subscription service mail is opt-in with `MAIL_ENABLED=true`; edit `backend\.env`
  and set `GMAIL_USERNAME`, `GMAIL_APP_PASSWORD`, `MAIL_FROM`, and `MAIL_FROM_NAME`. Use a Google App Password, not the
  OAuth client secret. Never put these values in `frontend\.env.local`; Expiry emails are sent about three days before the subscription end date.
- **Gateway:** rejects invalid/missing tokens (`JwtAuthFilter.java`) before routing; public
  path is `/api/auth/**`.
- **Unified panel:** authenticated users share one workspace. Member actions are scoped to the
  signed-in account; manager controls for users, plans, all records, and lifecycle checks stay
  inside that same workspace.
- **Feign:** `PaymentClient` / `UserClient` resolve `PAYMENT-SERVICE` / `USER-SERVICE`
  instances from Eureka; `FeignClientConfig` attaches a service JWT header to those calls.
- **Lifecycle scheduler:** `SubscriptionExpirationScheduler` (`@Scheduled`, every minute)
  renews auto-renew subscriptions due within 24 hours and transitions remaining due
  `ACTIVE` subscriptions to `EXPIRED`.

**Ports summary:** Eureka `8761` · Gateway `8080` · User `8081` · Subscription `8082` · Payment `8083` · Frontend `5173`

---

## 10. Deployment documentation

* Docker Compose, health checks, and cloud-readiness: `docs/03_DeploymentGuide.md`
* Vercel frontend + Render backend Blueprint steps: `docs/04_VercelRenderDeployment.md`
* Test commands and coverage: `docs/02_HowToRunJUnitTests.md`

Render Blueprint: `render.yaml` (root). Vercel SPA config: `frontend/vercel.json`.
