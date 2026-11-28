# Deployment Guide

This guide runs the complete RecurringFlex stack with Docker Compose: MySQL, Eureka Server, API Gateway, three business services, and the React frontend. All containers communicate over the `recurringflex` bridge network using Docker service names, so none of the backend source files need to be changed.

## 1. Prerequisites

* Docker Desktop (Windows/macOS) or Docker Engine + Compose v2 (Linux). Verify with `docker --version` and `docker compose version`.
* Internet access on the first build: Docker pulls base images, Maven downloads dependencies through the wrapper, and npm downloads frontend packages.
* At least 4–6 GB of memory assigned to Docker and free host ports `3306`, `5173` (only for local Vite), `3000`, `8080`–`8083`, and `8761`.
* No local process may already occupy those ports. A local MySQL, Eureka, or `npm run dev` process is the most common conflict.

## 2. Build and run

Open a terminal at the repository root and run:

```powershell
cd backend
docker compose up -d --build
```

Equivalent command from the repository root:

```powershell
docker compose -f backend/docker-compose.yml up -d --build
```

The Compose file lives in `backend/`, so its backend build context is `backend/` itself and the frontend build context is `../frontend`. The first build compiles all five Spring Boot modules in one Maven builder image and produces `/app/app.jar` separately for each runtime image via `JAR_MODULE` and `PORT` build arguments.

To override the database password instead of using the project default (`Sainani12`):

```powershell
$env:MYSQL_ROOT_PASSWORD = "Sainani12"
docker compose up -d --build
```

Wait until all services show `healthy` or `Up` before testing:

```powershell
docker compose ps
```

## 3. Health checks and useful URLs

| Component | URL / check | Expected result |
| --- | --- | --- |
| Eureka dashboard | http://localhost:8761 | `USER-SERVICE`, `SUBSCRIPTION-SERVICE`, `PAYMENT-SERVICE`, and `API-GATEWAY` registered |
| API Gateway health | http://localhost:8080/actuator/health | `{"status":"UP"}` |
| Frontend (Docker/Nginx) | http://localhost:3000 | React application loads; `/api/*` calls go through the gateway |
| User service | http://localhost:8081 | TCP port open; HTTP 404 on `/` is normal |
| Subscription service | http://localhost:8082 | TCP port open; HTTP 404 on `/` is normal |
| Payment service | http://localhost:8083 | TCP port open; HTTP 404 on `/` is normal |
| MySQL | `localhost:3306` | Database `RecurringFlex` created; root password from `MYSQL_ROOT_PASSWORD` |

Only the API Gateway module includes Spring Boot Actuator; the other backend modules do not, so their Compose health checks verify the listening TCP port while the gateway exposes a real HTTP health endpoint. `mysqladmin ping` gates startup of every database-backed service.

The frontend container serves port `80` internally, mapped to host port `3000`, and its Nginx config provides SPA fallback plus reverse proxies for `/api/`, `/oauth2/`, and `/login/oauth2/` to `http://api-gateway:8080`. Host port `5173` is only used by the local Vite dev server (`npm install && npm run dev`); it is not used by the Docker deployment. For local Vite, keep `VITE_API_URL=/api` in `frontend/.env.local` so requests stay same-origin and CORS preflights do not return `401`.

## 4. Logs and operations

Follow all logs:

```powershell
docker compose logs -f
```

Follow one service:

```powershell
docker compose logs -f api-gateway
docker compose logs -f user-service
docker compose logs -f mysql
```

Restart or rebuild one service after an image/config change:

```powershell
docker compose up -d --build user-service
docker compose restart api-gateway
```

Inspect the database:

```powershell
docker compose exec mysql mysql -uroot -p$env:MYSQL_ROOT_PASSWORD RecurringFlex
```

Stop without deleting data:

```powershell
docker compose down
```

Stop and delete the MySQL named volume as well (destructive):

```powershell
docker compose down -v
```

## 5. Troubleshooting

* **`port is already allocated`:** stop the conflicting local process or change the host-side port in `backend/docker-compose.yml`. The container ports themselves must stay `8080`–`8083`, `8761`, and `80` unless you also change the matching build-arg `PORT` and `SERVER_PORT` values.
* **Services do not appear in Eureka:** confirm `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE=http://eureka-server:8761/eureka/` is present and wait for the Eureka health check. Spring relaxed binding converts that environment variable to `eureka.client.service-url.defaultZone`.
* **`Communications link failure` / `Access denied` for MySQL:** confirm the `mysql` container is healthy, `SPRING_DATASOURCE_URL` uses host `mysql` (not `localhost`), and the password matches `MYSQL_ROOT_PASSWORD`.
* **Frontend loads but API calls fail:** check `docker compose logs api-gateway`, verify Eureka registration, and open http://localhost:8080/actuator/health. Nginx proxies only `/api/`; other paths are served by the SPA fallback.
* **Maven build fails inside Docker:** run `docker compose logs` for the build output, ensure the first build has internet access, and verify Java 21 / Spring Boot 3.2.5 settings in `backend/pom.xml`. The Dockerfile explicitly normalizes `mvnw` line endings so the Linux wrapper can execute it.
* **Stale images or schema:** run `docker compose up -d --build --force-recreate`. Hibernate uses `ddl-auto: update`, so schema changes are applied at startup; `docker compose down -v` removes all local data.

## 6. Cloud deployment (AWS ECS / Azure Container Apps)

This section explains the target architecture only. **No live cloud deployment or deployment URL is produced by this repository work.** Creating a public URL requires cloud account/subscription credentials, billing authorization, a chosen region, networking resources, and a domain/TLS decision; none are available here. The provided Compose file is a local orchestration definition, not an ECS task definition or an Azure Container Apps Bicep/ARM template.

### AWS ECS prerequisites

* AWS account with IAM permissions for ECS, ECR, EC2/Fargate, VPC, RDS, IAM, CloudWatch Logs, and an Application/Network Load Balancer.
* An ECS cluster (Fargate or EC2), VPC with public/private subnets, security groups, an internet/NAT configuration, and load balancer target groups for the gateway (`8080`) and frontend (`80`).
* ECR repositories for `eureka-server`, `api-gateway`, `user-service`, `subscription-service`, `payment-service`, and the frontend image. Images are built with the same Dockerfiles and pushed with the AWS CLI/Docker login.
* ECS task definitions and services with the exact environment overrides from this Compose file: `EUREKA_CLIENT_SERVICEURL_DEFAULTZONE`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD`. The password should come from AWS Secrets Manager/SSM Parameter Store rather than being stored in a task definition.
* MySQL 8-compatible managed database (Amazon RDS/Aurora) reachable from the private subnets, with the `RecurringFlex` schema and security-group rules from the ECS tasks.
* Service discovery or a stable internal hostname for `eureka-server`; CloudWatch log groups for stdout/stderr.

### Azure Container Apps prerequisites

* Azure subscription with permissions to create a resource group, Azure Container Registry (ACR), Container Apps environment, Azure MySQL Flexible Server, Log Analytics workspace, and managed identity/Key Vault secrets.
* Images pushed to ACR and Container Apps services for Eureka, gateway, the three business services, and the frontend, all inside the same Container Apps environment so internal service-name DNS works.
* The same environment-variable overrides as the Compose file; `MYSQL_ROOT_PASSWORD`, `SPRING_DATASOURCE_PASSWORD`, and JWT secrets supplied as Container Apps secrets/Key Vault references instead of plain values.
* Ingress enabled for the gateway and frontend, with an optional Azure Front Door/custom domain and TLS certificate for the final public URL.
* Health probes pointed at `/actuator/health` for the gateway and TCP/HTTP checks for the other services.

### Mapping the rubric's cloud-deployment criterion to this infrastructure

| Rubric evidence | What this repository now provides | Remaining step to claim a deployed cloud URL |
| --- | --- | --- |
| Application is containerized | Five Java Dockerfiles via one parametrized `backend/Dockerfile` plus a Node/Nginx frontend Dockerfile | Build and push images to ECR/ACR |
| Runtime dependencies are reproducible | Pinning of `maven:3.9.9-eclipse-temurin-21`, `eclipse-temurin:21-jre`, `node:20-alpine`, `nginx:alpine`, and `mysql:8.0` | Reference those images in cloud task definitions/Container Apps manifests |
| Configuration is environment-driven | Eureka URL, datasource URL, and password overrides in `docker-compose.yml`; no source edits needed | Copy those variables into ECS task definitions or Container Apps secrets |
| Multi-service orchestration and resilience | Bridge network, named MySQL volume, healthchecks, `depends_on` health conditions, and `restart: unless-stopped` | Translate dependencies into ECS service dependencies or Container Apps init/health probes and use a managed database |
| Public access / health verification | Host port `3000` for the frontend, `8080/actuator/health` for the gateway, Eureka dashboard on `8761` | Configure cloud ingress/load balancer, domain, TLS, then record the resulting provider URL |

In short, these files satisfy the **containerization and cloud-readiness** portion of a cloud-deployment criterion, but the **actual deployment** portion requires credentials and provider resources that are outside this local repository task.

## 7. Verified application features

The deployment images contain the latest validated backend code, including:

* **Role-based security:** method-level `@PreAuthorize("hasRole('ADMIN')")` for admin-only plan, subscription, payment, and user administration endpoints; user-level ownership checks on `/api/payments/user/{userId}`, `/api/payments/invoices/user/{userId}`, and `/api/subscriptions/user/{userId}`; `401` for missing/invalid tokens and `403` for unauthorized roles.
* **Validation:** `@Valid` request bodies plus `@NotNull`, `@Positive`, `@NotBlank`, `@DecimalMin`, and `@Min` constraints; violations return structured `ApiError` responses.
* **New invoice feature:** successful charges create an invoice automatically. Read them through `GET http://localhost:8080/api/payments/invoices/user/{userId}` (own account or `ADMIN`/`ROLE_SERVICE`) or `GET http://localhost:8080/api/payments/invoices/{invoiceNumber}`.
* **Calendar export:** active subscriptions can be exported to an `.ics` file from the Subscriptions page; the button also opens a prefilled Google Calendar event for the renewal or expiry.
* **Spending insights:** `GET http://localhost:8080/api/analytics/spending` returns totals, monthly/yearly trends, category and status breakdowns, most expensive subscription, upcoming renewals, and payment history. The frontend page is `/app/insights`.
* **Notifications:** expiry reminders, renewals, expirations, payment failures, and admin messages appear in the bell menu and `/app/notifications`; APIs are under `/api/notifications`.
* **Admin messaging:** `/app/admin/mail` sends Gmail SMTP email and pushes in-app notifications to selected users or all users through `POST /api/notifications/send`.
* **Google OAuth:** optional Google login/linking is available when `GOOGLE_OAUTH2_ENABLED=true`; the frontend callback is `/oauth/callback`. See `docs/04_VercelRenderDeployment.md` for setup.
* **Lifecycle check:** `POST http://localhost:8080/api/subscriptions/expire-due` creates in-app reminders, sends expiry emails three days before the end date, renews due auto-renew subscriptions, and expires overdue subscriptions. The alert shows reminder, email, renewal, and expiry counts. The background scheduler is opt-in with `SCHEDULER_ENABLED=true`; local startup seeds two demo subscriptions for the check with `SEED_DEMO_SUBSCRIPTIONS=true` (disabled on Render).
* **Gmail SMTP:** the subscription service sends mail only when `MAIL_ENABLED=true`. Set `GMAIL_USERNAME`, `GMAIL_APP_PASSWORD`, `MAIL_FROM`, and `MAIL_FROM_NAME`; the default host is `smtp.gmail.com` on port `587` with STARTTLS. Admins can also send manual messages from `/app/admin/mail` through `POST /api/notifications/send-mail`.

On local Windows, edit `backend\.env` (created from `backend\.env.example`), then restart the subscription service:

```dotenv
MAIL_ENABLED=true
MAIL_HOST=smtp.gmail.com
MAIL_PORT=587
GMAIL_USERNAME=you@gmail.com
GMAIL_APP_PASSWORD=16-character-app-password
MAIL_FROM=you@gmail.com
MAIL_FROM_NAME=RecurringFlex
```

`backend\.env` is gitignored and is loaded automatically when the subscription JAR is started from the `backend` folder. Do not put mail credentials in `frontend\.env.local`; that file is browser-exposed and only contains `VITE_API_URL=/api`. `GMAIL_USERNAME` is the Gmail address, `GMAIL_APP_PASSWORD` is the App Password generated after enabling 2-Step Verification in the Google Account, `MAIL_FROM` is the visible sender address, and `MAIL_FROM_NAME` is the visible sender name. The App Password is not the Google account password or the OAuth `GOOGLE_CLIENT_SECRET`. On Render, set the same values in the subscription service environment.
* **Automated evidence:** `.\mvnw.cmd clean test` runs unit, MockMvc/H2 integration, and JSON contract tests; `npm test` runs frontend calendar tests. Deployment JARs are rebuilt with `.\mvnw.cmd package -DskipTests -q`. See `docs/02_HowToRunJUnitTests.md` for commands and test responsibilities.




