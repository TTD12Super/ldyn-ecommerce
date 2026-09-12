# Task 005 — Authentication and Identity

**Branch:** `feature/authentication-identity`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 004 merged

## Read first
- `docs/10_AUTH_SECURITY.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`

## Goal
Implement customer identity and authentication foundation with email/password first and provider-extensible external identity design.

## Scope
Implement register/login/logout/session/refresh strategy as selected.
Add email uniqueness and secure password hashing.
Create interfaces/model for Google/Facebook/Zalo account linking, but implement only providers explicitly configured in task execution.
Add `/users/me` profile basics.

## Acceptance criteria
- Guest can register/login.
- Passwords securely hashed.
- Protected endpoint rejects unauthenticated user.
- Account data not leaked.
- External identity schema supports provider linking.
- Auth rate-limit hook/config point exists.
- Security tests pass.

## Testing expectations
Unit: auth/password/session rules.
Integration: identity repository/security with PostgreSQL.
API: register/login/me/logout + invalid/unauthorized cases.
E2E: register -> login -> account access.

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
