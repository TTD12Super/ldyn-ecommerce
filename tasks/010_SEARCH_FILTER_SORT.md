# Task 010 — Search, Filter and Sort

**Branch:** `feature/product-search-filter`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 009 merged

## Read first
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`
- `docs/09_API_CONTRACT_RULES.md`

## Goal
Implement customer product discovery using meaningful jewelry/gemological filters.

## Scope
Add keyword search plus allowlisted filters for jewelry type, gemstone, color, size, treatment, certificate, price, availability and collection.
Add sort options.
Index measured access paths.

## Acceptance criteria
- Filters combine correctly.
- Invalid filters handled consistently.
- Pagination stable.
- Sold/unpublished products excluded as required.
- Query plan/index decisions documented for major filters.

## Testing expectations
Unit: filter parsing/specification rules.
Integration: database search combinations.
API: query parameter contracts.
E2E: customer filters a seeded catalog and receives expected results.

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
