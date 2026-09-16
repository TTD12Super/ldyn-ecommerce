# Task 006 — RBAC and Admin Foundation

**Branch:** `feature/rbac-admin-foundation`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 005 merged

---

## Read first

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/10_AUTH_SECURITY.md`
- `docs/19_ADMIN_FINANCE.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`
- `tasks/005_AUTHENTICATION_IDENTITY.md`

Before implementation, inspect the actual Task 005 code and the current database schema already merged into `main`.

Do not guess the current authentication/session design. Reuse the Task 005 identity and session model.

---

# Goal

Implement the first production-oriented authorization layer for LDYN.

Task 005 answers:

```text
Who is this user?
```

Task 006 answers:

```text
What is this authenticated user allowed to do?
```

This task introduces:

- role-based access control,
- a minimal admin authorization foundation,
- secure role assignment/removal,
- backend-enforced admin access,
- safe ADMIN bootstrap,
- protection against removing the final ADMIN,
- auditable role changes,
- a minimal `/admin` frontend route/shell.

Keep the model intentionally small.

The only roles implemented in this task are:

```text
USER
ADMIN
```

Do not introduce a large enterprise role hierarchy yet.

Possible future roles such as `SUPPORT` and `CONTENT_EDITOR` may be documented as future extensions, but they must **not** be implemented in Task 006.

---

# Context From Previous Tasks

## Existing identity foundation

Task 004 introduced the initial user persistence foundation.

Task 005 expanded it with customer authentication.

The existing database already contains concepts such as:

```text
users
user_credentials
auth_sessions
auth_challenges
external_identities
```

Task 006 extends this schema using a **new Flyway migration**.

Never edit already-applied migrations from Task 004 or Task 005.

---

## Existing authentication model

Task 005 uses the existing Spring Security authentication foundation with:

- server-controlled authenticated sessions,
- Secure / HttpOnly cookie-based browser authentication,
- CSRF protection,
- explicit CORS configuration,
- session revocation,
- authenticated principal,
- deny-by-default endpoint security.

Task 006 must build authorization on top of that system.

Do not create:

- a second login system,
- a second user table,
- a separate admin authentication database,
- JWT authentication only for admin,
- frontend-only security,
- localStorage authentication,
- hard-coded admin credentials.

---

# Role Model

Task 006 implements exactly two roles.

## USER

Represents a normal LDYN customer.

A `USER` may use normal customer features provided by current and future tasks.

Examples:

```text
GET /api/v1/users/me
cart
wishlist
checkout
orders belonging to that user
reviews
addresses
```

A `USER` must not access admin endpoints.

---

## ADMIN

Represents the shop administrator.

An `ADMIN` may:

- access the admin foundation,
- view their own admin identity/role information,
- inspect another user's roles,
- assign `USER` or `ADMIN`,
- revoke roles where allowed,
- create another ADMIN,
- perform future admin operations introduced by later tasks.

Task 006 does **not** implement all future admin business features.

Examples of features that remain for later tasks:

```text
product management
inventory management
order administration
payment administration
shipping administration
finance dashboards
content management
```

---

# Authorization Principle

Backend authorization is authoritative.

Frontend visibility is only user experience.

Never rely only on logic such as:

```text
hide admin button from USER
```

Even if a USER manually calls:

```text
/api/v1/admin/...
```

the backend must reject it.

Expected behavior:

```text
Unauthenticated
    ↓
protected endpoint
    ↓
401

Authenticated USER
    ↓
admin endpoint
    ↓
403

Authenticated ADMIN
    ↓
authorized admin endpoint
    ↓
200 / expected business response
```

---

# Database Design

Extend the existing Task 004/005 schema through a new Flyway migration.

Recommended normalized model:

```text
users
  │
  └── user_roles
         │
         └── roles
```

## `roles`

Recommended fields:

```text
id
code
created_at
```

Role codes implemented in Task 006:

```text
USER
ADMIN
```

Requirements:

- role code must be unique,
- role code must not be blank,
- role codes are stable identifiers,
- use database constraints where appropriate.

---

## `user_roles`

Recommended fields:

```text
user_id
role_id
assigned_at
assigned_by
```

Requirements:

- foreign key to `users`,
- foreign key to `roles`,
- unique `(user_id, role_id)`,
- duplicate assignment must not create duplicate rows,
- `assigned_by` should reference the actor where practical,
- role membership must be efficiently queryable.

Exact physical naming must follow the conventions already established by Tasks 004 and 005.

---

# Default USER Role

Normal customers must receive the `USER` role.

The implementation must support:

```text
new registration
    ↓
USER role assigned
```

Existing users created before Task 006 must also receive the intended baseline role.

Use an idempotent migration/bootstrap strategy so previously registered customers are not left without a role.

Do not rely on frontend assumptions.

---

# Role Assignment Rules

Only an authenticated `ADMIN` may change roles.

Normal users must never be able to elevate themselves.

A customer-facing DTO must never accept authorization data such as:

```json
{
  "role": "ADMIN"
}
```

or:

```json
{
  "roles": ["ADMIN"]
}
```

Role mutation must only happen through dedicated admin authorization code.

---

# ADMIN Bootstrap

The system needs a safe way to create the first ADMIN.

Do not create default credentials such as:

```text
admin / admin123
```

Do not hard-code:

- admin email,
- admin password,
- admin user ID,
- production secrets.

Preferred strategy:

```text
1. Register a normal Task 005 user
2. Verify the account using the normal Task 005 flow
3. Run an explicit controlled ADMIN bootstrap mechanism
4. Promote that existing user to ADMIN
5. Record the action
6. Keep bootstrap disabled during normal runtime
```

The bootstrap mechanism must be:

- disabled by default,
- explicit,
- safe for local/staging/production setup,
- idempotent where practical,
- not exposed as a public anonymous HTTP endpoint,
- documented.

Do not create a second admin login system.

ADMIN must authenticate using the same Task 005 authentication system.

---

# Last ADMIN Protection

The application must never accidentally reach:

```text
0 ADMIN users
```

through normal role-management APIs.

Before removing `ADMIN`, the backend must guarantee at least one effective ADMIN remains.

Example:

```text
ADMIN A
ADMIN B
```

A may revoke B because A still remains.

But if only:

```text
ADMIN A
```

exists, A must not be able to remove the last ADMIN role.

Return a stable API error such as:

```text
LAST_ADMIN_REQUIRED
```

Do not expose SQL or internal exception details.

---

# Concurrent ADMIN Revocation

The last-admin invariant must remain correct under concurrent requests.

Dangerous race:

```text
ADMIN A removes ADMIN from B
ADMIN B removes ADMIN from A
```

A naive implementation could allow both transactions to see two admins and commit, leaving zero admins.

Task 006 must prevent this.

Use an appropriate PostgreSQL transaction/locking strategy.

The implementation must include an integration test proving concurrent revocations cannot remove all ADMIN accounts.

Do not solve this only with:

```java
if (adminCount > 1)
```

without proper transaction/locking protection.

---

# API Foundation

Task 006 introduces a minimal admin API.

Recommended endpoints:

```text
GET    /api/v1/admin/me
GET    /api/v1/admin/users/{userId}/roles
POST   /api/v1/admin/users/{userId}/roles/{roleCode}
DELETE /api/v1/admin/users/{userId}/roles/{roleCode}
```

Exact controller organization may follow existing project conventions.

---

## `GET /api/v1/admin/me`

Purpose:

Return safe information about the authenticated administrator.

Expected access:

```text
Unauthenticated → 401
USER            → 403
ADMIN           → 200
```

Example safe response:

```json
{
  "id": "uuid",
  "email": "admin@example.com",
  "roles": ["USER", "ADMIN"]
}
```

Do not return:

- password hashes,
- session token hashes,
- raw session tokens,
- authentication challenges,
- provider secrets,
- internal credential metadata.

---

## `GET /api/v1/admin/users/{userId}/roles`

Purpose:

Allow ADMIN to inspect role membership.

Expected access:

```text
USER  → 403
ADMIN → allowed
```

Do not expose unrelated private customer data.

---

## `POST /api/v1/admin/users/{userId}/roles/{roleCode}`

Purpose:

Assign a role.

Supported Task 006 role codes:

```text
USER
ADMIN
```

Requirements:

- caller must be ADMIN,
- target user must exist,
- role must exist,
- duplicate assignment must be handled safely,
- operation must be transaction-safe,
- operation must be auditable.

---

## `DELETE /api/v1/admin/users/{userId}/roles/{roleCode}`

Purpose:

Revoke a role.

Requirements:

- caller must be ADMIN,
- target user must exist,
- role must exist,
- removing the final ADMIN must fail,
- concurrency must not break the last-admin invariant,
- repeated removal must behave predictably,
- operation must be auditable.

---

# Spring Security Integration

Reuse the authenticated principal created by Task 005.

Conceptually:

```text
Task 005 session
    ↓
authenticated user
    ↓
load roles
    ↓
Spring Security authorities
    ↓
authorization rule
```

Using Spring role semantics is acceptable.

Example:

```java
.hasRole("ADMIN")
```

or an equivalent authority-based implementation consistent with the existing codebase.

Do not scatter custom manual role checks across controllers when Spring Security can enforce the security boundary centrally.

---

# Security Configuration

The current deny-by-default behavior must remain.

Conceptually:

```java
.requestMatchers("/api/v1/admin/**")
    .hasRole("ADMIN")

.anyRequest()
    .denyAll()
```

Exact matcher ordering must preserve the behavior of existing Task 005 endpoints.

Do not accidentally:

- make `/api/v1/admin/**` public,
- break `/api/v1/users/me`,
- disable CSRF,
- weaken CORS,
- replace the existing session model.

---

# CSRF

Admin role mutation APIs are state-changing operations.

Examples:

```text
POST
DELETE
```

They must remain protected by the Task 005 CSRF strategy.

Do not exempt admin mutation endpoints from CSRF merely to simplify development or tests.

Automated tests must use the application's legitimate CSRF mechanism.

---

# CORS

Preserve the explicit credentialed CORS policy from Task 005.

If Task 006 introduces:

```text
DELETE
```

for role removal, update the CORS method allowlist accordingly.

Do not use:

```text
Access-Control-Allow-Origin: *
```

with authenticated credential cookies.

---

# Audit

Role changes are high-risk administrative actions.

Task 006 must record enough audit evidence for:

```text
role assigned
role revoked
ADMIN bootstrap
```

At minimum capture:

```text
actor_user_id
target_user_id
role
action
timestamp
request_id
```

Recommended actions:

```text
ROLE_ASSIGNED
ROLE_REVOKED
ADMIN_BOOTSTRAPPED
```

Where practical, the authorization mutation and audit record should be committed atomically.

Never audit/log:

- passwords,
- password hashes,
- raw session tokens,
- session token hashes,
- CSRF tokens,
- verification tokens,
- password-reset tokens,
- OAuth authorization codes,
- OAuth access tokens,
- provider client secrets.

Task 027 may later introduce broader observability/audit infrastructure.

Task 006 only needs the smallest reliable audit implementation required for RBAC-sensitive operations.

---

# Minimal Admin Frontend

Add a minimal route:

```text
/admin
```

This is only the admin foundation.

A minimal page may contain:

```text
LDYN Admin
Signed in as: admin@example.com
```

The frontend may check admin authorization through:

```text
GET /api/v1/admin/me
```

Expected UX:

```text
USER
    ↓
attempt /admin
    ↓
backend rejects
    ↓
frontend shows access denied / redirects safely
```

React route guards are not the security boundary.

The backend remains authoritative.

Do not build the complete admin dashboard in Task 006.

---

# Error Contract

Reuse the existing project `ApiError`.

Example:

```json
{
  "code": "ACCESS_DENIED",
  "message": "Access is denied",
  "requestId": "...",
  "fieldErrors": []
}
```

Recommended stable codes where appropriate:

```text
AUTHENTICATION_REQUIRED
ACCESS_DENIED
ROLE_NOT_FOUND
USER_NOT_FOUND
LAST_ADMIN_REQUIRED
```

Do not expose:

- SQL errors,
- stack traces,
- internal exception class names,
- sensitive security metadata.

---

# HTTP Semantics

Expected behavior:

```text
Unauthenticated protected request
→ 401

Authenticated USER accessing admin
→ 403

ADMIN accessing authorized admin resource
→ success

Missing target user
→ 404 where appropriate

Unknown role
→ stable client-safe error

Last ADMIN removal
→ business-rule/conflict response with stable code
```

Follow `docs/09_API_CONTRACT_RULES.md` for exact project conventions.

---

# Database Migration Rules

Create a new Flyway migration.

Conceptual sequence:

```text
V1__initial_identity.sql
V2__customer_authentication.sql
V3__rbac_admin_foundation.sql
```

Use the actual next migration version present when Task 006 begins.

Before creating the migration:

```bash
ls backend/src/main/resources/db/migration
```

Requirements:

- migration succeeds on the current schema,
- migration succeeds when Flyway builds an empty DB from all migrations,
- already-applied migrations remain unchanged,
- Hibernate remains `ddl-auto=validate`,
- PostgreSQL remains authoritative,
- constraints/indexes are intentional,
- migrations remain forward-only.

---

# Transaction Rules

Role assignment/removal are security-sensitive writes.

Use proper transactions.

Particularly:

```text
revoke ADMIN
```

must enforce the last-admin invariant inside the same safe transaction boundary.

Where audit persistence is implemented, prefer:

```text
role change
+
audit record
```

inside the same transaction.

---

# No Mass Assignment

Authorization fields must never appear as trusted customer input.

Task 005 registration must not become:

```json
{
  "email": "user@example.com",
  "password": "...",
  "role": "ADMIN"
}
```

Customer profile updates must not mutate roles.

Only dedicated ADMIN RBAC APIs may change authorization.

---

# Future Role Extensibility

Task 006 intentionally implements only:

```text
USER
ADMIN
```

The persistence model should allow future roles without redesigning the identity system.

Possible future examples:

```text
SUPPORT
CONTENT_EDITOR
```

They are **not** implemented in Task 006.

Do not add unused role constants, seeded rows, permissions or endpoints for them yet.

---

# Scope

## Included

- `USER` role,
- `ADMIN` role,
- persisted role model,
- user-role mapping,
- default USER assignment,
- ADMIN bootstrap,
- backend ADMIN authorization,
- minimal admin APIs,
- role assignment,
- role removal,
- last ADMIN protection,
- concurrent last-admin protection,
- audit of role changes,
- minimal `/admin` frontend shell,
- tests,
- documentation,
- Flyway migration.

## Out of scope

Do NOT implement:

- SUPPORT,
- CONTENT_EDITOR,
- complex permission matrices,
- product CRUD,
- inventory admin,
- order administration,
- finance dashboards,
- payment administration,
- shipping administration,
- promotions,
- full customer-support console,
- full content-management UI,
- AI/RAG admin tooling,
- advanced audit dashboards,
- Task 007 or later functionality.

Do not automatically start a future task.

---

# Testing Expectations

All four test levels must be considered.

For Task 006, all four should normally contain meaningful coverage.

---

## Level 1 — Unit

Test meaningful authorization/business rules.

At minimum:

- USER cannot satisfy ADMIN authorization.
- ADMIN satisfies ADMIN authorization.
- valid role assignment logic.
- duplicate role assignment handling.
- invalid role handling.
- last ADMIN removal rule.
- role representation/mapping.
- audit event creation logic where appropriate.

Avoid meaningless framework tests.

---

## Level 2 — Integration

Use real PostgreSQL through Testcontainers for authoritative persistence/concurrency behavior.

Test at minimum:

- Flyway migration succeeds.
- `roles` constraints.
- `user_roles` constraints.
- USER persistence.
- ADMIN persistence.
- duplicate `(user_id, role_id)` is prevented/handled.
- foreign keys work.
- existing users receive the intended baseline role.
- new users receive USER.
- role assignment persists.
- role revocation persists.
- last ADMIN cannot be removed.
- two concurrent revocations cannot produce zero ADMIN.
- audit records persist correctly where implemented.
- JPA/schema validation passes.

Do not rely only on H2 for concurrency behavior.

---

## Level 3 — API / Contract

Test through Spring Security and the real HTTP contract.

### `/api/v1/admin/me`

```text
anonymous → 401
USER      → 403
ADMIN     → 200
```

### Role inspection

```text
USER      → 403
ADMIN     → success
```

### Role assignment

Test:

- ADMIN assigns ADMIN to USER.
- ADMIN assigns USER where applicable.
- USER assignment attempt → 403.
- anonymous assignment attempt → 401.
- missing target user.
- invalid role.
- duplicate assignment.

### Role removal

Test:

- ADMIN removes a role safely.
- USER removal attempt → 403.
- anonymous removal attempt → 401.
- last ADMIN removal rejected.
- errors follow `ApiError`.

### Task 005 regression

Verify existing authentication still works:

```text
register
login
logout
email verification
password reset
GET /api/v1/users/me
```

---

## Level 4 — E2E / System

Demonstrate the real application behavior.

### USER flow

```text
register/login USER
    ↓
attempt /admin
    ↓
access denied
```

### ADMIN flow

```text
login ADMIN
    ↓
open /admin
    ↓
minimal admin shell rendered
```

### Role-management flow

Demonstrate at least one real ADMIN RBAC operation through the application stack.

If browser automation is used, preserve the Task 005 cookie + CSRF flow.

Do not bypass security to make E2E tests pass.

---

# Security Regression Checklist

Before completion verify:

- Task 005 session authentication still works.
- CSRF remains enabled.
- CORS remains explicit.
- Secure cookie behavior is not weakened.
- default-deny behavior remains.
- USER cannot access admin endpoints.
- ADMIN authorization is backend-enforced.
- normal customer DTOs cannot mutate roles.
- no default admin password exists.
- no secret is committed.
- last ADMIN cannot be removed.
- concurrent revocation cannot create zero ADMIN.
- audit data contains no authentication secrets.

---

# Performance / Query Expectations

Authorization may execute frequently.

Add appropriate indexes for role lookup such as:

```text
user_roles.user_id
user_roles.role_id
roles.code
```

Avoid Redis caching in Task 006 unless a real requirement is demonstrated.

Correct authorization is more important than premature caching.

---

# Documentation

Update relevant documentation with:

- implemented roles,
- ADMIN bootstrap procedure,
- authorization behavior,
- admin endpoints,
- role assignment/removal rules,
- last ADMIN invariant,
- audit behavior,
- local testing procedure,
- migration added by Task 006.

If `SUPPORT` or `CONTENT_EDITOR` are mentioned, label them clearly as future optional roles only.

---

# Mandatory Workflow

Follow:

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`

---

# Preflight

Before coding:

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Expected official remote:

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

The working tree must be clean.

Confirm Java 21:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"

java --version
mvn --version
```

Do not weaken Maven Enforcer to allow Java 25.

---

# Baseline Verification

Verify current `main` before Task 006 changes.

At minimum:

```bash
mvn -f backend/pom.xml clean verify
```

Run the relevant existing frontend checks according to repository scripts/docs.

If baseline fails for an unrelated reason:

- stop,
- document the failure,
- do not hide it,
- do not mix unrelated fixes into Task 006 without justification.

---

# Create Branch

```bash
git checkout -b feature/rbac-admin-foundation
```

Verify:

```bash
git branch --show-current
git status
```

Expected:

```text
feature/rbac-admin-foundation
```

Do not code on `main`.

---

# Recommended Implementation Order

```text
1. Inspect Task 005 auth/session principal
2. Inspect current migrations
3. Design minimal USER/ADMIN schema
4. Add Flyway migration
5. Add RBAC persistence/application logic
6. Attach roles to authenticated principal
7. Add backend ADMIN authorization
8. Add ADMIN bootstrap
9. Add role-management APIs
10. Add last-ADMIN protection
11. Add concurrent revocation protection
12. Add audit recording
13. Add minimal frontend /admin route
14. Add tests
15. Run full regression
16. Review diff
17. Commit
18. Push
19. Create PR
20. Merge after required checks
21. Verify remote main
22. STOP
```

Do not start with frontend admin UI before backend authorization exists.

---

# Build and Regression

After implementation, run the complete Task 006 test suite and required regressions.

At minimum:

```bash
mvn -f backend/pom.xml clean verify
```

Run frontend:

- lint,
- type checking,
- unit/integration tests,
- production build,
- relevant Playwright/system tests,

using existing project scripts.

Do not claim PASS unless the command actually passed.

Record:

```text
command
result
test count where available
relevant evidence
```

---

# Diff Review

Before commit:

```bash
git status
git diff --check
git diff
```

Verify:

- no unrelated changes,
- no secrets,
- no generated junk,
- no accidental edits to previous migrations,
- no Task 007 implementation,
- no weakening of Task 005 security.

---

# Commit

Recommended conventional commit:

```bash
git add <reviewed-files>
git commit -m "feat: add RBAC admin foundation"
```

Verify:

```bash
git status
git log -1 --oneline
```

---

# Push

Push the tested branch:

```bash
git push -u origin feature/rbac-admin-foundation
```

Verify the branch exists on the official remote.

A local commit alone does not complete the task.

---

# Pull Request

Create a PR:

```text
feature/rbac-admin-foundation
        ↓
main
```

PR summary should include:

- USER/ADMIN role model,
- database migration,
- ADMIN bootstrap strategy,
- backend authorization rules,
- admin APIs,
- last ADMIN protection,
- concurrency protection,
- audit behavior,
- minimal frontend admin shell,
- test evidence,
- security review,
- known limitations,
- explicit out-of-scope items.

Do not claim future roles are implemented.

---

# Merge Gate

Merge only after required checks/review pass.

After merge:

```bash
git checkout main
git pull --ff-only origin main
git status
git log -1 --oneline
```

Verify the Task 006 merged commit exists on remote `main`.

---

# Acceptance Criteria

## Role Model

- [ ] `USER` exists.
- [ ] `ADMIN` exists.
- [ ] roles are persisted.
- [ ] user-role mapping is persisted.
- [ ] duplicate role mappings are prevented.
- [ ] existing customers receive the intended USER role.
- [ ] new customers receive USER.

## Authorization

- [ ] anonymous users cannot access admin APIs.
- [ ] USER cannot access admin APIs.
- [ ] ADMIN can access the admin foundation.
- [ ] backend enforces authorization.
- [ ] frontend guards are not treated as security.
- [ ] default-deny behavior remains.

## Role Management

- [ ] ADMIN can inspect user roles.
- [ ] ADMIN can assign supported roles.
- [ ] ADMIN can revoke supported roles.
- [ ] USER cannot assign/revoke roles.
- [ ] normal customer DTOs cannot change roles.
- [ ] invalid role assignment is safely rejected.

## ADMIN Safety

- [ ] no default admin credentials exist.
- [ ] first ADMIN can be created using controlled bootstrap.
- [ ] bootstrap is disabled during normal runtime.
- [ ] last ADMIN cannot be removed.
- [ ] concurrent revocations cannot produce zero ADMIN.

## Audit

- [ ] role assignment is auditable.
- [ ] role removal is auditable.
- [ ] bootstrap is auditable where implemented.
- [ ] audit data contains no authentication secrets.

## Security

- [ ] Task 005 session model is reused.
- [ ] CSRF remains enforced.
- [ ] CORS remains explicit.
- [ ] authentication cookie security is not weakened.
- [ ] role/admin data is never trusted from frontend alone.
- [ ] no secrets are committed.

## Frontend

- [ ] minimal `/admin` route exists.
- [ ] USER is denied.
- [ ] ADMIN can access the minimal admin shell.
- [ ] backend remains the real authorization boundary.

## Database

- [ ] new Flyway migration created.
- [ ] previous migrations remain unchanged.
- [ ] migration succeeds on PostgreSQL.
- [ ] schema validation passes.
- [ ] relevant constraints/indexes exist.

## Testing

- [ ] Level 1 Unit passed.
- [ ] Level 2 Integration passed.
- [ ] Level 3 API/Contract passed.
- [ ] Level 4 E2E/System passed or valid N/A documented.
- [ ] Task 005 regression passed.
- [ ] backend build passed.
- [ ] frontend regression passed where applicable.

## Git / Delivery

- [ ] correct feature branch used.
- [ ] tested implementation committed.
- [ ] branch pushed to official GitHub repository.
- [ ] remote branch verified.
- [ ] PR created.
- [ ] required checks/review completed.
- [ ] PR merged.
- [ ] merged commit verified on remote `main`.

---

# Definition of Done

Task 006 is not Done merely because it works locally.

It is Done only when:

```text
implementation complete
+
security reviewed
+
database migration validated
+
all required test levels completed
+
regression passed
+
diff reviewed
+
tested commit created
+
feature branch pushed
+
PR processed
+
merge completed
+
remote main verified
```

**A task is not complete until its tested changes have been pushed to the official GitHub repository.**

---

# Final Report

At completion provide:

```text
Task:
Task 006 — RBAC and Admin Foundation

Branch:
feature/rbac-admin-foundation

Implemented:
- USER / ADMIN role model
- role persistence
- user-role mapping
- default USER behavior
- ADMIN bootstrap
- backend admin authorization
- role-management APIs
- last ADMIN protection
- concurrency protection
- audit behavior
- minimal /admin frontend shell

Database migration:
<file>

Test Level 1:
<command/result>

Test Level 2:
<command/result>

Test Level 3:
<command/result>

Test Level 4:
<command/result>

Regression:
<command/result>

Security checks:
<summary>

Commit:
<hash>

Remote branch:
<verified>

Pull Request:
<link>

Merge:
<merge commit>

Remote main:
<verified>

Known limitations:
<items or none>

Out of scope confirmed:
- SUPPORT not implemented
- CONTENT_EDITOR not implemented
- no Task 007+ functionality

Status:
DONE / BLOCKED
```

---

# STOP CONDITION

After Task 006 is completed and merged:

**STOP.**

Do not automatically start Task 007.

Wait for explicit instruction before continuing.
