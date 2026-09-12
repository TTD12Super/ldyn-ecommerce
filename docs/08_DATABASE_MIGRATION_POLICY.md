# 08 — Flyway Database Migration Policy

## Mandatory
Every schema change is represented by a new Flyway migration.

Location:
`backend/src/main/resources/db/migration/`

Naming:
```text
V1__initial_identity.sql
V2__catalog_foundation.sql
V3__gemology.sql
...
```

## Forbidden
- Editing an already-applied production migration.
- `ddl-auto=update`.
- `create` or `create-drop` outside isolated throwaway tests.
- Manual production schema edits without migration reconciliation.

Set:
```properties
spring.jpa.hibernate.ddl-auto=validate
```

## Migration lifecycle
1. Create migration in feature branch.
2. Run from an empty Testcontainers PostgreSQL database.
3. Run migration against a representative previous schema/version when compatibility matters.
4. Start application with JPA validation.
5. Run integration/API tests.
6. Include migration in PR evidence.

## Rolling deployment rule
Prefer backward-compatible expansion.

Example:
1. add new nullable column/table,
2. deploy code capable of dual-read/write if required,
3. backfill,
4. switch reads,
5. verify,
6. remove old schema in a later release.

Never combine a breaking column removal with code that assumes all app instances updated instantly.

## Data migrations
For large backfills:
- estimate lock/time impact,
- batch when needed,
- make restartable/idempotent where feasible,
- monitor production.

## Rollback
A DB rollback is not "just run DOWN migration."
Production rollback strategy may require:
- forward-fix,
- application compatibility,
- restore from snapshot/PITR for catastrophic cases.

Document destructive changes explicitly.
