# 28 — Observability, Backup and Disaster Recovery

## Logs
Structured JSON logs in production.
Include:
- timestamp,
- level,
- service,
- request/correlation ID,
- safe user/order identifiers where permitted,
- event ID.

Never log:
- password,
- token,
- secret,
- full sensitive payment payload,
- unnecessary PII.

## Metrics
Application:
- request count/latency/errors,
- JVM,
- DB pool,
- cache hits/misses,
- queue publish/consume/failure,
- recommendation latency,
- AI latency/failure.

Business:
- payment success,
- order confirmation,
- shipment creation failures,
- reservation expiry,
- notification failures.

## Alerts
At minimum:
- sustained 5xx,
- payment webhook failures,
- DB connection exhaustion,
- queue backlog,
- dead-letter growth,
- unhealthy ECS tasks,
- low disk/storage conditions where applicable.

## Backups
RDS:
- automated backups,
- retention policy,
- PITR as configured,
- snapshots before risky changes.

S3:
- versioning/lifecycle as needed.

## Restore testing
Schedule restore drills.
A backup that has never been restored is not sufficient evidence.

## RTO/RPO
Define business RTO/RPO before launch and revise after real usage.

## Audit
Keep security/administrative audit separate from general noisy logs.
