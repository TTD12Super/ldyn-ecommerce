# LDYN backend foundation

Task 002 creates a Java 21 / Spring Boot 3.5.16 Maven modular monolith. Task 004
owns the first database schema. No business module is implemented here.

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

The `test` profile exists **only in test resources** and uses an isolated,
in-memory H2 database for fast bootstrap and HTTP regression tests. Flyway stays
enabled and Hibernate stays in `validate` mode. H2 checks wiring and the portable
mapping, while `DatabaseFoundationIT` uses PostgreSQL Testcontainers as the
authoritative migration, constraint and PostgreSQL-dialect proof. H2, test
configuration and test fixture endpoints are excluded from the runnable jar.

Level 4 is N/A for this task: there is no connected frontend/backend customer or
admin flow. Existing frontend/browser smoke tests remain regression checks.

## Runtime configuration

For the Task 003 Docker services and exact local startup commands, use the
[local infrastructure guide](../infra/docker/README.md).

Provide `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` and
`SPRING_DATASOURCE_PASSWORD` through the environment or deployment secret store.
The URL must be a PostgreSQL JDBC URL. Optional `SERVER_PORT` defaults to 8080.
There are no default runtime credentials. Spring does not load `.env` files;
the name-only `.env.example` documents variables and is not a secret source.

```bash
java -jar target/ldyn-backend-0.1.0-SNAPSHOT.jar
```

Normal startup requires a reachable PostgreSQL database. Hibernate uses
`ddl-auto=validate`, Open Session in View is off, and JDBC timestamps use UTC.
SQL script initialization is off. Flyway validates on migration, refuses `clean`,
and does not automatically baseline an existing schema. Flyway currently applies
`V1__initial_identity.sql`, which creates only the minimal `users` identity
foundation. No credentials, tokens, repositories, services, controllers or
business tables are included. Future migrations are forward-only: an applied
migration is never edited; use a forward-fix migration or a compatible artifact
rollback when correction is required. No Dockerfile or Compose infrastructure is
introduced in this task.

## Module boundaries

`com.ldyn.LdynApplication` is the root. `common` contains shared technical web,
error and security components. Package documentation reserves the boundaries for
identity, catalog, gemology, certificate, media, inventory, cart, order, payment,
shipping, review, content, recommendation, notification, finance and audit.

Future modules may introduce `api`, `application`, `domain` and `infrastructure`
packages when needed. `common` must not depend on business modules. Modules must
use deliberate application interfaces/events rather than another module's repositories.

## HTTP and security foundation

`GET /api/v1/health` returns `200` and `{"status":"UP"}`. It is a liveness
check only; it makes no readiness, database-health or capacity claim. Other
requests are denied. Form login, HTTP Basic and the generated default user are
absent. CSRF protection and Spring Security response headers remain enabled.
Default logout and saved-request caching are disabled until an identity flow exists.
There is no authentication implementation, role model, public business API or
broad CORS policy.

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

These are established upstream projects; the Maven toolchain plugins are managed
by the Boot parent. Review upstream patch releases/advisories when upgrading.
No dependency vulnerability scanner is configured by this task, so successful
builds are not a vulnerability audit. No application dependency is added for a
feature that the JDK or existing Spring dependencies can already handle.

## Compatibility and rollback

No frontend or API consumer changes are required. The first migration is safe to
apply to an empty database and must remain immutable after it is applied. To
correct a deployed schema, add a new forward migration; do not use Flyway clean
or edit `V1__initial_identity.sql`. Full identity behavior, repositories,
PostgreSQL transaction coverage and executable GitHub CI belong to later tasks.
CI is N/A while `.github/workflows/` contains only its placeholder; Task 028 owns
CI quality gates.
