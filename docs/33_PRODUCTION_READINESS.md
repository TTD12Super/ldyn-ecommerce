# LDYN production-readiness checklist

This checklist is the release gate for the current demo scope. It separates repository evidence from environment-owned sign-off; production credentials, domains and managed services never belong in Git.

## Decision

**Application review:** no unresolved P0/P1 defect was found in the repository review.  
**Launch decision:** `NOT READY FOR PRODUCTION` until the external staging and production gates below are signed off. The current repository remains suitable for local/demo use.

External launch prerequisites are release gates, not claims that local code has completed them:

| Gate | Owner | Evidence required | Status |
| --- | --- | --- | --- |
| staging deployment and TLS/domain | operations | immutable image SHA, HTTPS smoke test | BLOCKED — deploy task is out of scope |
| payment provider credentials and webhook URL | payments | sandbox webhook replay + production secret approval | BLOCKED — credentials not in this repo |
| SPX production account | logistics | sandbox address/rate/tracking checks | BLOCKED — provider account required |
| PostgreSQL backup restore drill | operations | dated restore log and row/checksum verification | PENDING — run in staging |
| monitoring and alert routing | operations | alert delivery screenshots/log IDs | PENDING — connect managed monitoring |
| privacy/terms/legal review | owner/legal | approved Vietnamese/English copy and retention sign-off | PENDING |

No production release may proceed while a `BLOCKED` or `PENDING` gate remains.

## Security and secrets

- Keep provider credentials, session secrets, database URLs and mail credentials in the deployment secret manager.
- Use separate staging and production credentials; rotate after a restore drill or incident.
- Keep `LDYN_PAYMENT_PROVIDER=simulated` and local mail/media adapters out of production. Production must fail closed when a real adapter is absent.
- Review admin roles, MFA/SSO policy, CORS origins, cookie flags, webhook signatures and upload limits before the first release.
- Run the repository secret scan and dependency audit on every pull request.

## Backup and restore drill

Run this procedure against a disposable staging restore target, never production:

1. Record the RDS snapshot/PITR identifier and UTC start time.
2. Restore to an isolated PostgreSQL instance with no public ingress.
3. Apply the application image at the release commit and run Flyway validation.
4. Verify row counts/checksums for customers, inventory, payments, orders and outbox events.
5. Run `/api/v1/health`, `/api/v1/ready`, catalog, checkout, payment-status and order-history smoke checks.
6. Record restore duration (RTO evidence), data-loss point (RPO evidence), operator, and any corrective action.

The drill is accepted only when the restored instance is isolated and the checks above pass. RDS automated backups, PITR and S3 versioning/lifecycle must be enabled by the deployment owner.

## Payment and shipping release switch

- Verify the provider merchant reference, VND currency, webhook signature secret and HTTPS callback URL.
- Replay a signed sandbox webhook and confirm duplicate delivery is harmless.
- Confirm redirect-only responses cannot mark a payment paid.
- Verify Task 011 reservations finalize exactly once after verified full payment.
- Verify SPX sandbox credentials, callback verification and zero customer shipping fee.
- Change provider variables through the secret manager, restart one canary replica, and inspect health/metrics before rolling the rest.

## Monitoring and alerts

The application exposes health/readiness and metrics through Spring Boot Actuator. The operations dashboard must alert on:

- sustained 5xx and latency above the agreed SLO,
- database pool exhaustion or failed migrations,
- payment webhook verification failures,
- reservation expiry/finalization errors,
- queue backlog/dead-letter growth,
- unhealthy replicas and storage exhaustion.

Structured logs may contain request IDs and safe identifiers only. Never send passwords, tokens, secrets, full payment payloads or unnecessary PII to logs.

## Incident and rollback runbook

1. Declare the incident and record UTC time, release SHA and affected capability.
2. Stop promotion; keep payment and inventory correctness paths available where safe.
3. Compare health, error, webhook and reservation metrics with the previous release.
4. Roll back the immutable application image only when the database schema is backward compatible. For incompatible migrations, use a forward fix and the migration recovery plan.
5. Reconcile payment webhooks, reservations, orders and outbox events before reopening traffic.
6. Document root cause, missing control, corrective action and owner in the incident record.

Support contacts, escalation rotation and the final RTO/RPO values are environment-owned inputs and must be filled before go-live.

## Privacy and customer copy

Before launch, publish approved VI/EN privacy, cookie, terms, payment, shipping and support copy. The copy must state:

- the purpose and retention of behavior/session analytics,
- the customer data needed for checkout and shipping,
- how required order/payment records are retained,
- how optional profile/behavior data can be deleted or anonymized,
- how customers contact support and request privacy actions.

Do not publish a physical address, phone, policy promise, certificate claim or provider guarantee that is not backed by the configured service.

## Sign-off record

| Area | Evidence link/ID | Owner | Signed UTC |
| --- | --- | --- | --- |
| security/secrets |  |  |  |
| backup/restore |  |  |  |
| payment/SPX sandbox |  |  |  |
| monitoring/alerts |  |  |  |
| privacy/legal copy |  |  |  |
| rollback rehearsal |  |  |  |

The release manager changes the launch decision to `READY` only after every row has evidence and no P0/P1 issue remains.
