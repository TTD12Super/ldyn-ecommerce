# Task 002 — Spring Boot Backend Bootstrap

**Branch:** `feature/backend-bootstrap`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 001 merged

## Read first
- `docs/05_REPOSITORY_STRUCTURE.md`
- `docs/22_BACKEND_MODULES.md`
- `docs/30_CODING_STANDARDS.md`
- `docs/08_DATABASE_MIGRATION_POLICY.md`

## Goal
Create Java 21 Spring Boot modular-monolith foundation.

## Scope
Initialize Maven Spring Boot application under `backend/`.
Add Spring Web, Validation, Data JPA, Security foundation, Flyway, PostgreSQL driver, test tooling.
Create package/module skeleton and standardized error/request-id foundation.
Set Hibernate DDL mode to validate for non-throwaway environments.

## Acceptance criteria
- Java 21 build passes.
- Application boots with test profile.
- Package boundaries exist.
- Standard error envelope foundation exists.
- Flyway configured.
- No business tables/features yet.

## Testing expectations
Unit: error/helper unit tests.
Integration: Spring context boot.
API: health/smoke endpoint contract if exposed.
E2E: N/A until full stack exists.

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
