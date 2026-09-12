# Task 025 — Finance and Profit Analytics

**Branch:** `feature/finance-profit-analytics`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 024 merged

## Read first
- `docs/19_ADMIN_FINANCE.md`
- `docs/07_DATABASE_DESIGN.md`

## Goal
Track real order costs and compute admin-only revenue/profit analytics.

## Scope
Implement order cost records and profit calculations.
Include product cost, actual shipping, payment fee, packaging, discount/refund/other costs.
Build admin summary endpoints/UI.

## Acceptance criteria
- Customer API never exposes cost/profit.
- Historical cost snapshots remain stable.
- Calculations use BigDecimal.
- Revenue/gross/net metrics reconcile against test fixtures.
- Role-protected finance views.

## Testing expectations
Unit: comprehensive money/profit calculations.
Integration: paid order + cost persistence.
API: FINANCE authorization and analytics contracts.
E2E: finance admin sees expected seeded report; customer denied.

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
