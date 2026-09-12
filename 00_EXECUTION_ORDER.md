# 00 — LDYN Codex Execution Order

This file is the single orchestration document for the LDYN build.

Codex must not choose a different order without explicit user approval.

# Official repository

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

Every completed feature/task that changes the project must be committed and pushed to this GitHub repository after all required tests pass. A task is not complete while its successful implementation exists only locally.

---

# A. First-time reading order

Before writing production code for the first time, read these files exactly in this order:

1. `AGENTS.md`
2. `README.md`
3. `docs/01_PRODUCT_VISION.md`
4. `docs/02_FUNCTIONAL_REQUIREMENTS.md`
5. `docs/03_NON_FUNCTIONAL_REQUIREMENTS.md`
6. `docs/04_DOMAIN_MODEL.md`
7. `docs/05_REPOSITORY_STRUCTURE.md`
8. `docs/06_SYSTEM_ARCHITECTURE.md`
9. `docs/07_DATABASE_DESIGN.md`
10. `docs/08_DATABASE_MIGRATION_POLICY.md`
11. `docs/09_API_CONTRACT_RULES.md`
12. `docs/10_AUTH_SECURITY.md`
13. `docs/11_CATALOG_GEMOLOGY.md`
14. `docs/12_CERTIFICATE_MEDIA.md`
15. `docs/13_CART_CHECKOUT_INVENTORY.md`
16. `docs/14_PAYMENT.md`
17. `docs/15_ORDER_SHIPPING_SPX.md`
18. `docs/16_RECOMMENDATION_ENGINE.md`
19. `docs/17_AI_RAG.md`
20. `docs/18_NOTIFICATION.md`
21. `docs/19_ADMIN_FINANCE.md`
22. `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
23. `docs/21_FRONTEND_UX.md`
24. `docs/22_BACKEND_MODULES.md`
25. `docs/23_EVENT_OUTBOX_CATALOG.md`
26. `docs/24_TEST_STRATEGY.md`
27. `docs/25_GIT_BRANCH_PR_POLICY.md`
28. `docs/26_CI_CD.md`
29. `docs/27_DEPLOYMENT_SCALING.md`
30. `docs/28_OBSERVABILITY_BACKUP_DR.md`
31. `docs/29_PRIVACY_DATA_RETENTION.md`
32. `docs/30_CODING_STANDARDS.md`
33. `docs/31_RELEASE_ROLLBACK.md`
34. `docs/32_DEFINITION_OF_DONE.md`

Do not start `tasks/` before this initial reading pass is complete.

---

# B. Task execution order

Execute tasks sequentially:

1. `tasks/000_REPOSITORY_BOOTSTRAP.md`
2. `tasks/001_FRONTEND_BOOTSTRAP.md`
3. `tasks/002_BACKEND_BOOTSTRAP.md`
4. `tasks/003_LOCAL_INFRASTRUCTURE.md`
5. `tasks/004_DATABASE_FOUNDATION.md`
6. `tasks/005_AUTHENTICATION_IDENTITY.md`
7. `tasks/006_RBAC_ADMIN_FOUNDATION.md`
8. `tasks/007_CATALOG_CATEGORY_COLLECTION.md`
9. `tasks/008_GEMOLOGY_PRODUCT_MODEL.md`
10. `tasks/009_MEDIA_CERTIFICATE.md`
11. `tasks/010_SEARCH_FILTER_SORT.md`
12. `tasks/011_INVENTORY_RESERVATION.md`
13. `tasks/012_CART_WISHLIST_COMPARE.md`
14. `tasks/013_CHECKOUT_ADDRESS.md`
15. `tasks/014_PAYMENT_FULL_TRANSFER.md`
16. `tasks/015_ORDER_LIFECYCLE.md`
17. `tasks/016_SPX_SHIPPING.md`
18. `tasks/017_NOTIFICATION_CHANNELS.md`
19. `tasks/018_REVIEW_QA_MODERATION.md`
20. `tasks/019_CONTENT_KNOWLEDGE_CENTER.md`
21. `tasks/020_I18N_CURRENCY.md`
22. `tasks/021_BEHAVIOR_TRACKING.md`
23. `tasks/022_RULE_BASED_RECOMMENDATION.md`
24. `tasks/023_AI_RAG_ASSISTANT.md`
25. `tasks/024_ADMIN_CATALOG_OPERATIONS.md`
26. `tasks/025_FINANCE_PROFIT_ANALYTICS.md`
27. `tasks/026_SECURITY_HARDENING.md`
28. `tasks/027_OBSERVABILITY_AUDIT.md`
29. `tasks/028_CI_CD_QUALITY_GATES.md`
30. `tasks/029_STAGING_DEPLOYMENT.md`
31. `tasks/030_LOAD_PERFORMANCE_TESTING.md`
32. `tasks/031_PRODUCTION_READINESS.md`
33. `tasks/032_PRODUCTION_DEPLOYMENT.md`

A task cannot be considered complete until its branch is merged to `main` through the required merge gate.

---

# C. Mandatory loop for every task

For each `tasks/NNN_*.md`:

## Step 1 — Preflight

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Requirements:
- `origin` points to `https://github.com/TTD12Super/ldyn-ecommerce.git`,
- working tree clean,
- `main` synchronized,
- previous task merged,
- CI on `main` green.

If not true, stop and report.

## Step 2 — Read task-scoped references

Read:
1. `AGENTS.md`
2. this execution-order file if workflow is uncertain,
3. the current task file,
4. only the `docs/` references listed by that task,
5. only relevant existing source files.

Do not rescan the whole repository without a reason.

## Step 3 — Create branch

Use the exact branch name/pattern defined by the task.

Example:

```bash
git checkout -b feature/authentication
```

Never work directly on `main`.

## Step 4 — Implement only current scope

- No future feature implementation.
- No unrelated cleanup.
- No dependency additions without justification.
- Add/update Flyway migration for every schema change.
- Add tests while implementing, not afterward.

## Step 5 — Run 4 test levels

Record PASS / FAIL / justified N/A for:
1. Unit
2. Integration
3. API/Contract
4. E2E/System

Fix failures before proceeding.

## Step 6 — Regression and quality

Run:
- backend verification,
- frontend verification,
- migration validation,
- lint/static checks,
- security/dependency checks applicable to current repository state.

## Step 7 — Review diff

Verify:
- no secrets,
- no unrelated files,
- no accidental generated media/data,
- no old migration changed,
- no debug bypass,
- no disabled tests,
- no TODO that violates acceptance criteria.

## Step 8 — Commit and push branch

This step is mandatory after the feature passes all required tests. The completed feature must not remain local-only.

Official remote:

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

Use Conventional Commits.

Example:

```bash
git add .
git commit -m "feat(auth): implement customer authentication"
git push -u origin feature/authentication
```

Verify the remote branch exists on GitHub before creating the PR.

## Step 9 — Pull Request

PR must include:
- Summary
- Requirement/task
- Architecture impact
- DB migrations
- API changes
- Security impact
- Four test levels and evidence
- Regression/build result
- Screenshots for UI changes
- Rollback notes if relevant

## Step 10 — Merge gate

Merge to `main` only when:
- CI required checks pass,
- acceptance criteria pass,
- review requirements pass,
- no unresolved blocker exists.

If Codex does not have authorization to merge, stop at this gate and provide the PR.

## Step 11 — Synchronize

After merge:

```bash
git checkout main
git pull --ff-only origin main
git branch --show-current
git log -1 --oneline
```

Delete local branch only when safe/desired.

## Step 12 — Completion report

Output:

```text
Task:
Remote:
Branch:
Push status:
PR:
Merge status:
Commit:
Migrations:
Unit:
Integration:
API/Contract:
E2E:
Regression:
Security:
Known limitations:
Next task:
```

Then stop unless the user explicitly requests continuation.

---

# D. Autonomous execution mode

If the user explicitly says to run multiple tasks autonomously:
- still create one branch per task,
- still require the four test levels,
- still create one PR per feature/task when appropriate,
- never merge a failing PR,
- never continue past a task whose merge gate is blocked,
- never collapse all tasks into one giant branch.

---

# E. Architecture decisions that Codex must not change casually

- Frontend: React + TypeScript + Vite.
- Backend: Java 21 + Spring Boot modular monolith.
- Database: PostgreSQL.
- Migration: Flyway.
- Cache: Redis.
- Async broker: RabbitMQ initially.
- AI/RAG: separate Python/FastAPI service.
- Media/certificate objects: S3-compatible object storage in production.
- VND is canonical money; USD is display conversion.
- Full payment is required before order confirmation/shipping.
- Domestic Vietnam shipping scope.
- SPX integration behind a shipping-provider abstraction.
- Recommendation V1 is rule-based and behavior-driven.
- No Kafka unless measured event-stream requirements justify it.
- No microservices conversion unless scaling/team boundaries justify it.
- Production capacity must be proven by load testing.
