# Task 021 — Behavior Tracking

**Branch:** `feature/behavior-tracking`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 020 merged

## Read first
- `docs/16_RECOMMENDATION_ENGINE.md`
- `docs/29_PRIVACY_DATA_RETENTION.md`
- `docs/23_EVENT_OUTBOX_CATALOG.md`

## Goal
Collect privacy-aware user/session behavior events asynchronously for personalization.

## Scope
Implement frontend event batching and backend ingestion.
Validate event types/metadata.
Publish processing events to RabbitMQ or persist reliably according to chosen design.
Support anonymous session ID and authenticated user.

## Acceptance criteria
- Client cannot submit trusted recommendation score.
- Events are validated and bounded.
- Batch endpoint exists.
- Page navigation not blocked by processing.
- No unnecessary PII in metadata.
- Retention/config documented.

## Testing expectations
Unit: event validation.
Integration: ingestion -> queue/store.
API: batch contract/rate-limit behavior.
E2E: browsing emits expected test events without breaking UX.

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
