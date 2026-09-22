/ponytail ultra

Continue with LDYN Task 011 — Inventory Reservation.

Use the current session context and the Task 011 requirements already provided.
Do NOT re-read documentation files that were already read in this session unless a specific detail is genuinely needed.
Do NOT rerun the previous Task 000–010 baseline/unit/regression suites before implementation; they already passed.

Preflight only:
- verify official remote
- update clean `main`
- confirm Task 010 is merged
- inspect the current schema/code relevant to catalog, product lifecycle and Task 011 integration
- inspect the latest Flyway migration number
- create/use `feature/inventory-reservation`

Implement ONLY Task 011:

- inventory item model
- reservation model/lifecycle
- authoritative availability
- transactional reserve
- release
- finalize/sold transition
- configurable reservation expiry
- expiry worker/job foundation
- PostgreSQL concurrency safety
- prevent overselling
- prevent reserving sold/unavailable stock
- deterministic locking strategy
- safe handling of concurrent reserve/release/finalize/expiry races
- integrate Task 010 availability filtering with the new authoritative inventory state where appropriate

Keep the design minimal and reuse existing LDYN patterns.
Do not implement cart, checkout, payment, orders, shipping, or any Task 012+ behavior.

During implementation:
- run only focused Task 011 tests and affected tests while iterating
- do not repeatedly run the full repository suite

Required Task 011 tests:
- unit tests for inventory/reservation state and expiry rules
- PostgreSQL integration tests for locking/concurrency
- API/contract tests only for interfaces actually exposed
- E2E/system test where two users compete for stock=1 and only one succeeds
- expiry releases stock
- sold item cannot be reserved
- reservation changes are transactional

Before commit, run the final verification required for Task 011 once:
- Task 011 unit/integration/API/E2E
- backend clean verify
- frontend verification only if frontend was affected
- relevant catalog/search regression because Task 011 affects availability
- Flyway validation
- concurrency/security review
- `git diff --check`

Use Ponytail actively:
- `code-simplification`
- `ponytail-review`
- `ponytail-debt`
- `ponytail-gain`
- `ponytail-audit`

Fix only Task 011 issues; do not expand scope.

Then:
- review diff
- commit
- push branch
- verify remote SHA
- create PR
- merge after required gates pass
- verify remote `main`
- stop before Task 012

Keep progress updates concise.

Final report:
- inventory model
- reservation lifecycle
- locking/concurrency strategy
- expiry behavior
- availability semantics
- migration
- tests
- Ponytail findings
- commit SHA
- PR
- merge commit
- remote main verification
- confirm Task 012 was not started