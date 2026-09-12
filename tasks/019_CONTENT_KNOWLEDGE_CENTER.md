# Task 019 — Knowledge Center

**Branch:** `feature/knowledge-center`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 018 merged

## Read first
- `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
- `docs/21_FRONTEND_UX.md`

## Goal
Create bilingual knowledge/content publishing foundation for customer education and later RAG ingestion.

## Scope
Implement article/category/translations, draft/publish, SEO fields, admin editing and public reading pages.

## Acceptance criteria
- VI/EN content.
- Draft hidden publicly.
- Stable slugs.
- SEO metadata.
- Published content can be identified as approved RAG source later.

## Testing expectations
Unit: publication/translation rules.
Integration: content persistence.
API: admin/public article contracts.
E2E: admin publishes -> guest reads.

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
