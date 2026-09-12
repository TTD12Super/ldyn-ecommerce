# Task 011 — Inventory Reservation

**Branch:** `feature/inventory-reservation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 010 merged

## Read first
- `docs/13_CART_CHECKOUT_INVENTORY.md`
- `docs/07_DATABASE_DESIGN.md`

## Goal
Prevent overselling of unique/low-stock products with transactional reservation.

## Scope
Implement inventory item and reservation lifecycle with configurable expiry.
Implement concurrency-safe reserve/release/finalize operations.
Add expiry worker/job foundation.

## Acceptance criteria
- Two simultaneous customers cannot reserve the same quantity beyond availability.
- Expired reservation releases stock.
- Sold item cannot be reserved.
- Concurrency test proves behavior.
- Reservation changes are transactional.

## Testing expectations
Unit: state/expiry rules.
Integration: concurrent PostgreSQL reservation tests.
API: reservation/checkout-facing contract where exposed.
E2E: two users compete for a unique product; only one succeeds.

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
