# Task 018 — Reviews, Q&A and Moderation

**Branch:** `feature/reviews-qa`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 017 merged

## Read first
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`
- `docs/10_AUTH_SECURITY.md`

## Goal
Implement verified-purchase reviews plus product Q&A/comments and moderation.

## Scope
Review supports rating, title/text and optional media.
Only eligible verified purchaser may review.
Authenticated user may ask question; staff may answer/moderate.

## Acceptance criteria
- Purchase verification server-side.
- Duplicate review policy defined.
- Media security reused.
- Admin moderation authorized.
- Public display excludes hidden content.

## Testing expectations
Unit: review eligibility.
Integration: review/order relationship.
API: review/Q&A/moderation contracts.
E2E: purchased customer reviews; non-purchaser denied.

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
