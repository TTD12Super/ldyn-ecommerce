# Task 026 — Security Hardening

**Branch:** `feature/security-hardening`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 025 merged

## Read first
- `docs/10_AUTH_SECURITY.md`
- `docs/29_PRIVACY_DATA_RETENTION.md`
- `docs/17_AI_RAG.md`

## Goal
Perform dedicated security hardening before deployment rather than relying only on feature-level checks.

## Scope
Review auth/session, RBAC, CORS/CSRF strategy, rate limits, upload security, webhook replay/idempotency, headers, secrets, AI tools, logging and admin MFA plan.
Add automated negative/security tests.

## Acceptance criteria
- No known direct-object authorization holes in critical APIs.
- Sensitive endpoints rate-limited.
- Security headers/config reviewed.
- Secrets absent from repo.
- Upload/webhook/AI abuse cases tested.
- Dependency scan integrated or prepared.

## Testing expectations
Unit: security helper/policy rules.
Integration: security filters/provider hooks.
API: negative auth/RBAC/rate/webhook tests.
E2E: key abuse paths denied.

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
