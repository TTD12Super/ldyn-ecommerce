# 24 — Four-Level Test Strategy

Every feature must report all four levels.

## Level 1 — Unit
Goal: isolated business rules.

Examples:
- recommendation scoring,
- profit calculation,
- status transition validation,
- DTO validators,
- certificate mapping,
- reservation expiry rules.

## Level 2 — Integration
Goal: verify real component integration.

Use Testcontainers where applicable:
- PostgreSQL,
- Redis,
- RabbitMQ.

Verify:
- Flyway from empty database,
- JPA mappings,
- transactions/locking,
- cache behavior,
- outbox persistence/publishing,
- provider adapters with controlled mocks/stubs.

## Level 3 — API/Contract
Verify:
- HTTP status,
- JSON schema/fields,
- validation,
- auth/RBAC,
- error codes,
- pagination/filter/sort,
- idempotency,
- webhook verification.

## Level 4 — E2E/System
Critical flows:
1. register/login,
2. browse/search/filter,
3. product detail/certificate,
4. wishlist/cart,
5. checkout,
6. simulated verified payment,
7. order confirmation,
8. shipping lifecycle stub,
9. order tracking,
10. verified-purchase review.

Admin critical flows:
- login,
- create product,
- add gemology/media/certificate,
- publish,
- process paid order.

## Regression
Before merge:
- backend clean verify,
- frontend tests + build,
- E2E critical suite appropriate to current phase.

## N/A rule
A level can be N/A only if feature architecture truly does not touch that layer and PR states why.

## Test data
Never use production PII/secrets.
Use fixtures/factories and deterministic test clocks where time matters.
