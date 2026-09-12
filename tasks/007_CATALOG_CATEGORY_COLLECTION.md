# Task 007 — Catalog, Category and Collection

**Branch:** `feature/catalog-foundation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 006 merged

## Read first
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/20_CONTENT_SEO_I18N_CURRENCY.md`
- `docs/09_API_CONTRACT_RULES.md`

## Goal
Implement basic product lifecycle, bilingual product content, categories and collections without deep gemology/media yet.

## Scope
Add Flyway schema and backend APIs for draft/published/archived products, translations, categories and collections.
Add customer published-list/detail basics and admin CRUD.
Use VND canonical selling price.

## Acceptance criteria
- Admin can create/edit/publish/archive.
- Guest sees published products only.
- VI/EN translation fields available.
- SKU/slug uniqueness enforced.
- Price uses BigDecimal/numeric.
- Pagination implemented.

## Testing expectations
Unit: product lifecycle/translation rules.
Integration: repositories + migrations.
API: admin CRUD and public list/detail.
E2E: admin creates/publishes -> guest sees product.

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
