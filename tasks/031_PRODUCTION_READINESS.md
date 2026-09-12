# Task 031 — Production Readiness Review

**Branch:** `chore/production-readiness`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 030 merged

## Read first
- `docs/32_DEFINITION_OF_DONE.md`
- `docs/28_OBSERVABILITY_BACKUP_DR.md`
- `docs/31_RELEASE_ROLLBACK.md`
- `docs/29_PRIVACY_DATA_RETENTION.md`

## Goal
Run a formal go-live checklist and close blockers before production.

## Scope
Review security, backups/restore, alerting, provider credentials, payment webhooks, SPX readiness, legal/privacy content, domains/TLS, admin MFA, support/runbooks, capacity and rollback.

## Acceptance criteria
- No unresolved P0/P1 blocker.
- Backup restore drill evidence exists.
- Payment sandbox/production switch checklist exists.
- Secrets/permissions reviewed.
- Monitoring/alerts tested.
- Incident/rollback contacts/runbook documented.
- Privacy/terms/customer policies ready.

## Testing expectations
All automated suites green.
Manual operational acceptance checklist complete.
Failure simulations for key dependencies where practical.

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
