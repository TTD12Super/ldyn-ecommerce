# Task 008 — Gemology and Jewelry Attributes

**Branch:** `feature/gemology-product-model`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 007 merged

## Read first
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/07_DATABASE_DESIGN.md`

## Goal
Add real gemstone/jewelry attributes suitable for LDYN search and certificate representation.

## Scope
Implement normalized searchable gemological and jewelry attributes plus controlled extensibility for lab-specific fields.
Cover bangle, bead bracelet, ring, necklace and other types without forcing irrelevant fields.

## Acceptance criteria
- Product supports species, color, transparency, shape, treatment and relevant measurements.
- Jewelry-type-specific measurements are modeled safely.
- Type A/B/C/B+C can be represented for applicable jade reports without being globally required.
- Additional lab fields can be retained without destroying queryability.

## Testing expectations
Unit: validation/value normalization.
Integration: persistence and migration.
API: create/update/read gemological attributes.
E2E: admin adds gemology -> customer product detail displays it.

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
