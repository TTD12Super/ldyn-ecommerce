# Task 001 — React Frontend Bootstrap

**Branch:** `feature/frontend-bootstrap`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 000 merged

## Read first
- `docs/05_REPOSITORY_STRUCTURE.md`
- `docs/21_FRONTEND_UX.md`
- `docs/30_CODING_STANDARDS.md`

## Goal
Create the React + TypeScript + Vite application foundation and test/build tooling.

## Scope
Initialize React/TypeScript/Vite under `frontend/`.
Add routing/provider skeleton, Tailwind or chosen styling foundation, TanStack Query, i18n foundation and a minimal accessible shell.
Do not build commerce pages yet.

## Acceptance criteria
- App starts locally.
- Strict TypeScript enabled.
- Base routing works.
- VI/EN i18n framework initialized.
- Query provider configured.
- Production build succeeds.
- No business API invented.

## Testing expectations
Unit: smoke/component test for app shell.
Integration: provider/router integration smoke.
API: N/A.
E2E: browser opens home shell successfully.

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
