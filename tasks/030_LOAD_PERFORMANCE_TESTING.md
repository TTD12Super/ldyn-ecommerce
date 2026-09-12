# Task 030 — Load and Performance Testing

**Branch:** `feature/load-performance-testing`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 029 merged

## Read first
- `docs/03_NON_FUNCTIONAL_REQUIREMENTS.md`
- `docs/27_DEPLOYMENT_SCALING.md`
- `docs/28_OBSERVABILITY_BACKUP_DR.md`

## Goal
Measure and tune LDYN toward the concurrent-user target using realistic k6/Gatling scenarios.

## Scope
Create staged load scenarios for browse/search/product/login/cart/checkout while excluding unsafe real payment side effects.
Measure app, DB, Redis, broker and CDN behavior.
Optimize measured bottlenecks only.

## Acceptance criteria
- Reproducible load scripts.
- Results include RPS, P50/P95/P99, errors, CPU/memory, DB pool, cache hit, queue depth.
- Capacity conclusion is evidence-based.
- Autoscaling behavior observed.
- Bottleneck fixes have before/after evidence.

## Testing expectations
Unit: N/A for load harness except helper tests.
Integration/API: load uses staging contracts.
E2E/System: capacity scenario itself is system testing.
Do not claim 10k support unless results actually demonstrate accepted profile.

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
