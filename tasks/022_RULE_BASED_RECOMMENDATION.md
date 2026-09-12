# Task 022 — Rule-Based Recommendation

**Branch:** `feature/rule-based-recommendation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 021 merged

## Read first
- `docs/16_RECOMMENDATION_ENGINE.md`
- `docs/11_CATALOG_GEMOLOGY.md`

## Goal
Build explainable personalized recommendation V1 using behavior, recency and catalog attributes.

## Scope
Implement preference worker/store, configurable weights/decay, candidate generation, ranking, diversity and Redis snapshot cache.
Support authenticated and anonymous-session recommendations.

## Acceptance criteria
- Preference score derived server-side.
- High-value actions weigh more than simple views.
- Recency decay implemented/tested.
- Sold/unavailable excluded.
- Recommendation includes diversity/exploration.
- Redis cache works with fallback.
- Diagnostic explanation available for admin/test, not necessarily customer.

## Testing expectations
Unit: scoring/decay/ranking/diversity.
Integration: events -> preferences -> Redis recommendations.
API: recommendation endpoints.
E2E: viewing/filtering/wishlist changes recommended products predictably.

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
