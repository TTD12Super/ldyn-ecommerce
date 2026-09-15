# LDYN

> A production-oriented luxury gemstone and jewelry e-commerce platform built with React, Spring Boot, PostgreSQL, Redis, RabbitMQ, and AI-assisted product discovery.

**Status:** 🚧 In Development

**Official Repository:** [TTD12Super/ldyn-ecommerce](https://github.com/TTD12Super/ldyn-ecommerce)

```bash
git clone https://github.com/TTD12Super/ldyn-ecommerce.git
```

LDYN is a single-vendor e-commerce platform designed for selling gemstone and jade jewelry such as bangles, bead bracelets, necklaces, and rings. The project is intended to become both a real commercial website and a portfolio-grade software engineering system with strong backend architecture, testing, security, cloud deployment, personalization, and AI/RAG capabilities.

## Repository bootstrap

Task 000 supplies the specification pack, directory placeholders, Git hygiene and
empty environment examples. Task 001 adds the React/TypeScript/Vite frontend with
a minimal VI/EN shell, routing, providers and local test/build tooling. See the
[frontend setup and verification guide](frontend/README.md) to start it locally.
Task 002 adds the Java 21/Spring Boot backend foundation with technical HTTP,
security, error handling and isolated bootstrap tests. See the
[backend setup and verification guide](backend/README.md).
Task 003 supplies a local PostgreSQL/Redis/RabbitMQ stack. See the
[local infrastructure guide](infra/docker/README.md) for startup, health checks,
backend connectivity and teardown.
AI, business database schema and executable CI workflows remain for later tasks;
Task 004 adds the Flyway identity foundation. Task 005 adds customer authentication;
see [backend authentication](backend/AUTHENTICATION.md) for APIs, session/CSRF policy,
and pending email/Google provider configuration.

- Start with [AGENTS.md](AGENTS.md) and the reading/task sequence in
  [00_EXECUTION_ORDER.md](00_EXECUTION_ORDER.md).
- See [the target structure](docs/05_REPOSITORY_STRUCTURE.md) for directory ownership.
- Follow [GitHub setup and main protection](.github/README.md) before merging work.
- Run `bash scripts/verify-repository.sh` from a clone to check bootstrap structure,
  environment examples and representative Git exclusions. This requires Git and Bash.

The `.env.example` files contain variable names with empty values. They are
configuration placeholders; finalize them in the owning task. The frontend shell
starts without environment variables or backend requests. Copy an example to
`.env` only when its service is configured, and keep local values out of Git.
Frontend `VITE_` variables are public browser configuration and must never contain
secrets.

---

## ✨ Vision

LDYN focuses on a premium but minimal shopping experience for products such as:

- Jadeite jewelry
- Nephrite jewelry
- Agate jewelry
- Gemstone bracelets
- Bangles
- Necklaces
- Rings
- Other certified gemstone products

The system is designed around the characteristics of gemstone commerce rather than a generic product CRUD application.

Key domain concerns include:

- Unique or low-stock products
- Gemological attributes
- Laboratory certificates
- High-resolution product media
- Full-payment verification
- Inventory reservation
- Shipping integration
- Personalized recommendations
- Profit and operational analytics

---

## 🚀 Planned Features

### Customer Experience

- Vietnamese and English storefront
- Product search, sorting, and advanced filtering
- Filter by:
  - jewelry type
  - gemstone species
  - color
  - size / inner diameter
  - bead diameter
  - treatment / enhancement
  - transparency
  - origin
  - certification
  - price range
  - availability
- High-resolution image gallery and zoom
- Product video
- Gemological product details
- Certificate image/PDF display
- Wishlist
- Product comparison
- Shopping cart
- Secure checkout
- Order history
- Shipment tracking
- Verified-purchase reviews
- Product Q&A
- Knowledge center
- Personalized product recommendations

### Authentication

Planned authentication methods:

- Email + password
- Google
- Facebook
- Zalo

Guests can browse the storefront, but authentication is required before checkout.

---

## 💎 Gemology & Certificate Support

LDYN is designed to support gemstone-specific product information instead of only basic e-commerce fields.

Example product attributes include:

- Species
- Variety
- Color
- Color uniformity
- Transparency
- Shape
- Treatment / enhancement
- Origin
- Weight
- Dimensions
- Inner diameter
- Outer diameter
- Width
- Thickness
- Bead diameter
- Bead count

For applicable jade products, treatment classifications such as **Type A / B / C / B+C** can be represented.

Certificates can contain:

- Laboratory
- Report number
- Issue date
- Verification information
- Certificate images
- Certificate PDF
- Gemological data snapshot

The schema combines normalized searchable fields with extensible structured attributes for laboratory-specific information.

---

## 🛒 Commerce Flow

LDYN follows a **full-payment-before-confirmation** model.

```text
Customer Checkout
        ↓
Inventory Reservation
        ↓
Payment Request
        ↓
Customer Pays 100%
        ↓
Payment Provider Webhook
        ↓
Backend Verification
        ↓
Payment = PAID
        ↓
Order = CONFIRMED
        ↓
Shipment Creation
        ↓
Delivery Tracking
```

### Important Rules

- No COD
- No partial deposit
- Payment redirect pages are not trusted as proof of payment
- Payment success must come from verified provider callbacks/webhooks
- Shipping begins only after confirmed payment
- Customer-facing shipping fee is `0 VND`
- Actual shipping cost is recorded internally for profit analytics

---

## 📦 Inventory Reservation

Many gemstone products may be unique and have a quantity of only one.

LDYN is therefore designed to prevent overselling through transactional inventory reservation.

```text
AVAILABLE
    ↓
RESERVED
   / \
  /   \
PAID  EXPIRED
 ↓       ↓
SOLD  AVAILABLE
```

The backend will use database-level concurrency control and automated tests to ensure two customers cannot successfully purchase the same unique item.

---

## 🧠 Rule-Based Recommendation Engine

LDYN will initially use an explainable rules-based recommendation engine before introducing machine learning.

Tracked behavior may include:

- Product views
- Long product views
- Image zoom
- Video plays
- Certificate views
- Search queries
- Applied filters
- Wishlist actions
- Cart actions
- Checkout attempts
- Purchases
- Knowledge article views

Example:

```text
Customer Behavior
        ↓
Behavior Events
        ↓
Preference Profile
        ↓
Rule Engine
        ↓
Candidate Products
        ↓
Ranking + Diversity
        ↓
Personalized Recommendations
```

Recommendation signals can include:

- Gemstone preference
- Jewelry type
- Color
- Size
- Treatment
- Certification preference
- Price range
- Recency
- Popularity
- Product availability

The frontend sends behavior events only. Recommendation scores are calculated by the backend.

---

## 🤖 AI / RAG Assistant

LDYN is planned to include an isolated AI service for gemstone consultation and product discovery.

Potential capabilities:

- Explain gemstone terminology
- Answer questions from LDYN's knowledge base
- Recommend relevant products
- Search products using natural language
- Explain certificate-related concepts
- Retrieve an authenticated customer's own order status

### AI Security

The AI service will use an allowlisted tool model.

Allowed examples:

```text
search_products
get_public_product
get_article
get_public_certificate
get_own_order
```

The AI will **not** have access to:

- arbitrary SQL
- shell commands
- admin APIs
- price modification
- payment confirmation
- order mutation
- secrets

Retrieved documents and user prompts are treated as untrusted input to reduce prompt-injection risk.

---

## 🏗️ Architecture

LDYN starts as a **modular monolith** rather than premature microservices.

```mermaid
flowchart TD
    U[Customers] --> CF[Cloudflare CDN / WAF / Rate Limiting]

    CF --> FE[React Frontend]
    CF --> ALB[AWS Application Load Balancer]

    ALB --> BE1[Spring Boot Instance]
    ALB --> BE2[Spring Boot Instance]
    ALB --> BE3[Spring Boot Instance]

    BE1 --> PG[(PostgreSQL)]
    BE2 --> PG
    BE3 --> PG

    BE1 --> REDIS[(Redis)]
    BE2 --> REDIS
    BE3 --> REDIS

    BE1 --> MQ[RabbitMQ]
    BE2 --> MQ
    BE3 --> MQ

    BE1 --> S3[S3 Object Storage]
    BE2 --> S3
    BE3 --> S3

    MQ --> WORKERS[Async Workers]
    WORKERS --> SPX[SPX Express]
    WORKERS --> ZALO[Zalo]
    WORKERS --> EMAIL[Email]

    BE1 --> AI[FastAPI AI / RAG Service]
    BE2 --> AI
    BE3 --> AI
```

### Why Modular Monolith First?

- Simpler transactions
- Easier debugging
- Lower infrastructure cost
- Clearer consistency guarantees
- Easier development for a small team
- Can still scale horizontally

Services will only be extracted when there is a real operational reason.

---

## 🧰 Tech Stack

### Frontend

- React
- TypeScript
- Vite
- Plain CSS foundation (Task 001)
- React Router
- TanStack Query
- Axios
- i18next

### Backend

- Java 21
- Spring Boot
- Spring Web
- Spring Data JPA
- Spring Security
- OAuth2 / OIDC
- Bean Validation
- Maven
- Flyway

### Data

- PostgreSQL
- Redis
- pgvector for future RAG retrieval

### Messaging

- RabbitMQ

Kafka is intentionally not part of the first architecture. It will only be introduced if future event-stream requirements justify it.

### AI

- Python
- FastAPI
- RAG
- LLM provider abstraction
- pgvector / vector search

### Infrastructure

- Docker
- Docker Compose
- Cloudflare
- AWS ECS Fargate
- AWS Application Load Balancer
- Amazon RDS PostgreSQL
- Amazon ElastiCache
- Amazon MQ
- Amazon S3
- AWS Secrets Manager
- GitHub Actions

### Testing

- JUnit 5
- Mockito
- Spring Boot Test
- Testcontainers
- API / contract testing
- Playwright
- k6 for load testing

---

## 📁 Target Repository Structure

```text
LDYN/
├── frontend/
├── backend/
├── ai-service/
├── e2e/
├── infra/
├── scripts/
├── docs/
├── tasks/
├── .github/
├── AGENTS.md
├── 00_EXECUTION_ORDER.md
└── README.md
```

The backend follows feature-oriented modular boundaries:

```text
com.ldyn
├── identity
├── catalog
├── gemology
├── certificate
├── media
├── inventory
├── cart
├── order
├── payment
├── shipping
├── review
├── content
├── recommendation
├── notification
├── finance
├── audit
└── common
```

---

## 🗄️ Database Migration Policy

LDYN uses **Flyway** for every database schema change.

Example:

```text
backend/src/main/resources/db/migration/

V1__initial_identity.sql
V2__catalog_foundation.sql
V3__gemology.sql
V4__certificate_media.sql
...
```

Production does **not** use:

```properties
spring.jpa.hibernate.ddl-auto=update
```

Instead:

```properties
spring.jpa.hibernate.ddl-auto=validate
```

Rules:

- Every schema change gets a new Flyway migration
- Already-applied migrations are never modified
- Migrations are tested using PostgreSQL/Testcontainers
- Breaking migrations follow an expand → migrate → contract strategy where possible

---

## 🌿 Git Workflow

LDYN follows a strict branch-per-feature workflow.

```text
main
 │
 └── feature/xxx
        │
        ├── implementation
        ├── tests
        ├── verification
        │
        ▼
       Pull Request
        │
        ▼
       CI Checks
        │
        ▼
       Review
        │
        ▼
       main
```

Direct development on `main` is forbidden.

Example:

```bash
git checkout main
git pull --ff-only origin main

git checkout -b feature/product-search
```

After implementation:

```bash
git add .
git commit -m "feat(search): implement gemstone product filtering"
git push -u origin feature/product-search
```

Then open a Pull Request to `main`.

---

## 🧪 Four-Level Testing Policy

Every feature must pass four testing levels before it can be merged.

### Level 1 — Unit Tests

Validate isolated business rules.

Examples:

- Recommendation scoring
- Profit calculation
- Inventory state transitions
- Payment state validation

### Level 2 — Integration Tests

Validate real component integration.

Examples:

- PostgreSQL with Testcontainers
- Flyway migrations
- Redis
- RabbitMQ
- Transaction and locking behavior

### Level 3 — API / Contract Tests

Validate:

- HTTP status
- Request validation
- Response schema
- Authentication
- Authorization
- Pagination
- Filtering
- Idempotency
- Webhook security

### Level 4 — End-to-End Tests

Validate complete flows such as:

```text
Register
  ↓
Login
  ↓
Browse
  ↓
Filter
  ↓
Add to Cart
  ↓
Checkout
  ↓
Payment
  ↓
Order Confirmation
  ↓
Shipment
```

A feature cannot be merged unless all applicable levels pass.

---

## 🔄 Event-Driven Processing

RabbitMQ is used for asynchronous workloads such as:

```text
Payment Confirmed
      ↓
Transactional Outbox
      ↓
RabbitMQ
   ┌──┼───────────┐
   ↓  ↓           ↓
Shipping      Notification
Worker        Worker
                  ↓
              Analytics
```

Critical database state and event creation will use the **Transactional Outbox Pattern** where needed.

---

## 📊 Finance & Profit Analytics

Customers see only the selling price.

Admin analytics may include:

```text
Revenue
- Product Cost
- Shipping Cost
- Payment Fee
- Packaging
- Discounts
- Refund Cost
- Other Cost
-----------------------
= Net Profit
```

Planned metrics:

- Revenue
- Gross profit
- Net profit
- Average order value
- Best-selling products
- Highest-margin products
- Shipping cost
- Payment fees
- Refund/cancellation rate

---

## 🌐 Deployment Strategy

### Development

```text
React
Spring Boot
PostgreSQL
Redis
RabbitMQ
```

via Docker Compose where applicable.

### Production Target

```text
Cloudflare
    ↓
React Static Frontend

Cloudflare / ALB
    ↓
Spring Boot on ECS Fargate
    ↓
PostgreSQL RDS
Redis ElastiCache
RabbitMQ Amazon MQ
S3 Object Storage
```

The backend is designed to be stateless and horizontally scalable.

---

## ⚡ Scalability Target

LDYN is designed with a future target of approximately **10,000 concurrent users**.

This is an engineering target, **not a claim**.

Capacity must be proven through load testing.

Metrics include:

- Requests per second
- P50 latency
- P95 latency
- P99 latency
- Error rate
- CPU
- Memory
- DB connection pool utilization
- Redis cache hit rate
- RabbitMQ queue depth

Planned load testing tool:

- k6

---

## 🔐 Security Principles

Planned protections include:

- HTTPS
- Cloudflare WAF
- Rate limiting
- RBAC
- Admin MFA
- Secure password hashing
- OAuth/OIDC
- Secure cookies/token handling
- CSRF strategy
- Webhook signature verification
- Idempotency
- Secure file upload validation
- Audit logs
- Secrets Manager
- Private database/cache/broker networking
- AI tool allowlisting
- Prompt-injection defense

---

## 🗺️ Development Roadmap

```text
Phase 1  → Repository & Tooling
Phase 2  → React + Spring Boot Foundation
Phase 3  → PostgreSQL / Redis / RabbitMQ
Phase 4  → Authentication & RBAC
Phase 5  → Product Catalog & Gemology
Phase 6  → Media & Certificates
Phase 7  → Search & Filters
Phase 8  → Inventory Reservation
Phase 9  → Cart / Wishlist / Compare
Phase 10 → Checkout & Payment
Phase 11 → Orders & SPX Shipping
Phase 12 → Notifications
Phase 13 → Reviews & Q&A
Phase 14 → Knowledge Center
Phase 15 → Rule-Based Recommendations
Phase 16 → AI / RAG Assistant
Phase 17 → Admin & Finance
Phase 18 → Security Hardening
Phase 19 → Observability & CI/CD
Phase 20 → Staging
Phase 21 → Load Testing
Phase 22 → Production Readiness
Phase 23 → Production Deployment
```

Detailed implementation tasks are defined under:

```text
tasks/
```

and the mandatory execution sequence is defined in:

```text
00_EXECUTION_ORDER.md
```

---

## 👨‍💻 Engineering Policy

LDYN follows:

```text
ONE FEATURE
     ↓
ONE BRANCH
     ↓
IMPLEMENTATION
     ↓
4 TEST LEVELS
     ↓
REGRESSION
     ↓
PULL REQUEST
     ↓
CI + REVIEW
     ↓
MERGE TO MAIN
```

The goal is to keep `main` releasable and prevent untested changes from entering the production line.

---

## 📌 Current Status

LDYN is currently in the **architecture and implementation phase**.

The specification, architecture, development workflow, testing policy, deployment target, and task execution plan are defined before large-scale implementation begins.

This README will be updated as features move from **Planned** to **Implemented**.

---

## 📄 License

License will be defined before public production release.

---

## Author

**Trần Trung Dũng**

Backend / Software Engineering / AI
