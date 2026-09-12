# Task 000 — Repository Bootstrap

**Branch:** `chore/repository-bootstrap`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** None

## Read first
- `AGENTS.md`
- `docs/05_REPOSITORY_STRUCTURE.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/26_CI_CD.md`

## Goal
Create the monorepo directory skeleton, baseline Git hygiene, PR template and non-secret example environment files without implementing business features.

## Scope
Create root folders for frontend, backend, ai-service, e2e, infra, scripts and GitHub workflows as placeholders. Add `.gitignore`, `.editorconfig` if desired, README pointers and `.env.example` files containing names only, never secrets.

Create `.github/pull_request_template.md` from the policy.

## Acceptance criteria
- Repository matches the target top-level structure.
- No business implementation is added.
- Secret/generated/media exclusions are present.
- PR template captures 4 test levels, migration and security impact.
- `main` protection instructions are documented.

## Testing expectations
Unit: N/A — no business code.
Integration: N/A.
API: N/A.
E2E: N/A.
Verify repository structure and Git ignore behavior manually/scripted.

## Out of scope
No React/Spring/Python application bootstrap yet.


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
