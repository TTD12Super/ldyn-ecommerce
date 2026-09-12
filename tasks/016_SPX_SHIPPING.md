# Task 016 — SPX Shipping Integration

**Branch:** `feature/spx-shipping`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 015 merged

## Read first
- `docs/15_ORDER_SHIPPING_SPX.md`
- `docs/23_EVENT_OUTBOX_CATALOG.md`

## Goal
Integrate shipping through a provider abstraction and SPX adapter when credentials/API access are available.

## Scope
Implement ShippingProvider abstraction, shipment model, normalized statuses and async shipment creation.
If real SPX access is unavailable, implement a contract-faithful sandbox/stub adapter and document what remains.

## Acceptance criteria
- Paid/ready order can request shipment asynchronously.
- Provider outage does not corrupt paid order.
- Tracking ID/status stored.
- Customer shipping fee remains 0.
- Actual carrier cost can be recorded.
- Duplicate/retried creation handled safely.

## Testing expectations
Unit: status mapping.
Integration: shipping worker + DB + broker.
API: tracking/admin contracts.
E2E: confirmed order -> shipment stub/provider -> tracking.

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
