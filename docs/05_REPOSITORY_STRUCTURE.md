# 05 — Target Repository Structure

LDYN should use a monorepo initially.

```text
LDYN/
├── AGENTS.md
├── README.md
├── 00_EXECUTION_ORDER.md
│
├── frontend/
│   ├── package.json
│   ├── vite.config.ts
│   ├── tsconfig.json
│   ├── src/
│   │   ├── app/
│   │   │   ├── router/
│   │   │   ├── providers/
│   │   │   └── config/
│   │   ├── assets/
│   │   ├── components/
│   │   │   ├── ui/
│   │   │   ├── layout/
│   │   │   └── shared/
│   │   ├── features/
│   │   │   ├── auth/
│   │   │   ├── catalog/
│   │   │   ├── search/
│   │   │   ├── cart/
│   │   │   ├── wishlist/
│   │   │   ├── compare/
│   │   │   ├── checkout/
│   │   │   ├── order/
│   │   │   ├── review/
│   │   │   ├── recommendation/
│   │   │   ├── content/
│   │   │   └── account/
│   │   ├── pages/
│   │   ├── services/
│   │   ├── hooks/
│   │   ├── lib/
│   │   ├── i18n/
│   │   ├── types/
│   │   └── styles/
│   └── tests/
│
├── backend/
│   ├── pom.xml
│   ├── Dockerfile
│   └── src/
│       ├── main/java/com/ldyn/
│       │   ├── LdynApplication.java
│       │   ├── common/
│       │   │   ├── config/
│       │   │   ├── error/
│       │   │   ├── security/
│       │   │   ├── web/
│       │   │   └── util/
│       │   ├── identity/
│       │   ├── catalog/
│       │   ├── gemology/
│       │   ├── certificate/
│       │   ├── media/
│       │   ├── inventory/
│       │   ├── cart/
│       │   ├── order/
│       │   ├── payment/
│       │   ├── shipping/
│       │   ├── review/
│       │   ├── content/
│       │   ├── recommendation/
│       │   ├── notification/
│       │   ├── finance/
│       │   └── audit/
│       ├── main/resources/
│       │   ├── application.yml
│       │   └── db/migration/
│       └── test/
│
├── ai-service/
│   ├── pyproject.toml
│   ├── Dockerfile
│   ├── app/
│   │   ├── api/
│   │   ├── core/
│   │   ├── retrieval/
│   │   ├── guardrails/
│   │   ├── tools/
│   │   ├── models/
│   │   └── tests/
│   └── README.md
│
├── e2e/
│   ├── package.json
│   └── tests/
│
├── infra/
│   ├── docker/
│   │   └── docker-compose.yml
│   ├── aws/
│   └── cloudflare/
│
├── scripts/
│   ├── verify-backend.sh
│   ├── verify-frontend.sh
│   ├── verify-e2e.sh
│   ├── verify-all.sh
│   └── load-test/
│
├── docs/
├── tasks/
│
└── .github/
    ├── workflows/
    │   ├── backend-ci.yml
    │   ├── frontend-ci.yml
    │   ├── e2e-ci.yml
    │   ├── security-ci.yml
    │   └── deploy.yml
    └── pull_request_template.md
```

## Backend module internal pattern

Prefer feature/module-oriented packages over global controller/service/repository folders.

Example:

```text
catalog/
├── api/
├── application/
├── domain/
└── infrastructure/
```

Use this layering where it adds clarity, not ceremony.

## Dependency direction
- `common` must not depend on business modules.
- Modules should interact through deliberate application interfaces/events.
- Avoid arbitrary cross-module repository access.
- AI service must not become a backdoor around commerce authorization.
