# Task 009 — Media and Certificate

**Branch:** `feature/media-certificate`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 008 merged

## Read first
- `docs/12_CERTIFICATE_MEDIA.md`
- `docs/11_CATALOG_GEMOLOGY.md`
- `docs/10_AUTH_SECURITY.md`

## Goal
Implement secure product media and laboratory certificate management.

## Scope
Create media/certificate schema, object-storage abstraction and local-development implementation.
Support images, zoom source, video metadata, certificate images/PDF, laboratory/report number/verification metadata.
Implement secure admin upload flow.

## Acceptance criteria
- Multiple ordered media assets supported.
- Certificate metadata/public display works.
- Binary data not stored directly in Postgres.
- Upload type/size validation exists.
- Public/private object access rules are explicit.

## Testing expectations
Unit: media/certificate validation.
Integration: object-storage adapter + DB metadata.
API: admin upload/finalize and public metadata contracts.
E2E: admin attaches media/certificate -> guest views product assets.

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
