# 06 — System Architecture

## Initial architecture
- React SPA/customer/admin UI.
- Spring Boot modular monolith as core commerce API.
- PostgreSQL as source of truth.
- Redis for cache, rate-supporting ephemeral data and recommendation snapshots.
- RabbitMQ for async workflows.
- FastAPI AI/RAG service isolated from core commerce.
- S3-compatible storage for media/certificates.

## Production target

```text
Users
  |
Cloudflare DNS/CDN/WAF/Rate Limit
  |-------------------------------|
  |                               |
React static                       AWS ALB
Cloudflare Pages                    |
                                ECS Fargate
                             Spring Boot replicas
                                  |
          |-----------|-----------|------------|
          |           |           |            |
        RDS        Redis       RabbitMQ         S3
      PostgreSQL  ElastiCache   Amazon MQ    media/docs
                                  |
                          async workers/actions
                         Zalo / Email / SPX
                                  |
                         separate AI/RAG ECS
```

## Why modular monolith first
The domain is large, but one team/project benefits from:
- simpler transactions,
- simpler deployment,
- easier debugging,
- lower cloud cost,
- fewer distributed failure modes.

Scale the stateless app horizontally before splitting services.

## When service extraction becomes justified
A module may become a separate service only after evidence such as:
- independent scaling requirement,
- independent team ownership,
- independent failure isolation,
- materially different runtime,
- release cadence conflict.

AI is separated from the beginning because it already has a different runtime and reliability profile.

## Async boundary
Use RabbitMQ for:
- payment-confirmed downstream work,
- shipment creation/retry,
- notifications,
- behavior event processing,
- analytics/background aggregation.

Do not put operations that must be part of the same transaction into the queue without an outbox pattern.

## Kafka
Not part of V1.
Consider only when replayable high-volume event streams, clickstream analytics, many independent consumers or streaming pipelines justify operational complexity.
