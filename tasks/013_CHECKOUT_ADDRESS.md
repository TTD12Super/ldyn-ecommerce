# Task 013 — Checkout and Vietnam Address

**Branch:** `feature/checkout-address`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 012 merged

## Read first
- `docs/13_CART_CHECKOUT_INVENTORY.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`

## Goal
Create authenticated checkout and Vietnam address management tied to inventory reservation.

## Scope
Implement customer address book, checkout validation, server-side totals and reservation creation.
Customer shipping fee displayed as 0 VND.

## Acceptance criteria
- Guest cannot checkout.
- Address validation present.
- Price/availability revalidated.
- Reservation created safely.
- Checkout total server-authoritative.
- Address snapshot strategy ready for order.

## Testing expectations
Unit: checkout calculation/validation.
Integration: checkout + inventory transaction.
API: address/checkout contracts.
E2E: authenticated cart -> checkout reservation.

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
