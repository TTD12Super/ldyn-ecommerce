# LDYN local infrastructure

Task 003 provides PostgreSQL, Redis and RabbitMQ for local development only.
Run commands below from the repository root. Use Docker Desktop (or Docker Engine)
with Docker Compose supporting `up --wait` and a running local Docker daemon.
The backend requires Java 21 and Maven 3.9+.

## Configuration

The Compose project is named `ldyn-local`. All published ports bind only to
`127.0.0.1`; the services communicate on their project-scoped Docker network.
Named volumes preserve PostgreSQL, Redis AOF and RabbitMQ state. RabbitMQ has a
stable hostname so its persisted node identity survives container recreation.
No business schema, queues, exchanges, consumers or backend integrations are added.

| Service | Image | Host address | Public local-only defaults |
| --- | --- | --- | --- |
| PostgreSQL | `postgres:17.11-bookworm` | `127.0.0.1:15432` | Database/user `ldyn_local`, password `ldyn_local_postgres_only` |
| Redis | `redis:7.4.11-bookworm` | `127.0.0.1:16379` | Password `ldyn_local_redis_only` |
| RabbitMQ AMQP | `rabbitmq:4.3.5-management` | `127.0.0.1:5673` | User `ldyn_local`, password `ldyn_local_rabbitmq_only`, vhost `/` |
| RabbitMQ management | Same broker | `http://127.0.0.1:15673` | Same local broker credentials |

These deliberately public passwords are not secrets and must never be reused
outside this local stack. PostgreSQL's image bootstrap user is a local superuser;
production database roles are outside this task. Patch versions are explicit;
updates require a fresh startup/connectivity check. Tags can receive upstream
image rebuilds, so this is not an immutable image-digest lock.

No environment file is required for the defaults. Optional overrides:

```bash
cp -n infra/docker/.env.example infra/docker/.env
# Edit infra/docker/.env with local-only values if needed.
```

The example retains the repository's name-only convention; blank values use
Compose's defaults. `.env` is ignored by Git. Keep overrides shell-compatible
because the backend example below loads the same trusted local file. Compose
also accepts exported environment variables; those take precedence over `.env`.
Avoid conflicting exports when following the backend example: keep local overrides
in one place so Compose and the backend use the same values.
Port overrides are `POSTGRES_PORT`, `REDIS_PORT`, `RABBITMQ_PORT` and
`RABBITMQ_MANAGEMENT_PORT`.

Changing initialization credentials/database names does not rewrite existing
PostgreSQL or RabbitMQ volumes. Keep the original values, deliberately update the
local service credentials, or intentionally reset this project's disposable data.
Never use real credentials here or share resolved `docker compose config` output
after setting private overrides.

## Start and inspect

```bash
docker --version
docker compose version
docker info
docker compose -f infra/docker/docker-compose.yml config --quiet
docker compose -f infra/docker/docker-compose.yml up -d --wait --wait-timeout 180
docker compose -f infra/docker/docker-compose.yml ps
```

`up --wait` checks readiness instead of relying on a fixed sleep. PostgreSQL uses
TCP `pg_isready`; Redis must return an authenticated `PONG`; RabbitMQ checks that
the broker is running, has no local resource alarms, and accepts listener connections.
These three services are independent, so no artificial `depends_on` chain is needed.
There is no automatic service restart policy: inspect failures explicitly.

## Service connectivity smoke

These checks authenticate with the container's configured local credentials and
perform no business writes. PostgreSQL uses TCP so password authentication is
tested; RabbitMQ checks listeners and verifies its application credentials.

```bash
docker compose -f infra/docker/docker-compose.yml exec -T postgres sh -ec \
  'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "SELECT 1 AS connected;"'

docker compose -f infra/docker/docker-compose.yml exec -T redis sh -ec \
  'test "$(REDISCLI_AUTH="$REDIS_PASSWORD" redis-cli ping)" = PONG && echo PONG'

docker compose -f infra/docker/docker-compose.yml exec -T rabbitmq \
  rabbitmq-diagnostics -q check_port_connectivity
docker compose -f infra/docker/docker-compose.yml exec -T rabbitmq sh -ec \
  'rabbitmqctl -q authenticate_user "$RABBITMQ_DEFAULT_USER" "$RABBITMQ_DEFAULT_PASS"'
```

RabbitMQ management is an optional local inspection UI, not a new LDYN API.
The image supplies only its built-in broker resources. No application-specific
queue/exchange definitions are provisioned.

## Run the backend against local PostgreSQL

Use a separate terminal at the repository root after all services are healthy:

```bash
# macOS: select the installed Java 21; on other systems select JDK 21 equivalently.
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
java --version
mvn --version

# Keep local PostgreSQL exports out of the isolated H2 regression test profile.
(
  unset SPRING_DATASOURCE_URL SPRING_DATASOURCE_USERNAME SPRING_DATASOURCE_PASSWORD SPRING_PROFILES_ACTIVE
  mvn -f backend/pom.xml clean verify
)

# Load only your trusted, shell-compatible local configuration, if present.
set -a
if [ -f infra/docker/.env ]; then . infra/docker/.env; fi
set +a
export SPRING_DATASOURCE_URL="jdbc:postgresql://127.0.0.1:${POSTGRES_PORT:-15432}/${POSTGRES_DB:-ldyn_local}"
export SPRING_DATASOURCE_USERNAME="${POSTGRES_USER:-ldyn_local}"
export SPRING_DATASOURCE_PASSWORD="${POSTGRES_PASSWORD:-ldyn_local_postgres_only}"
export SPRING_PROFILES_ACTIVE=local
export SERVER_ADDRESS=127.0.0.1
export SERVER_PORT=18080

java -jar backend/target/ldyn-backend-0.1.0-SNAPSHOT.jar --ldyn.auth.local-http=true
```

This uses the normal application configuration, not the H2 test profile. Startup
must show a PostgreSQL connection, Flyway validation and JPA initialization.
The local profile writes verification and password-reset messages to
`${java.io.tmpdir}/ldyn-mailbox`; it does not send to external inboxes. Set the
SMTP variables documented in `backend/README.md` when real email delivery is needed.
Hibernate remains `ddl-auto=validate`; Flyway remains enabled. Task 004 created
`users`; Task 005 adds customer authentication tables and verification state. See
[authentication configuration](../../backend/AUTHENTICATION.md). No
catalog, cart, order or payment tables are expected yet.
The existing liveness endpoint alone does not prove database readiness:

```bash
curl --fail http://127.0.0.1:18080/api/v1/health
docker compose -f infra/docker/docker-compose.yml exec -T postgres sh -ec \
  'PGPASSWORD="$POSTGRES_PASSWORD" psql -h 127.0.0.1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -v ON_ERROR_STOP=1 -c "SELECT tablename FROM pg_tables WHERE schemaname = '\''public'\'';"'
```

Stop the backend with Ctrl-C before stopping infrastructure. Java 25 fails the
project's required toolchain check; fix `JAVA_HOME`, never weaken Maven Enforcer.
Redis/RabbitMQ client dependencies do not exist in the backend yet. Their protocol
and authentication smoke checks above verify the infrastructure; caching/messaging
application integration belongs to future tasks.

## Stop, restart, and intentionally reset

Normal teardown preserves all named volumes:

```bash
docker compose -f infra/docker/docker-compose.yml down
docker compose -f infra/docker/docker-compose.yml ps -a
docker volume ls --filter label=com.docker.compose.project=ldyn-local
```

Run `up -d --wait --wait-timeout 180` again with the same file/configuration to
recreate the stack, repeat the connectivity checks, and verify startup with retained
volumes. For temporary suspension without removing containers, use `stop`.

Only when you explicitly intend to erase **this project's local data**:

```bash
docker compose -f infra/docker/docker-compose.yml down --volumes
```

That reset removes PostgreSQL, Redis and RabbitMQ volumes permanently; there is no
automatic recovery without your own backup. Never use a global Docker prune.
Rollback of Task 003 is a normal `down` followed by reverting these infrastructure
files; retained volumes remain available. No database migration rollback is needed.

## Verification scope and troubleshooting

Task 003 Unit/API levels are N/A: only Compose and documentation are introduced,
with no application code or API contract. Integration requires all three service
checks plus real backend PostgreSQL startup. System testing requires health-based
startup, connectivity, normal teardown and restart. Existing backend/frontend/E2E
suites remain regression checks. CI is N/A until Task 028 introduces executable workflows.

If Docker commands hang, check Docker Desktop/Engine first; do not infer healthy
services from the YAML. If a published port is occupied, set its documented local
override. For startup failures inspect `docker compose -f infra/docker/docker-compose.yml
logs --tail=100 SERVICE`, keeping local configuration and logs private when needed.

References: [Compose health-based startup](https://docs.docker.com/reference/cli/docker/compose/up/),
[official PostgreSQL images](https://github.com/docker-library/official-images/blob/master/library/postgres),
[official Redis images](https://github.com/docker-library/official-images/blob/master/library/redis),
[official RabbitMQ images](https://github.com/docker-library/official-images/blob/master/library/rabbitmq).
