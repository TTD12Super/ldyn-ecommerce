#!/usr/bin/env bash
set -euo pipefail

if [[ "${LDYN_DEV_SEED:-}" != "1" ]]; then
  echo "Refusing to seed: set LDYN_DEV_SEED=1 for the local database." >&2
  exit 1
fi
active_context="${SPRING_PROFILES_ACTIVE:-},${LDYN_ENV:-}"
if [[ "$active_context" == *prod* || "$active_context" == *production* ]]; then
  echo "Refusing to seed a production profile." >&2
  exit 1
fi

script_dir="$(cd "$(dirname "$0")" && pwd)"
sql_file="$script_dir/seed-sample-products.sql"
db_name="${PGDATABASE:-ldyn_local}"
db_user="${PGUSER:-ldyn_local}"

if command -v psql >/dev/null 2>&1; then
  PGHOST="${PGHOST:-127.0.0.1}" \
  PGPORT="${PGPORT:-15432}" \
  PGDATABASE="$db_name" \
  PGUSER="$db_user" \
  PGPASSWORD="${PGPASSWORD:-ldyn_local_postgres_only}" \
    psql -v ON_ERROR_STOP=1 -f "$sql_file"
elif command -v docker >/dev/null 2>&1; then
  docker compose -f "$script_dir/../../infra/docker/docker-compose.yml" exec -T postgres \
    psql -U "$db_user" -d "$db_name" -v ON_ERROR_STOP=1 < "$sql_file"
else
  echo "Install psql or Docker before running the local seed." >&2
  exit 1
fi
