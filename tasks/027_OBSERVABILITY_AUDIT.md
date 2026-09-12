# Task 027 — Observability and Audit

**Branch:** `feature/observability-audit`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 026 merged

## Read first
- `docs/28_OBSERVABILITY_BACKUP_DR.md`
- `docs/19_ADMIN_FINANCE.md`

## Goal
Add production-grade logs, metrics, correlation IDs and sensitive admin audit visibility.

## Scope
Implement structured logging, request IDs, key metrics, health/readiness endpoints and audit persistence/view.
Ensure logs redact sensitive data.

## Acceptance criteria
- Request can be traced by correlation ID.
- Payment/order/shipping errors measurable.
- Queue/cache/DB health visible.
- Sensitive values not logged.
- High-risk admin action audit queryable.

## Testing expectations
Unit: redaction/audit mapping.
Integration: metrics/log/audit behavior.
API: health/audit RBAC contracts.
E2E: action produces audit and traceable request.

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
