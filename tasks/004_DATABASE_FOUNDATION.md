# Task 004 — Database Foundation

**Branch:** `feature/database-foundation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 003 merged

## Read first
- `docs/07_DATABASE_DESIGN.md`
- `docs/08_DATABASE_MIGRATION_POLICY.md`
- `docs/04_DOMAIN_MODEL.md`

## Goal
Create the first Flyway schema foundation for identity and shared database conventions.

## Scope
Add initial migrations for users and shared identity/reference foundations required by subsequent tasks.
Define naming, timestamps, constraints and migration test support.
Do not create every future table in one migration.

## Acceptance criteria
- New Flyway migration(s) only.
- Empty DB migrates successfully.
- JPA validate succeeds for implemented entities.
- Constraints and indexes are intentional.
- Migration tests run in Testcontainers.

## Testing expectations
Unit: entity/value helper rules.
Integration: Flyway + PostgreSQL Testcontainers from empty DB.
API: N/A unless a DB smoke endpoint exists (prefer none).
E2E: N/A.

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
