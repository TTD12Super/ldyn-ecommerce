# Task 015 — Order Lifecycle

**Branch:** `feature/order-lifecycle`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 014 merged

## Read first
- `docs/15_ORDER_SHIPPING_SPX.md`
- `docs/04_DOMAIN_MODEL.md`

## Goal
Implement order creation/history/status transitions based on verified payment and immutable snapshots.

## Scope
Create order/order-items/address snapshot/status history.
Define legal transitions.
Expose customer own-order history/detail and admin operational view.

## Acceptance criteria
- Paid event results in valid confirmed order flow.
- Historical product/price/address snapshot retained.
- Customer cannot access another customer's order.
- Invalid transitions rejected/audited.

## Testing expectations
Unit: transition rules.
Integration: payment/order/outbox behavior.
API: customer/admin order contracts.
E2E: paid checkout -> order history/detail.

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
