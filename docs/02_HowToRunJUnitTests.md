# RecurringFlex — Step-by-Step Guide to Running Tests

This guide explains how to run the automated tests for the RecurringFlex backend.
The suite contains three layers:

1. **Unit test** — Mockito/AssertJ tests with no Spring context, database, or network.
2. **Integration test** — Spring Boot `@SpringBootTest` + MockMvc against an in-memory H2 database; Feign clients are mocked.
3. **Contract test** — Jackson serialization tests that lock the JSON field names consumed by the frontend and other services.

No MySQL, Eureka, API gateway, or running service is required. The Maven wrapper is included in `backend/`.

---

## 1. Prerequisites

| Requirement | Check command | Expected |
|---|---|---|
| Java 21 JDK | `java -version` | `openjdk version "21..."` or equivalent |
| Maven wrapper | `.\mvnw.cmd -version` (Windows) / `./mvnw -version` (macOS/Linux) | `Apache Maven 3.9.6` |
| Internet on first run | — | Maven downloads JUnit/Mockito/AssertJ/H2 jars once |

---

## 2. What was added

`backend/pom.xml` declares these dependencies with `test` scope, inherited by every module:

* `org.springframework.boot:spring-boot-starter-test` — JUnit Jupiter 5, Mockito, AssertJ, Spring Test/MockMvc
* `org.springframework.boot:spring-boot-starter-validation` — `@Valid`, `@NotBlank`, `@NotNull`, `@Positive`
* `com.h2database:h2` — in-memory database for integration tests

| Module | Test classes | What is covered |
|---|---|---|
| `eureka-server` | — | Configuration only; no business logic to unit test |
| `api-gateway` | `JwtAuthFilterTest` | Public path, OAuth endpoint, and CORS preflight bypass; missing/invalid token → 401, valid token forwarding, filter order |
| `user-service` | `UserServiceTest`, `GoogleOAuth2ServiceTest`, `UserControllerTest`, `JwtUtilTest`, `JwtAuthFilterTest`, `UserApiIntegrationTest`, `ApiContractTest` | Registration validation, password hashing, duplicate checks, login, Google account creation/linking, JWT issue/validation, HTTP status mapping, security context population, real MockMvc requests against H2, admin role enforcement, response JSON contract |
| `subscription-service` | `SubscriptionServiceTest`, `SpendingInsightsServiceTest`, `NotificationServiceTest`, `AdminNotificationServiceTest`, `EmailServiceTest`, `SubscriptionMailServiceTest`, `PlanServiceTest`, `SubscriptionExpirationSchedulerTest`, `JwtUtilTest`, `JwtAuthFilterTest`, `FallbackClientTest`, `SubscriptionApiIntegrationTest`, `ApiContractTest` | Plan duration rules, activation/charge, renewal windows, cancellation, expiry, spending aggregation, expiry reminders, admin in-app notifications, Gmail SMTP sending, three-day expiry emails, notification ownership, Feign fallbacks, JWT validation, MockMvc/H2 activation, admin-only mail/notification/plan mutations, response JSON contract |
| `payment-service` | `PaymentServiceTest`, `PaymentControllerTest`, `InvoiceServiceTest`, `JwtUtilTest`, `PaymentApiIntegrationTest`, `ApiContractTest` | SUCCESS/FAILED authorisation rules, defaults, ownership/admin checks, 400/401/403 responses, invoice generation and lookup, MockMvc/H2 end-to-end payment + invoice flow, response JSON contract |

Integration test profiles live in:

```text
backend/user-service/src/test/resources/application-test.yml
backend/subscription-service/src/test/resources/application-test.yml
backend/payment-service/src/test/resources/application-test.yml
```

They use `jdbc:h2:mem:<service>db`, `ddl-auto: create-drop`, disabled Eureka registration, and mocked `UserClient`/`PaymentClient` beans.

---

## 3. Run all tests (recommended first run)

Open a terminal in the repository root and run:

```powershell
cd "D:\ABC SOA PROJECT\backend"
.\mvnw.cmd clean test
```

On macOS/Linux:

```bash
cd backend
./mvnw clean test
```

Maven builds the modules in reactor order and runs each module's tests. A successful run ends with:

```text
[INFO] Reactor Summary for RecurringFlex Backend 1.0.0:
[INFO] Eureka Server ........................ SUCCESS
[INFO] API Gateway .......................... SUCCESS
[INFO] User Service ......................... SUCCESS
[INFO] Subscription Service ................. SUCCESS
[INFO] Payment Service ...................... SUCCESS
[INFO] BUILD SUCCESS
```

Each module also prints a line like:

```text
[INFO] Tests run: 24, Failures: 0, Errors: 0, Skipped: 0
```

`BUILD SUCCESS` with zero failures/errors means every unit, integration, and contract test passed.

---

## 4. Run tests for one module

Use `-pl <module-name>` from the `backend` folder:

```powershell
.\mvnw.cmd test -pl user-service
.\mvnw.cmd test -pl subscription-service
.\mvnw.cmd test -pl payment-service
.\mvnw.cmd test -pl api-gateway
```

To resume after a failure in a later module:

```powershell
.\mvnw.cmd test -rf :payment-service
```

---

## 5. Run one test class or one test method

From the `backend` folder:

```powershell
.\mvnw.cmd test -pl user-service -Dtest=UserServiceTest
.\mvnw.cmd test -pl user-service -Dtest=UserServiceTest#registerNormalizesInputHashesPasswordAndReturnsToken
.\mvnw.cmd test -pl payment-service -Dtest=PaymentApiIntegrationTest
.\mvnw.cmd test -pl payment-service -Dtest=ApiContractTest
```

If a class name exists in more than one module, keep `-pl` so Maven knows which module to run it in.

---

## 6. Run tests as part of a full build

The normal build script skips tests (`build.bat` uses `-DskipTests`). To build the JARs **and** run all tests:

```powershell
.\mvnw.cmd clean package
```

Test reports are written to:

```text
backend/<module>/target/surefire-reports/
```

Open `TEST-*.xml` for machine-readable results or `*.txt` for a short summary.

---

## 7. How to read a failure

1. Maven prints the failing test class and method name, e.g. `SubscriptionApiIntegrationTest.activationRequiresJwt`.
2. Scroll up to the assertion message; AssertJ shows expected vs. actual.
3. If Mockito reports `UnnecessaryStubbingException`, a `when(...)` in the test is never used — delete it or move it into the test that needs it.
4. If Mockito reports `Wanted but not invoked`, production code did not call the expected collaborator — check the code path.
5. For `403` where `401` was expected, check that `SecurityConfig.exceptionHandling(...)` sets an `authenticationEntryPoint`.
6. Re-run just that method with `-Dtest=ClassName#methodName` while fixing it.

---

## 8. Adding a new test

1. Create a class under `src/test/java/<same package as the class under test>/`.
2. Name it `<ClassName>Test.java` so Surefire discovers it.
3. Use JUnit 5 (`org.junit.jupiter.api.Test`) and Mockito (`@ExtendWith(MockitoExtension.class)`, `@Mock`, `@InjectMocks`) for unit tests.
4. Use `@SpringBootTest`, `@AutoConfigureMockMvc`, and `@ActiveProfiles("test")` for integration tests; add `@MockBean` for any Feign client.
5. For classes with `@Value` fields, set the field with `ReflectionTestUtils.setField(object, "fieldName", value)`.
6. Run only the new class first, then run the whole suite again (section 3).

---

## 9. Troubleshooting

| Symptom | Fix |
|---|---|
| `JAVA_HOME` error or `class file has wrong version 65` | Install/select a Java 21 JDK; run `java -version` again. |
| `mvnw.cmd is not recognized` | Run the command from `backend/`, or use `.\mvnw.cmd` with the leading `.\` in PowerShell. |
| Download failures on first run | Check internet/proxy settings; Maven caches dependencies under `~/.m2/repository`. |
| `Connection refused` to MySQL / Eureka | Only `@SpringBootTest` classes should start Spring, and they use `application-test.yml` with H2 and Eureka disabled. Check that `@ActiveProfiles("test")` is present. |
| `Table "USERS" not found` | Ensure `spring.jpa.hibernate.ddl-auto: create-drop` is active in the test profile. |
| `Tests run: 0` | Ensure the class name ends in `Test` and that `-Dtest` matches the class name. |
| Stale failures after changing code | Run `.\mvnw.cmd clean test` to force recompilation. |

---

## 10. Quick command cheat sheet

```powershell
cd "D:\ABC SOA PROJECT\backend"
.\mvnw.cmd test                                # all tests, all modules
.\mvnw.cmd clean test                          # clean rebuild + all tests
.\mvnw.cmd test -pl user-service               # one module
.\mvnw.cmd test -pl user-service -Dtest=UserApiIntegrationTest
.\mvnw.cmd test -rf :payment-service           # resume after a failure
.\mvnw.cmd package -DskipTests -q              # rebuild deployable JARs
```

Frontend utility tests use Node's built-in test runner:

```powershell
cd "D:\ABC SOA PROJECT\frontend"
npm test
```
