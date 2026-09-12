# Task 028 — CI/CD Quality Gates

**Branch:** `chore/ci-cd-quality-gates`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 027 merged

## Read first
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/26_CI_CD.md`

## Goal
Enforce the one-branch/four-test-level policy through GitHub Actions and documented branch protection.

## Scope
Implement backend/frontend/AI/E2E/security workflows.
Add PR template and status check names.
Document branch protection settings.
Create `scripts/verify-all.sh` equivalent.

## Acceptance criteria
- PR automatically runs required checks.
- Failing required check blocks merge when protection configured.
- Flyway validation included.
- No direct production deploy from unreviewed feature branch.
- Artifacts tied to commit SHA.

## Testing expectations
Unit: covered by component pipelines.
Integration: CI testcontainers.
API: contract job.
E2E: dedicated job.
System proof: intentionally failing test must fail CI in validation branch/test context.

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
