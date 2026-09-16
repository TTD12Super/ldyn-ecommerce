# Task 006 — RBAC and admin foundation

The only implemented roles are `USER` and `ADMIN`. The Task 005 persistent session,
HttpOnly cookie, CSRF exchange, email verification and password hashing remain in use.
The broader role hierarchy in the original architecture documents is deferred per
the explicit Task 006 scope. There is no second admin login or default credential.

## Persistence and defaults

`V3__rbac_admin_foundation.sql` adds `roles`, `user_roles` and `role_audit`.
V1 and V2 are unchanged. V3 backfills USER for existing customers. Registration
inserts USER alongside the customer inside the existing registration transaction;
a failed registration leaves neither a user nor a membership behind.

`roles.code` is the stable primary key. Membership has a composite primary key,
foreign keys, attribution, timestamp, and an index supporting lookup by role.
Audit records store actor (null for operator bootstrap), target, role, action,
timestamp and request ID. No password, session or CSRF data is recorded.

## Controlled first ADMIN bootstrap

1. Register and verify a normal user using the Task 005 flow. Obtain its UUID from
   the authenticated `/api/v1/users/me` response. Email delivery must be configured
   as described in `AUTHENTICATION.md`; bootstrap does not bypass verification.
2. In a controlled maintenance environment, run the existing application with its
   normal datasource/secrets configuration and these explicit setup properties:

   ```sh
   java -jar backend/target/ldyn-backend-0.1.0-SNAPSHOT.jar \
     --server.address=127.0.0.1 --server.port=0 \
     --ldyn.admin-bootstrap.enabled=true \
     --ldyn.admin-bootstrap.user-id=<verified-user-uuid>
   ```

3. Successful startup means promotion and `ADMIN_BOOTSTRAPPED` audit committed.
   A missing/ineligible user, invalid UUID, or another existing effective ADMIN
   prevents successful startup. Bootstrap creates no account or credentials.
4. Stop that setup process, remove both bootstrap properties, and start the normal
   deployment. Bootstrap is absent unless explicitly enabled; do not persist these
   setup properties in normal runtime configuration. Never expose the setup instance
   through a public load balancer.

Repeating setup for the same effective ADMIN is a no-op. Once an ADMIN exists,
additional administrators must be assigned by that ADMIN through the protected API.
Operator control of deployment configuration/database access is the bootstrap trust
boundary; there is no bootstrap HTTP endpoint.

## HTTP contract

| Endpoint | Success | Response |
| --- | --- | --- |
| `GET /api/v1/admin/me` | 200 | `{id,email,roles}` |
| `GET /api/v1/admin/users/{userId}/roles` | 200 | `{userId,roles}` |
| `POST /api/v1/admin/users/{userId}/roles/{roleCode}` | 204 | empty |
| `DELETE /api/v1/admin/users/{userId}/roles/{roleCode}` | 204 | empty |

All routes require ADMIN. Anonymous access returns 401 `AUTHENTICATION_REQUIRED`;
an authenticated USER receives 403 `ACCESS_DENIED`. Mutations additionally require
the legitimate Task 005 CSRF cookie plus `X-CSRF-TOKEN` obtained from
`GET /api/v1/auth/csrf`. A missing/invalid CSRF token returns 403, even for anonymous
requests, before authorization. Fetch a fresh CSRF token after login/logout.

Missing users return 404 `USER_NOT_FOUND`; unsupported role codes return 404
`ROLE_NOT_FOUND`; malformed UUIDs return 400 using the existing error envelope.
ADMIN assignments require an ACTIVE, email-verified target or return 409
`ADMIN_ACCOUNT_INELIGIBLE`. Removing the final effective ADMIN returns 409
`LAST_ADMIN_REQUIRED`. Errors retain `{code,message,requestId,fieldErrors}`.

Duplicate assignment and removal of an absent membership return 204 without
creating another audit event. Only actual changes produce `ROLE_ASSIGNED` or
`ROLE_REVOKED`. Customer request DTOs never accept trusted authorization fields.

CORS remains an explicit credentialed origin allowlist. DELETE preflights are
enabled only for the admin API; Task 005 methods are unchanged. All unspecified
endpoints remain denied. Cookie flags are unchanged.

## Concurrency and authorization

Roles are loaded from PostgreSQL for each authenticated request and mapped to
Spring Security `ROLE_USER` / `ROLE_ADMIN` authorities. Existing sessions reflect
role changes on the next request without logging in again. No role cache is used.

All admin membership changes and bootstrap lock the seeded ADMIN role row using
`SELECT ... FOR UPDATE` for the duration of their transaction. After taking that
lock the service rechecks the actor's effective ADMIN membership. It then checks
target membership, counts effective (ACTIVE and verified) ADMINs, mutates the role,
and appends audit in the same transaction. This serializes concurrent cross
revocations and duplicate assignments across application instances.

An already-running read may finish while another request revokes a role. Mutation
requests waiting for the lock must pass the recheck. Future suspension/deletion
features must coordinate with this same lock and preserve the effective-admin
invariant; those APIs are not part of Task 006. Direct operator SQL is outside the
normal role-management API boundary.

## Minimal frontend

`/admin` requests `/api/v1/admin/me` with credentials and renders only the minimal
admin identity shell after success. Anonymous, denied, loading and unavailable
states have VI/EN messages. The backend is the security boundary. The page stores
no authentication material in localStorage/sessionStorage and does not implement
an admin login form, role-management UI or business dashboard.

Vite development/preview proxies `/api` to `http://localhost:8080`, overridable with
the server-side `LDYN_BACKEND_URL`. Production hosting must proxy `/api` to the
backend on the same HTTPS origin (Vite preview is not a production web server).

## Verification

Use Java 21, Node 24, Docker and the locked npm dependencies:

```sh
mvn -B -f backend/pom.xml clean verify
bash scripts/verify-frontend.sh
bash scripts/verify-repository.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-admin-browser.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
PLAYWRIGHT_CHANNEL=chrome npm --prefix e2e run verify
```

Unit tests cover role mapping, authorization, idempotency, audit, bootstrap and
last-admin rules. PostgreSQL tests cover migration/backfill, constraints, atomic
audit and concurrent cross revocation. API tests exercise the real security/CSRF
chain. `AdminBrowserE2E` starts an isolated PostgreSQL-backed application, prepares
verified fixtures, bootstraps through the actual service and runs the built React
app in Chromium: USER denied, ADMIN allowed, real role assignment/revocation and
existing-session permission refresh. Screenshots are saved under ignored
`e2e/test-results/admin/`. No production test endpoints or mocked browser APIs exist.

V3 is additive. Roll back application code only in controlled maintenance: a
Task 005 application does not assign roles to newly registered customers. Keep
registration offline during rollback, retain V3/audit data, and forward-fix/backfill
before resuming RBAC; do not edit or undo applied migrations.

MFA, distributed rate limiting, broader audit dashboards, SUPPORT, CONTENT_EDITOR,
and all Task 007+ commerce/admin operations are deferred. The repository currently
has no executable GitHub Actions workflows; complete CI gates belong to Task 028.
