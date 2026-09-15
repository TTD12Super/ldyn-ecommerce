# Task 005 — Commerce Authentication and Customer Identity

**Branch:** `feature/authentication-identity`  
**Official GitHub repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`  
**Dependencies:** Task 004 merged

---

## Read first

- `docs/10_AUTH_SECURITY.md`
- `docs/09_API_CONTRACT_RULES.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`
- `docs/04_DOMAIN_MODEL.md`
- `docs/07_DATABASE_DESIGN.md`
- `docs/08_DATABASE_MIGRATION_POLICY.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`

---

# Goal

Implement production-oriented customer authentication and identity suitable for a real e-commerce application.

The implementation must support:

- Email/password registration and login.
- Email ownership verification.
- Secure session management.
- Logout and session revocation.
- Password reset.
- Authenticated customer profile.
- Google OAuth 2.0 / OpenID Connect.
- Provider-extensible external identity design for future Facebook and Zalo.
- Rate-limit and abuse-protection integration points.
- Protection against common authentication and account-takeover attacks.

This task establishes the customer identity foundation that later features such as wishlist, cart, checkout, orders and account management can safely depend on.

---

# Authentication Strategy

For the browser application, use a server-controlled, browser-safe authentication model.

Preferred architecture:

```text
Browser
   │
   │ Secure HttpOnly Cookie
   ▼
Spring Security
   │
   ▼
LDYN Session
   │
   ├── User
   ├── Credential
   └── External Identity
```

Do not store long-lived authentication credentials in:

- `localStorage`
- `sessionStorage`
- JavaScript-accessible cookies
- URL query parameters

Prefer:

- Secure HttpOnly cookies.
- Short-lived access semantics.
- Controlled session/refresh rotation.
- Server-side revocation.
- Explicit CSRF protection.
- Explicit CORS policy.

The final session strategy must be documented in the implementation and PR evidence.

---

# Scope

## 1. Email / Password Registration

Implement:

```text
POST /api/v1/auth/register
```

Requirements:

- Validate email format.
- Normalize email consistently.
- Enforce email uniqueness.
- Apply password policy.
- Hash passwords using a modern adaptive password hash.
- Create the customer identity in a safe initial state.
- Create an email verification challenge.
- Return only sanitized customer-safe response data.
- Use server-generated identifiers.
- Do not automatically authenticate unverified customers unless explicitly justified and safely documented.

Never:

- Store plaintext passwords.
- Store reversible passwords.
- Return password hashes.
- Log raw passwords.

Use Spring Security `PasswordEncoder`.

Preferred password hashing:

- Argon2id when practical with the selected Spring Security/runtime stack.
- Otherwise BCrypt with an explicitly documented cost factor.

Do not implement custom cryptography.

---

## 2. Password Policy

Use a commerce-appropriate password policy.

Prefer:

- A reasonable minimum length.
- A reasonable maximum length to limit abuse.
- Support for password-manager-generated passwords.
- No silent truncation.
- No arbitrary composition rules unless justified.

Do not rely only on rules such as:

```text
must contain one uppercase
must contain one lowercase
must contain one number
must contain one symbol
```

Password policy must prioritize length, safe handling and rate limiting.

---

## 3. Email Verification

Implement:

```text
POST /api/v1/auth/email-verification/request
POST /api/v1/auth/email-verification/confirm
```

Requirements:

- Generate cryptographically secure verification tokens.
- Tokens must expire.
- Tokens must be single-use.
- Persist token hashes rather than reusable raw tokens when practical.
- Successful verification invalidates the challenge.
- Expired or consumed tokens are rejected.
- Resend attempts must be rate-limitable.
- Responses should avoid unnecessary account enumeration.
- Verification state must be persisted.

If a production email provider is not yet configured:

- Create a clean email delivery abstraction.
- Use a controlled test implementation for automated tests.
- Document the production provider integration point.
- Do not fake real email delivery in production code.

---

## 4. Login

Implement:

```text
POST /api/v1/auth/login
```

Requirements:

- Authenticate with normalized email + password.
- Verify password using the selected password encoder.
- Reject invalid credentials using a generic error response.
- Establish a secure authenticated session.
- Do not reveal whether the email exists or the password is wrong.
- Do not return internal credential information.
- Provide a rate-limit integration point.

Use a stable public failure code such as:

```text
INVALID_CREDENTIALS
```

Do not expose:

- credential IDs,
- password hashes,
- session secrets,
- provider tokens,
- internal authentication state not part of the public contract.

---

## 5. Secure Session Management

Implement commerce-grade customer session handling.

Session requirements:

- Cryptographically secure generation.
- Sufficient entropy.
- Explicit expiry.
- Revocation support.
- Rotation where appropriate.
- Server-side ownership of session state.
- Session belongs to one authenticated LDYN user.
- Revoked or expired sessions cannot access protected endpoints.

Where persistent session credentials are stored:

- Store a one-way hash rather than a reusable raw token where practical.

Browser cookie requirements:

```text
HttpOnly
Secure
SameSite
Path
Max-Age / Expires
```

`Secure` may be relaxed only for explicitly documented local development if required.

Never expose session secrets in JSON responses.

Never store long-lived authentication tokens in browser `localStorage`.

---

## 6. CSRF Protection

Because browser authentication uses cookies, implement an explicit CSRF strategy.

State-changing endpoints such as:

```text
POST
PUT
PATCH
DELETE
```

must not rely only on frontend behavior.

Use:

- Spring Security CSRF protection, or
- another documented equivalent secure approach.

Document interaction between:

- SameSite cookie policy,
- CSRF token strategy,
- CORS,
- frontend origin,
- backend origin.

Do not disable CSRF globally without equivalent protection and documented justification.

---

## 7. Logout

Implement:

```text
POST /api/v1/auth/logout
```

Requirements:

- Revoke the current authenticated server-side session.
- Clear the authentication cookie.
- Repeated logout must behave safely.
- Revoked session credentials must not be reusable.

Do not implement logout as frontend-only cookie deletion.

---

## 8. Current Customer Profile

Implement:

```text
GET /api/v1/users/me
```

Return only safe customer information needed for Task 005.

Example:

```json
{
  "id": "01...",
  "email": "customer@example.com",
  "emailVerified": true,
  "displayName": "Customer",
  "createdAt": "2026-09-15T08:00:00Z"
}
```

Do not expose:

- password hashes,
- verification tokens,
- reset tokens,
- session hashes,
- external provider access tokens,
- provider client secrets,
- internal security metadata.

Unauthenticated access must return the project's stable unauthorized response.

---

## 9. Password Reset

Implement:

```text
POST /api/v1/auth/password-reset/request
POST /api/v1/auth/password-reset/confirm
```

Requirements:

- Do not reveal whether the account exists.
- Generate cryptographically secure reset tokens.
- Reset tokens expire.
- Reset tokens are single-use.
- Persist token hashes rather than reusable plaintext tokens where practical.
- Reset requests must be rate-limitable.
- Successful reset invalidates the token.
- Existing sessions should be revoked after successful password reset unless a documented exception is justified.
- New password must satisfy the current password policy.

Never:

- Email plaintext passwords.
- Log reset tokens.
- Use security questions.

---

## 10. Google Authentication

Implement Google authentication using:

- OAuth 2.0 Authorization Code Flow.
- OpenID Connect.
- PKCE where applicable.
- State validation.
- Nonce where required by the selected OIDC flow.
- Strict redirect URI validation.

Do not create a custom Google authentication protocol.

The backend must validate trusted provider claims.

At minimum validate:

- issuer,
- audience/client identity,
- token expiration,
- provider subject (`sub`),
- authorization flow state,
- nonce where applicable.

External identity must be keyed by:

```text
provider
provider_subject
```

Example:

```text
GOOGLE + 109876543210...
```

Never use provider email alone as the stable external identity key.

Do not trust Google profile information sent directly by frontend JavaScript as proof of identity.

---

## 11. OAuth State and Replay Protection

Google authentication must protect the authorization flow.

Requirements:

- Use `state`.
- Use PKCE where applicable.
- Use `nonce` where applicable.
- Validate redirect URIs against configured allowlists.
- Reject replayed or invalid authorization flow state.
- Do not allow arbitrary redirect URLs supplied by clients.

Never put provider secrets into frontend code.

---

## 12. Account Linking

Design account linking explicitly.

Supported conceptual scenario:

```text
Existing email/password account
          +
Google external identity
          ↓
      Same LDYN user
```

Do NOT automatically link accounts only because:

```text
google_email == existing_user_email
```

Account linking must require secure ownership confirmation.

Protect against account takeover through unsafe identity merging.

Future provider design must support:

- GOOGLE
- FACEBOOK
- ZALO

Task 005 should fully implement only providers that are explicitly configured and testable.

Facebook and Zalo may remain:

- interfaces,
- provider abstractions,
- enums/models,
- integration contracts,

if real credentials/configuration are not available.

Do not fake successful external authentication.

---

## 13. External Identity Persistence

Use the database foundation from Task 004.

If Task 005 needs schema changes:

- Create a NEW Flyway migration.
- Never edit an already-applied Task 004 migration.

Model external identities so that one LDYN user can later link multiple providers.

Important uniqueness rule:

```text
UNIQUE(provider, provider_subject)
```

Exact naming must follow conventions established by Task 004.

---

## 14. Email Uniqueness

Email uniqueness must be enforced at the database level.

Application checks may improve UX, but database constraints remain authoritative.

Do not rely only on:

```java
repository.existsByEmail(...)
```

because concurrent registrations may race.

Handle uniqueness conflicts and return a stable API error without exposing SQL details.

---

## 15. Rate-Limit and Abuse Protection

Provide a clean rate-limit integration point for:

- register,
- login,
- email verification request,
- password reset request,
- OAuth initiation/callback abuse,
- repeated invalid authentication attempts.

Do not implement fake throttling using `sleep()`.

Architecture must allow later distributed enforcement, including Redis-backed limiting where appropriate.

Task 003 already provides Redis infrastructure, but do not introduce unnecessary distributed behavior unless justified by Task 005.

At minimum:

- define configuration points,
- define interfaces/hooks where needed,
- test implemented rate-limit behavior.

---

## 16. Brute-Force and Credential-Stuffing Protection

Authentication must support or prepare for:

- Per-IP throttling.
- Per-account throttling.
- Configurable thresholds.
- Temporary backoff.
- Operational security logging.

Avoid permanent account lockout based only on attacker-controlled failed login attempts.

Do not expose lockout details that make account enumeration easier.

---

## 17. API Security Response Rules

Authentication endpoints must not leak:

- stack traces,
- SQL errors,
- password hashes,
- raw session tokens,
- verification tokens,
- reset tokens,
- OAuth access tokens,
- Google ID tokens,
- provider client secrets.

Use the existing `ApiError` structure:

```json
{
  "code": "...",
  "message": "...",
  "requestId": "...",
  "fieldErrors": []
}
```

Do not invent a separate authentication error format.

---

## 18. Logging

Authentication logs must be operationally useful and safe.

Allowed examples:

- Request ID.
- Authentication success/failure category.
- User ID after identity is established.
- Provider type.
- Security event type.

Never log:

- passwords,
- password hashes,
- raw session tokens,
- reset tokens,
- verification tokens,
- OAuth authorization codes,
- provider access tokens,
- provider ID tokens,
- client secrets.

---

## 19. HTTPS and Cookie Security

Production authentication assumes HTTPS.

Document this requirement.

Do not weaken production cookie security only to simplify localhost.

Local development may use a documented local-only override where necessary.

---

## 20. CORS

If frontend and backend use different development origins:

- Explicitly allowlist the frontend origin.
- Do not use wildcard origin with credentials.
- Restrict methods and headers appropriately.
- Document credential behavior.

Never use:

```text
Access-Control-Allow-Origin: *
```

with authenticated credential cookies.

---

## 21. Database Migration

If Task 005 requires new auth persistence, add a new Flyway migration.

Potential Task 005 persistence may include only what is actually required, such as:

- user credentials,
- external identities,
- sessions,
- email verification challenges,
- password reset challenges.

Do not create:

- catalog tables,
- product tables,
- inventory tables,
- cart tables,
- order tables,
- payment tables,
- shipment tables,
- recommendation tables.

Those belong to future tasks.

---

## 22. Security Boundary with Task 006

Task 005 implements CUSTOMER authentication.

Do NOT implement Task 006 RBAC/admin authorization here.

Do not implement:

- admin dashboard authorization,
- admin role assignment UI,
- catalog manager permissions,
- finance permissions,
- admin MFA policy,
- admin audit workflows.

Task 005 must produce a clean authenticated principal that Task 006 can authorize later.

---

## 23. API Endpoints

Expected Task 005 API area:

```text
POST /api/v1/auth/register

POST /api/v1/auth/login
POST /api/v1/auth/logout

POST /api/v1/auth/email-verification/request
POST /api/v1/auth/email-verification/confirm

POST /api/v1/auth/password-reset/request
POST /api/v1/auth/password-reset/confirm

GET  /api/v1/users/me
```

Google endpoints should follow Spring Security OAuth2/OIDC conventions and the selected architecture.

Document exact Google authorization/callback routes.

---

## 24. API Contract Cases

Test at minimum:

### Registration

- valid registration,
- duplicate email,
- invalid email,
- invalid password,
- malformed request,
- normalization behavior.

### Email Verification

- valid verification,
- expired verification token,
- invalid verification token,
- reused verification token,
- repeated resend behavior.

### Login

- valid login,
- invalid email/password combination,
- malformed request,
- expired/revoked session.

### Profile

- authenticated `/users/me`,
- unauthenticated `/users/me`,
- no sensitive credential fields in response.

### Logout

- valid logout,
- repeated logout,
- session reuse after logout rejected.

### Password Reset

- reset request,
- non-existing account request without enumeration leak,
- successful reset,
- invalid token,
- expired token,
- reused token,
- old session invalid after reset where implemented.

### Google / OIDC

Where provider configuration exists:

- valid Google identity,
- invalid state,
- invalid nonce where applicable,
- invalid provider subject,
- provider identity collision,
- unsafe account-link attempt rejected.

All errors must follow the project error contract.

---

# Testing Expectations

## Level 1 — Unit

Must test meaningful authentication rules such as:

- Email normalization.
- Password policy.
- Password hashing and verification.
- Verification-token generation/validation rules.
- Password-reset token rules.
- Session expiry/rotation rules.
- Provider identity key rules.
- Account-linking safeguards.
- Security response mapping where appropriate.

Do not create meaningless tests only to increase test count.

---

## Level 2 — Integration

Use real PostgreSQL through Testcontainers.

Test:

- Identity persistence.
- Email uniqueness constraint.
- Credential persistence.
- External identity uniqueness.
- Session persistence.
- Session revocation.
- Verification challenge persistence.
- Reset challenge persistence.
- Flyway migration.
- JPA validation.
- Spring Security integration.

Do not use H2 as proof of PostgreSQL authentication behavior.

---

## Level 3 — API / Contract

Must PASS.

Test all Task 005 endpoints for:

- happy path,
- invalid input,
- unauthorized,
- conflict,
- expired credentials,
- revoked credentials,
- stable error envelope,
- no sensitive-data leakage.

---

## Level 4 — E2E / System

Must include the full email/password customer auth flow:

```text
Guest
  ↓
Register
  ↓
Verify Email
  ↓
Login
  ↓
GET /users/me
  ↓
Logout
  ↓
GET /users/me rejected
```

Also include password reset E2E if practical:

```text
User
  ↓
Request Reset
  ↓
Confirm Reset
  ↓
Old password rejected
  ↓
New password accepted
```

Google sign-in E2E is required only when reliable provider test credentials/environment are available.

If real Google credentials are unavailable:

- Do not fake provider success.
- Test provider contracts/adapters/integration boundaries.
- Document the limitation.

---

# Acceptance Criteria

Task 005 is complete only when:

- [ ] Guest can register safely.
- [ ] Email is normalized consistently.
- [ ] Email uniqueness is enforced by the database.
- [ ] Password is hashed with a modern adaptive password algorithm.
- [ ] Plaintext password is never persisted or logged.
- [ ] Customer can verify email ownership.
- [ ] Verification token expires.
- [ ] Verification token is single-use.
- [ ] Verification resend is rate-limitable.
- [ ] Customer can login using valid email/password.
- [ ] Invalid login does not reveal whether the account exists.
- [ ] Authenticated session uses a browser-safe cookie strategy.
- [ ] No long-lived auth token is stored in browser localStorage.
- [ ] CSRF strategy is implemented and documented.
- [ ] CORS policy is explicit.
- [ ] Customer can logout.
- [ ] Logout revokes the server-side session.
- [ ] Revoked session cannot access protected endpoints.
- [ ] Customer can access `/api/v1/users/me`.
- [ ] `/api/v1/users/me` rejects unauthenticated users.
- [ ] Customer can request a password reset safely.
- [ ] Password-reset token expires.
- [ ] Password-reset token is single-use.
- [ ] Password reset does not leak account existence.
- [ ] Existing sessions are revoked after password reset unless explicitly justified otherwise.
- [ ] Google OAuth 2.0/OIDC works when provider configuration is available.
- [ ] Google identity is keyed by provider + provider subject.
- [ ] Email alone is not used as the stable provider identity.
- [ ] Unsafe auto-linking based only on matching email is forbidden.
- [ ] External identity design supports future Facebook/Zalo providers.
- [ ] Auth endpoints expose rate-limit/abuse-protection integration points.
- [ ] Sensitive authentication data is never exposed.
- [ ] PostgreSQL/Testcontainers integration tests pass.
- [ ] API/contract security tests pass.
- [ ] Customer authentication E2E passes.

---

# Out of Scope

Do NOT implement:

- Task 006 RBAC/admin permissions.
- Admin MFA.
- Admin dashboard.
- Product/catalog.
- Cart.
- Checkout.
- Orders.
- Payment.
- Shipping.
- Reviews.
- Recommendations.
- AI/RAG.
- Production email provider unless explicitly configured.
- Facebook integration unless explicitly configured.
- Zalo integration unless explicitly configured.

Do not implement future tasks.

---

# Mandatory Workflow

Follow:

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`

Before code:

```bash
git remote get-url origin
git checkout main
git pull --ff-only origin main
git status
```

Verify:

- `origin` is the official LDYN repository.
- working tree is clean.
- Task 004 is merged.
- local `main` matches `origin/main`.

Create:

```bash
git switch -c feature/authentication-identity
```

Never work directly on `main`.

---

# Java / Build Requirements

LDYN backend requires Java 21.

Before Maven commands:

```bash
java --version
mvn --version
```

If needed:

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
export PATH="$JAVA_HOME/bin:$PATH"
```

Do NOT:

- weaken Maven Enforcer,
- switch the project to Java 25,
- change Java requirements to hide local environment problems.

---

# Pre-Implementation Baseline

Before changing Task 005 code:

```bash
cd backend
mvn clean verify
cd ..
```

If the baseline fails because of an unrelated pre-existing problem:

STOP.

Report the exact failure before modifying Task 005 files.

Do not silently mix an unrelated baseline fix into Task 005.

---

# Post-Implementation Verification

Run all applicable four test levels.

At minimum:

```bash
cd backend
mvn clean verify
cd ..
```

Also run:

```bash
bash scripts/verify-repository.sh
```

Run frontend/E2E regression if required by `AGENTS.md` or Definition of Done.

Review:

```bash
git status
git diff
git diff --stat
git diff --check
```

Check for:

- secrets,
- `.env`,
- OAuth credentials,
- client secrets,
- provider tokens,
- passwords,
- generated files,
- `target/`,
- IDE files,
- unrelated feature work,
- Task 006 scope creep.

---

# Commit

Use Conventional Commits.

Suggested:

```text
feat(auth): add commerce customer authentication
```

Commit only tested changes.

Then:

```bash
git status
git log -1 --oneline
```

Working tree must be clean.

---

# Push

Verify:

```bash
git remote get-url origin
```

Expected:

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

Push:

```bash
git push -u origin feature/authentication-identity
```

Verify the remote branch points to the tested commit.

---

# Pull Request

Create PR:

```text
feature/authentication-identity
        ↓
main
```

PR description must include:

- Summary.
- Linked Task 005.
- Authentication strategy.
- Password hashing strategy.
- Email verification design.
- Session strategy.
- Cookie security.
- CSRF strategy.
- CORS strategy.
- Password-reset strategy.
- Google OAuth/OIDC design.
- Account-linking rules.
- External identity model.
- Flyway migrations.
- Rate-limit integration point.
- Security logging.
- Security abuse cases.
- Unit test evidence.
- PostgreSQL/Testcontainers evidence.
- API contract evidence.
- E2E evidence.
- Regression evidence.
- Known limitations.
- Rollback/forward-fix notes.
- Provider configuration limitations.

Do not claim CI PASS if executable CI does not yet exist.

Task 028 owns complete CI/CD quality gates.

---

# Merge Gate

Merge only after all applicable checks pass.

After merge verify:

- PR is merged.
- Merge/squash commit exists on remote `main`.
- Local `main` can fast-forward to remote.
- Task 005 migrations exist on `main`.
- Working tree is clean.

Do NOT automatically start Task 006.

---

# Final Report

Output exactly:

```text
LDYN TASK REPORT

Task:
Branch:

Authentication strategy:
- ...

Implementation:
- ...

API endpoints:
- ...

Password security:
- ...

Email verification:
- ...

Password reset:
- ...

Session design:
- ...

Cookie security:
- ...

CSRF:
- ...

CORS:
- ...

Google OAuth/OIDC:
- ...

Account linking:
- ...

Database migrations:
- ...

Tables / columns added:
- ...

Rate-limit / abuse protection:
- ...

Security logging:
- ...

Testing:

Level 1 — Unit:
Result:
Command:
Summary:

Level 2 — Integration:
Result:
Commands:
PostgreSQL Testcontainers:
Flyway:
JPA validate:
Summary:

Level 3 — API / Contract:
Result:
Commands:
Summary:

Level 4 — E2E / System:
Result:
Commands:
Summary:

Regression:
Result:
Commands:

Security review:
- ...

Secrets review:
- ...

Git:
Commit:
Remote:
Push status:
Remote branch verification:

Pull Request:
URL / status:

Merge:
Status:

Known limitations:
- ...

Current main status:
- ...

Next task according to 00_EXECUTION_ORDER.md:
- Task 006 — RBAC Admin Foundation

STOP.

Do not start Task 006.
```

---

# Definition of Done for Task 005

Task 005 is DONE only when:

```text
Task 004 merged
        ↓
feature/authentication-identity
        ↓
implementation
        ↓
Unit PASS
        ↓
Integration PASS
        ↓
API / Contract PASS
        ↓
E2E PASS
        ↓
Security review PASS
        ↓
Regression PASS
        ↓
commit
        ↓
push
        ↓
PR
        ↓
merge
        ↓
remote main verified
```

A task is not complete merely because code exists locally.

**A task is not complete until its tested changes have been pushed to GitHub and the merge gate is satisfied.**
