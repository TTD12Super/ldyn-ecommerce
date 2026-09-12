# Task 014 — Full Payment Integration

**Branch:** `feature/payment-integration`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 013 merged

## Read first
- `docs/14_PAYMENT.md`
- `docs/23_EVENT_OUTBOX_CATALOG.md`
- `docs/10_AUTH_SECURITY.md`

## Goal
Implement provider-abstracted full-payment flow with verified webhook and idempotency.

## Scope
Implement payment intent/provider adapter and one configured provider integration or test adapter.
Persist webhook receipts.
Verify amount/currency/order/reference/signature.
Use outbox for downstream confirmed-payment event.

## Acceptance criteria
- 100% payment required.
- Redirect alone cannot mark paid.
- Duplicate webhook is harmless.
- Wrong amount/reference/signature rejected.
- Paid transition is atomic with outbox event.
- Secrets externalized.

## Testing expectations
Unit: payment state/idempotency/signature helpers.
Integration: DB transaction + outbox.
API: payment creation/webhook contract.
E2E: checkout -> simulated provider -> verified paid state.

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
