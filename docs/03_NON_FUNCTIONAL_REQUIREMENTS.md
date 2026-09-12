# 03 — Non-Functional Requirements

## Availability
Production architecture should avoid single points of failure for critical commerce components once business volume justifies HA configuration.

## Scalability
Target architecture must be horizontally scalable.
The aspirational load target is approximately 10,000 concurrent users, but this target is valid only after load-test evidence.

## Performance
Define and measure per endpoint.
Initial target for common cached/read endpoints:
- P95 API latency < 300 ms under agreed test profile where realistic.
- Error rate < 1% under accepted capacity test.
Final SLOs must be based on staging/load results, not guesses.

## Security
- TLS everywhere externally.
- Least privilege.
- WAF/rate limiting.
- Admin MFA target.
- Secure password hashing.
- OAuth/OIDC standards.
- Secure cookies/token strategy.
- Webhook signature verification.
- Idempotency.
- Upload validation.
- Secrets outside Git.
- Audit trails.

## Data integrity
Commerce correctness is more important than availability of optional features.
Payment, inventory reservation and order state transitions must be transactional/idempotent.

## Maintainability
- Java modular monolith.
- Clear module boundaries.
- Versioned API conventions.
- Flyway migrations.
- Automated tests.
- CI gates.
- Conventional commits.

## Observability
Production must support:
- structured logs,
- correlation/request IDs,
- metrics,
- traces where useful,
- alerts,
- queue depth monitoring,
- DB/Redis metrics,
- business-critical event audit.

## Accessibility
Target WCAG-aware implementation:
- keyboard access,
- semantic controls,
- contrast,
- alt text,
- form labels/errors.

## SEO
Public catalog/content pages need crawlable metadata, canonical URLs and structured metadata where useful.

## Internationalization
No customer-facing hard-coded strings that block VI/EN translation.

## Data privacy
Collect only necessary behavior data, document purpose/retention and provide user-facing privacy information.

## Disaster recovery
Backups and restore procedure must be tested, not merely enabled.
