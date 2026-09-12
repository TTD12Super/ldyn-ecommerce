# Task 006 — RBAC and Admin Foundation

**Branch:** `feature/rbac-admin-foundation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 005 merged

## Read first
- `docs/10_AUTH_SECURITY.md`
- `docs/19_ADMIN_FINANCE.md`

## Goal
Implement roles/permissions and secure admin route/API foundation.

## Scope
Add role/permission model and seed/bootstrap strategy.
Create minimal admin shell endpoint/UI route protected by backend RBAC.
Add audit hook for high-risk admin actions.

## Acceptance criteria
- CUSTOMER cannot access admin.
- SUPER_ADMIN can access authorized admin foundation.
- Permission check is backend-enforced.
- Role changes are auditable or prepared for audit.
- No frontend-only security.

## Testing expectations
Unit: permission rules.
Integration: persisted roles/user-role mapping.
API: authorized/unauthorized admin contracts.
E2E: customer denied; admin allowed.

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
