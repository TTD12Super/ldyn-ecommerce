# Task 032 — Production Deployment

**Branch:** `chore/production-deployment`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 031 approved and merged

## Read first
- `docs/27_DEPLOYMENT_SCALING.md`
- `docs/31_RELEASE_ROLLBACK.md`
- `docs/28_OBSERVABILITY_BACKUP_DR.md`

## Goal
Deploy approved LDYN release to production through controlled CI/CD and validate live health without bypassing safeguards.

## Scope
Deploy immutable release, run migration strategy, rolling application rollout, smoke checks and monitored verification.
Enable real provider integrations only after explicit credential/config review.

## Acceptance criteria
- Production HTTPS/DNS correct.
- Migration successful.
- Healthy app tasks behind load balancer.
- Public browse works.
- Auth works.
- Controlled payment verification completed as approved.
- Monitoring clean.
- Rollback path remains available.

## Testing expectations
Pre-deploy: all four levels green on release candidate.
Post-deploy: production-safe smoke tests only.
No destructive load testing against live production unless explicitly approved.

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
