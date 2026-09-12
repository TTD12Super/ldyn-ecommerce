# 25 — Git, Branch and Pull Request Policy

## Official remote

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

`origin` MUST point to this repository.

## Main
`main` is always expected to be releasable.

## Branch per feature
Every feature/fix/refactor/chore requiring code change uses its own branch.

Examples:
- `feature/authentication`
- `feature/catalog-gemology`
- `fix/payment-webhook-idempotency`

## Direct push
Direct push to `main` is forbidden.

## Starting work
```bash
git checkout main
git pull --ff-only origin main
git checkout -b feature/<name>
```

## Commit style
Conventional Commits:
- `feat:`
- `fix:`
- `test:`
- `refactor:`
- `docs:`
- `chore:`

Prefer cohesive commits.

## PR
Feature branch -> `main`.

Required PR sections:
- Summary
- Linked task
- Changes
- DB migration
- API contract
- Security impact
- Test level 1
- Test level 2
- Test level 3
- Test level 4
- Regression/build
- UI screenshots
- Rollback/compatibility
- Known limitations

## Branch protection
Configure GitHub:
- require PR,
- require status checks,
- block force push,
- block direct push,
- require up-to-date branch if chosen,
- optionally require review.

## Merge
Use a consistent strategy, preferably squash merge for one-feature PRs unless preserving commit history provides value.

## After merge
```bash
git checkout main
git pull --ff-only origin main
```

## Mandatory push after tests

For every completed feature/fix/task:

1. Implement on its own branch.
2. Pass all four applicable testing levels.
3. Pass regression/build/security/migration checks.
4. Commit the tested implementation.
5. Push the branch to `https://github.com/TTD12Super/ldyn-ecommerce.git`.
6. Open a Pull Request to `main`.
7. Merge only when required checks pass.
8. Verify the merged commit is present on remote `main`.

A tested feature that has not been pushed to the official GitHub repository is **not complete**.
