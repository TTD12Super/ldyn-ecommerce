# 27 — Deployment and Scaling

## Recommended production target
Frontend:
- Cloudflare Pages/CDN.

Backend:
- Dockerized Spring Boot on AWS ECS Fargate.
- AWS Application Load Balancer.
- Horizontal autoscaling.

AI:
- separate ECS/Fargate service.

Data:
- Amazon RDS PostgreSQL.
- ElastiCache Redis.
- Amazon MQ RabbitMQ.
- S3 for media/certificates.

Edge/security:
- Cloudflare DNS/CDN/WAF/rate limiting.

Secrets:
- AWS Secrets Manager.

Observability:
- CloudWatch plus application metrics/tracing stack as selected.

Region:
- benchmark a nearby region such as Singapore for Vietnam traffic before final commitment.

## Network
Public:
- Cloudflare,
- ALB.

Private:
- application tasks where architecture permits,
- RDS,
- Redis,
- RabbitMQ.

Do not expose DB/cache/broker publicly.

## CDN strategy
CDN serves:
- React assets,
- public product images,
- thumbnails,
- suitable public media.

Do not cache:
- checkout,
- payment,
- account,
- admin,
- personalized/private responses.

## Stateless backend
Spring Boot replicas must not depend on local disk/session memory for durable business state.

## Redis
Use for:
- hot catalog cache,
- filter metadata,
- selected rate/session ephemeral data,
- exchange rate cache,
- recommendation snapshots.

Do not use Redis as sole durable source of truth for orders/payments.

## Scaling toward 10k concurrent
Order:
1. offload static/media to CDN,
2. cache hot reads,
3. optimize DB queries/indexes,
4. scale stateless app replicas,
5. async non-blocking work,
6. tune DB pool/resources,
7. add read replicas only if evidence warrants,
8. validate with load tests.

## No automatic Kubernetes requirement
10k online users does not imply Kubernetes.
Use ECS until organizational/operational requirements justify EKS.

## No automatic Kafka requirement
RabbitMQ is adequate for V1 async workflows.
Adopt Kafka only for justified streaming/replay requirements.
