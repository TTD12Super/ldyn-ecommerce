# 26 — CI/CD

Official repository: `https://github.com/TTD12Super/ldyn-ecommerce.git`.

CI is triggered from branches/PRs pushed to this repository. A feature must be pushed after local tests pass so GitHub Actions can independently verify it before merge.

## PR CI
Run only relevant jobs where practical, but required quality must remain enforced.

### Backend
- compile
- formatting/lint/static analysis
- unit tests
- integration tests/Testcontainers
- API tests
- Flyway validation
- package/build
- dependency/security scan

### Frontend
- install with lockfile
- typecheck
- lint
- unit/component tests
- build

### E2E
Run critical Playwright flows in an integration environment.

### AI
- lint/type/test
- RAG/tool security tests
- build container

## Main branch
After merge:
- build immutable artifacts/images,
- tag with commit SHA/version,
- push container registry,
- deploy staging automatically,
- run smoke checks,
- production deployment requires explicit release policy/approval until confidence grows.

## DB migration
Migration execution must be controlled so multiple replicas do not race unpredictably.
Choose one release/migration strategy and document it.

## Secrets
CI uses repository/environment secrets or cloud identity federation.
Never print secrets.

## Deployment
Prefer rolling deployment with health checks.
Do not send traffic to unhealthy tasks.

## Rollback
App rollback must account for DB compatibility.
A failed application deploy should not automatically assume database can be rolled back destructively.
