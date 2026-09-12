# Task 023 — AI/RAG Assistant

**Branch:** `feature/ai-rag-assistant`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 022 merged

## Read first
- `docs/17_AI_RAG.md`
- `docs/10_AUTH_SECURITY.md`
- `docs/19_CONTENT_SEO_I18N_CURRENCY.md`

## Goal
Implement isolated RAG assistant with strict tool allowlist and prompt-injection defenses.

## Scope
Bootstrap FastAPI AI service.
Ingest approved knowledge sources into retrieval index.
Implement guardrails/tool router.
Allow product search/public info and securely authorized own-order lookup through controlled backend APIs.
Add frontend chat UI.

## Acceptance criteria
- Retrieved text cannot grant new privileges.
- No raw SQL/shell/arbitrary admin tool.
- Own-order access authorized.
- Insufficient evidence produces uncertainty, not fabricated claims.
- Rate limits and observability hooks exist.
- Commerce remains usable if AI service is down.

## Testing expectations
Unit: injection/tool authorization/guardrail tests.
Integration: retrieval + tool adapters.
API: AI endpoint contract, malformed/injection inputs.
E2E: product knowledge question and authorized order question.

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
