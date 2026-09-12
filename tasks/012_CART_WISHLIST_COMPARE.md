# Task 012 — Cart, Wishlist and Compare

**Branch:** `feature/cart-wishlist-compare`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 011 merged

## Read first
- `docs/13_CART_CHECKOUT_INVENTORY.md`
- `docs/21_FRONTEND_UX.md`

## Goal
Implement customer shopping intent features without trusting stale client price/stock.

## Scope
Implement cart and wishlist persisted for authenticated customers.
Implement product comparison UI/model suitable for product attributes.
Revalidate price/availability on server.

## Acceptance criteria
- Add/update/remove cart.
- Wishlist works.
- Compare shows useful aligned attributes.
- Customer cannot submit arbitrary trusted price.
- Unavailable products are clearly handled.

## Testing expectations
Unit: cart rules.
Integration: persistence.
API: cart/wishlist contracts.
E2E: login -> wishlist -> cart -> compare.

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
