# Task 017 — Zalo and Email Notifications

**Branch:** `feature/notifications`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 016 merged

## Read first
- `docs/18_NOTIFICATION.md`
- `docs/23_EVENT_OUTBOX_CATALOG.md`

## Goal
Deliver transactional notifications asynchronously with Zalo-first domestic strategy and email fallback.

## Scope
Implement notification model, channel abstraction, templates and delivery worker.
Integrate email provider first if easiest; Zalo adapter when business credentials/templates are available.

## Acceptance criteria
- Notifications do not block order/payment.
- Delivery attempts tracked.
- VI/EN templates supported.
- Failure/retry visible.
- No secrets in templates/logs.

## Testing expectations
Unit: routing/template selection.
Integration: queue -> delivery adapter.
API: preference endpoint if in scope.
E2E: order event produces expected test notification.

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
