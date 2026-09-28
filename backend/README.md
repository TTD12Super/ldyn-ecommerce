# LDYN backend foundation

Java 21 / Spring Boot 3.5.16 modular monolith. Task 004 introduced the user schema;
Task 005 adds customer authentication. See [customer authentication](AUTHENTICATION.md)
for routes, security choices, provider limitations and operations.

Task 007 adds the [catalog foundation](CATALOG.md): published public products,
ADMIN catalog APIs, VI/EN categories/collections and canonical VND pricing.
Task 008 adds optional [gemology and jewelry attributes](GEMOLOGY.md), ADMIN
management APIs and customer-safe published product-detail sections.

## Build and verification

Use a JDK 21 and Maven 3.9+. Maven Enforcer rejects another Java major version.
On macOS, select the installed JDK with `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.

```bash
cd backend
mvn clean verify
```

From the repository root, `bash scripts/verify-backend.sh` runs the same lifecycle.
Surefire runs `*Test` unit tests; Failsafe runs `*IT` Spring integration and HTTP
contract tests. Reports are in ignored `target/surefire-reports/` and
`target/failsafe-reports/`. No separate formatter or static analyzer is configured.
Test JVMs load Mockito's agent explicitly because Spring Boot Test initializes
Mockito's inline support. This avoids dynamic self-attachment on Java 21. The
JVM's class-data-sharing warning is expected with this test-only agent.

The `test` profile exists **only in test resources**. Full-context tests override
its fallback datasource with isolated PostgreSQL Testcontainers, including
bootstrap/HTTP regressions now that V5 uses PostgreSQL JSONB constraints. Flyway
stays enabled and Hibernate stays in `validate` mode. Test configuration,
fixtures and the legacy test-only H2 dependency are excluded from the runnable jar.

Task 005 Level 4 runs `AuthSystemIT`: real HTTP through the embedded server and
Spring Security to PostgreSQL, using a test-only mailbox. The existing Playwright
frontend smoke suite remains a separate regression check. Run
`PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh` from the repository
root for the full auth flow in Chromium (existing e2e Node dependencies required).
No auth form UI is added.

## Runtime configuration

For the Task 003 Docker services and exact local startup commands, use the
[local infrastructure guide](../infra/docker/README.md).

Provide `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and
`SPRING_DATASOURCE_PASSWORD` through the environment or deployment secret store.
The URL must be a PostgreSQL JDBC URL. Optional `SERVER_PORT` defaults to 8080.
There are no default runtime credentials. Spring does not load `.env` files;
the name-only `.env.example` documents variables and is not a secret source.

```bash
# Local development: enable the file mailbox and HTTP cookies.
java -jar target/ldyn-backend-0.1.0-SNAPSHOT.jar \
  --spring.profiles.active=local --ldyn.auth.local-http=true
```

Customer email delivery is selected explicitly with `MAIL_ADAPTER` (the legacy
`LDYN_AUTH_MAIL_ADAPTER` name remains supported). The default `disabled` adapter
fails closed. The `local` Spring profile defaults to the `file` adapter, which
writes one-time verification and reset messages to `${java.io.tmpdir}/ldyn-mailbox`
without exposing a mailbox HTTP endpoint. Set `LDYN_AUTH_MAIL_DIRECTORY` to
change that local folder. Production SMTP uses `MAIL_ADAPTER=smtp`, `MAIL_HOST`,
`MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_FROM_ADDRESS`,
`MAIL_FROM_NAME` and `APP_FRONTEND_BASE_URL`; it never falls back to local files
and fails fast when host, credentials, sender or frontend URL are missing.
The local adapter does not deliver to Gmail or another external inbox; open the
latest mailbox file or configure SMTP before testing real delivery.

Normal startup requires a reachable PostgreSQL database. Hibernate uses
`ddl-auto=validate`, Open Session in View is off, and JDBC timestamps use UTC.
SQL script initialization is off. Flyway validates on migration, refuses `clean`,
and does not automatically baseline an existing schema. Flyway applies V1–V5:
`V1__initial_identity.sql`, `V2__customer_authentication.sql`,
`V3__rbac_admin_foundation.sql`, `V4__catalog_foundation.sql` and
`V5__gemology_product_model.sql`. V2 adds
customer credentials, sessions, challenges, provider identity keys and email
verification state. Authentication repositories use explicit parameterized JDBC
SQL for row locking; JPA continues to validate the `User` mapping. Migrations are
forward-only: an applied
migration is never edited; use a forward-fix migration or a compatible artifact
rollback when correction is required. No Dockerfile or Compose infrastructure is
introduced in this task.

## Module boundaries

`com.ldyn.LdynApplication` is the root. `common` contains shared technical web,
error and request-correlation components. Package documentation reserves the boundaries for
identity, catalog, gemology, certificate, media, inventory, cart, order, payment,
shipping, review, content, recommendation, notification, finance and audit.

Identity uses `web/dto`, `application`, `domain` and `infrastructure` packages.
Future modules may introduce the corresponding layers when needed. `common` must not depend on business modules. Modules must
use deliberate application interfaces/events rather than another module's repositories.

## HTTP and security foundation

`GET /api/v1/health` returns `200` and `{"status":"UP"}`. It is a liveness
check only; it makes no readiness, database-health or capacity claim. Other
requests follow the [customer authentication route policy](AUTHENTICATION.md).
Form login, HTTP Basic and the generated default user are absent. CSRF protection
and Spring Security response headers remain enabled. The identity module owns
security wiring; common contains only shared error and request-ID infrastructure.
Custom logout revokes LDYN sessions; default logout and saved-request caching are disabled.
Admin/RBAC belongs to Task 006.

`X-Request-ID` accepts one value containing 1–64 ASCII letters, digits, underscores
or hyphens. Missing, invalid or duplicate values are replaced with a UUID. The ID
is echoed in the response, stored in a request attribute and included in the
logging MDC for the request. It is an untrusted correlation label, never proof of
identity or authorization. MDC is restored after processing to avoid leaking IDs
between requests. Distributed tracing is outside this task.

API and security errors use `code`, `message`, `requestId`, and `fieldErrors`.
Each field error has `field` and `message`; rejected values are not returned.
HTTP failures and unknown exceptions use generic messages, without internal SQL,
stack traces, exception names or credentials. Future validation messages must
also avoid interpolating sensitive rejected values.

## Dependency rationale

Versions are pinned by the Spring Boot parent/BOM. The 3.5 line supplies the
requested [JUnit 5 foundation](https://docs.spring.io/spring-boot/3.5/reference/testing/index.html)
and [supports Java 21](https://docs.spring.io/spring-boot/3.5/system-requirements.html).

| Dependency | Purpose | License / scope |
| --- | --- | --- |
| Spring Boot Web, Validation, Data JPA, Security starters | Required MVC, Bean Validation, persistence configuration and request security | Apache 2.0 starters; transitive licenses retained |
| Flyway core and PostgreSQL database support | Required migration validation and PostgreSQL support | Apache 2.0 / runtime database extension |
| PostgreSQL JDBC driver | Required database connectivity | BSD 2-Clause / runtime |
| Spring Boot Test | JUnit 5, AssertJ, Spring testing and Mockito when needed | Apache 2.0 starter / test only |
| H2 | Isolated bootstrap tests before domain migrations | MPL 2.0 or EPL 1.0 / test only |
| Testcontainers JUnit Jupiter and PostgreSQL modules | Real PostgreSQL migration and JPA validation tests | MIT / test only |

| Bouncy Castle `bcprov-jdk18on` 1.84 | Required by Spring Security Argon2id password encoding | Bouncy Castle license / runtime |

These are established upstream projects; the Maven toolchain plugins are managed
by the Boot parent. Review upstream patch releases/advisories when upgrading.
No dependency vulnerability scanner is configured by this task, so successful
builds are not a vulnerability audit. No application dependency is added for a
feature that the JDK or existing Spring dependencies can already handle.

## Compatibility and rollback

No frontend or API consumer changes are required. The first migration is safe to
apply to an empty database and must remain immutable after it is applied. To
correct a deployed schema, add a new forward migration; do not use Flyway clean
or edit applied migrations. V2 is an additive expansion compatible with V1 code;
existing customers start unverified and no passwords are fabricated. See the auth
guide for forward-fix and provider-delivery considerations. Executable GitHub CI
belongs to a later task.
CI is N/A while `.github/workflows/` contains only its placeholder; Task 028 owns
CI quality gates.

## Notifications

Task 017 stores transactional notification attempts in `notifications` and
processes `OrderCreated` and `ShipmentRequested` outbox events asynchronously.
Local development writes `.eml` files to the temporary notification directory;
set `LDYN_NOTIFICATION_ADAPTER=smtp` with the existing Spring mail settings for
SMTP delivery. Delivery failures are retained with bounded attempts and can be
listed/retried by an admin through `/api/v1/admin/notifications`. Zalo remains
an integration point until business credentials and approved templates exist.
