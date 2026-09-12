# Task 029 — Staging Deployment

**Branch:** `feature/staging-deployment`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 028 merged

## Read first
- `docs/27_DEPLOYMENT_SCALING.md`
- `docs/31_RELEASE_ROLLBACK.md`
- `docs/28_OBSERVABILITY_BACKUP_DR.md`

## Goal
Deploy a production-like staging environment with isolated non-production data/secrets.

## Scope
Provision/deploy frontend, backend, DB, Redis, RabbitMQ, object storage and AI components needed at this phase.
Use managed cloud services according to approved budget.
Configure TLS, DNS, secrets and health checks.

## Acceptance criteria
- Staging reachable over HTTPS.
- No production credentials/data.
- DB migrations execute safely.
- Health/readiness pass.
- Critical E2E passes against staging.
- Observability captures deployment.

## Testing expectations
Unit/Integration/API: CI remains green.
E2E: staging critical suite.
Also run deployment smoke and rollback rehearsal.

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
