# Task 003 — Local Infrastructure

**Branch:** `chore/local-infrastructure`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 002 merged

## Read first
- `docs/06_SYSTEM_ARCHITECTURE.md`
- `docs/27_DEPLOYMENT_SCALING.md`
- `docs/28_OBSERVABILITY_BACKUP_DR.md`

## Goal
Provide reproducible local PostgreSQL, Redis and RabbitMQ infrastructure.

## Scope
Create Docker Compose under `infra/docker`.
Use non-production credentials documented in `.env.example`.
Add health checks and developer startup/teardown instructions.

## Acceptance criteria
- PostgreSQL, Redis and RabbitMQ start reliably.
- Health checks work.
- Backend can connect through local config.
- No production secret committed.

## Testing expectations
Unit: N/A.
Integration: backend connectivity smoke to each applicable service.
API: N/A.
E2E: local stack startup smoke.

## Out of scope
Do not implement future tasks.


## Mandatory workflow
Follow `AGENTS.md`, `00_EXECUTION_ORDER.md`, `docs/24_TEST_STRATEGY.md`, `docs/25_GIT_BRANCH_PR_POLICY.md` and `docs/32_DEFINITION_OF_DONE.md`.

Before code:
```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Create the task branch. Do not work on `main`.

After implementation:
- run all four test levels or document valid N/A,
- run regression/build checks,
- review diff,
- commit the tested implementation,
- push the tested feature branch to the official GitHub repository `https://github.com/TTD12Super/ldyn-ecommerce.git`,
- verify the remote branch exists,
- create PR to `main`,
- merge only after required checks pass,
- verify the merged commit reaches remote `main`.

**A task is not complete until its tested changes have been pushed to GitHub.**
