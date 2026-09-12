# 31 — Release and Rollback

## Environments
- local
- CI
- staging
- production

Never use production as a test environment.

## Release unit
Artifacts/images are immutable and tied to commit SHA/version.

## Staging
Before production:
- migration rehearsal,
- smoke tests,
- critical E2E,
- integration with sandbox/provider test modes where available.

## Production
Use rolling deployment and health checks.
Monitor errors/latency/business signals during release.

## Rollback
App rollback allowed only if DB schema remains compatible.

If new migration is additive:
- rollback app may be safe.

If incompatible/destructive:
- use forward fix or documented recovery plan.

## Feature flags
Use only for high-risk/incremental features where the operational value is clear. Do not hide unfinished architecture behind dozens of permanent flags.

## Emergency
Hotfix still uses a branch and tests proportional to risk.
Post-incident:
- root cause,
- missing test/control,
- corrective action.
