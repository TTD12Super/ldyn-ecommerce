# 32 — Definition of Done

A feature is Done only when:

## Scope
- Task acceptance criteria satisfied.
- No unrelated work included.

## Code
- Maintainable.
- Module boundaries respected.
- No known critical TODO.

## Database
- New Flyway migration for schema changes.
- Migration verified from clean DB.
- No old migration edited.
- JPA schema validation passes.

## Tests
- Unit: PASS or justified N/A.
- Integration: PASS or justified N/A.
- API/Contract: PASS or justified N/A.
- E2E/System: PASS or justified N/A.
- Regression/build: PASS.

## Security
- Authorization reviewed.
- Input validation.
- No secrets.
- Sensitive logs reviewed.
- File/webhook/AI threat considerations addressed when applicable.

## Performance
No obvious N+1/unbounded query/unbounded payload.
Caching/async only when justified.

## Docs
API/migration/config/operational docs updated.

## Git
- Remote is the official LDYN repository: `https://github.com/TTD12Super/ldyn-ecommerce.git`.
- Feature branch.
- Clean diff.
- Conventional commit(s).
- Tested feature branch has been pushed to GitHub.
- PR created.
- Required CI green.
- Review complete.
- Merged into main through policy.

Anything less is not Done.
