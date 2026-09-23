# Customer authentication — Task 005

## Architecture and boundaries

`identity/web/dto` defines individual request/response DTOs; controllers handle HTTP
and cookies; `application` owns use cases and provider/rate-limit ports; `domain`
owns customer identity, password policy, challenge purposes and provider keys;
`infrastructure` owns explicit JDBC repositories, password/token configuration and
Spring Security wiring. `common` stays independent of identity. No admin roles,
permissions, catalog, cart, orders or later-task behavior is implemented.

Customer email/password flows are implemented. Local development uses an explicit
file mailbox; production delivery requires the explicit SMTP adapter and provider
configuration. No fake production delivery or successful OAuth callback exists.
Full system tests exercise real HTTP, cookies, CSRF and PostgreSQL.

## HTTP contract

Base path: `/api/v1`. All request bodies are JSON. Obtain CSRF before any POST.

| Method / route | JSON input | Success |
| --- | --- | --- |
| GET `/auth/csrf` | none | 200 `{headerName, token}` (masked CSRF token) |
| POST `/auth/register` | `email`, `password` | 201 safe customer, not authenticated |
| POST `/auth/login` | `email`, `password` | 200 safe customer + HttpOnly session cookie |
| POST `/auth/logout` | none | 204; revoke current session and expire cookie |
| POST `/auth/email-verification/request` | `email` | 202 generic acknowledgement |
| POST `/auth/email-verification/confirm` | `token` | 204 |
| POST `/auth/password-reset/request` | `email` | 202 generic acknowledgement |
| POST `/auth/password-reset/confirm` | `token`, `newPassword` | 204; revoke all target-user sessions |
| GET `/users/me` | none | 200 authenticated customer |

Customer output has exactly `id`, `email`, `emailVerified`, `createdAt`. DTOs never
expose credentials or security metadata. Request DTO `toString()` is redacted.
No tokens are returned in JSON except the intentionally readable CSRF token.

Errors reuse `{code,message,requestId,fieldErrors}`; no rejected values are echoed.
Missing/invalid fields: 400 `VALIDATION_FAILED`; malformed JSON: 400 `BAD_REQUEST`;
duplicate registration: 409 `IDENTITY_CONFLICT`; invalid/expired/consumed challenge:
400 `INVALID_CHALLENGE`; wrong password, missing account, unverified or suspended
customer: the same 401 `INVALID_CREDENTIALS`; missing/expired/revoked session:
401 `AUTHENTICATION_REQUIRED`; CSRF/CORS failure: 403 `ACCESS_DENIED`; throttling:
429 `RATE_LIMITED`; unavailable mail: 503 `EMAIL_DELIVERY_UNAVAILABLE`.

Registration's 409 reveals that a requested identity conflicts (a deliberate
registration UX tradeoff). Login and verification/reset requests do not reveal
account existence in status/body. Unknown login executes a dummy Argon2 check.
Only authenticated active, verified customers receive sessions. Suspended users
cannot use existing sessions. Client-supplied user IDs/verification flags are not bound.

## Email and passwords

Trim and lowercase email using `Locale.ROOT` before Jakarta `@Email` validation.
Blank/over-320-character inputs fail validation. `23232323sadasd` is rejected.
Gmail, Outlook and other valid domains are supported; there is no Gmail-only rule.
A unique database email constraint plus normalization check remains authoritative.
Concurrent duplicate inserts roll back and produce the same sanitized conflict.

Passwords accept 8–128 Unicode code points (up to 256 UTF-16 units at the DTO
boundary) and must include at least one number and one special character. Spaces
are allowed but do not count as the special character. Values are never silently
truncated. Login does not impose the current registration minimum on legacy
passwords. Passwords use Spring Security `Argon2PasswordEncoder`: Argon2id,
32 MiB memory, 3 iterations, parallelism 1, 16-byte random salt, 32-byte hash.
Bouncy Castle 1.84 is the sole new runtime dependency required by this encoder.
Tune cost using production hardware measurements before launch; no capacity claim.

References: [Spring Security password storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html),
[Bouncy Castle release artifact](https://repo.maven.apache.org/maven2/org/bouncycastle/bcprov-jdk18on/1.84/).

## Verification and reset

Verification expires after 24 hours; reset after 30 minutes. Both use 32 random
bytes from `SecureRandom`, encoded as 43-character base64url. Only SHA-256 hashes
are stored. Purpose is persisted and checked so tokens cannot cross flows.
Challenge expiry uses an injectable clock; equality to expiry is expired.

Resend consumes previous challenges of that purpose. Confirmation locks the user
row, rechecks the challenge after acquiring the lock, then consumes all sibling
challenges of that purpose. Concurrent requests cannot reuse a challenge.
Reset changes the password and revokes every existing session in one transaction.
Login locks the same user row, preventing a concurrent reset from leaving a live
session authenticated with the old password. Reset does not bypass email verification.

`AuthEmailDelivery` is the integration port. The default `disabled` adapter fails
closed before account lookup, including for unknown email. The local profile uses
the filesystem adapter and writes one-time messages to `${java.io.tmpdir}/ldyn-mailbox`;
it is not an external email service. Production must set
`MAIL_ADAPTER=smtp`, `MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`,
`MAIL_FROM_ADDRESS`, `MAIL_FROM_NAME` and `APP_FRONTEND_BASE_URL` (the legacy
`LDYN_AUTH_*` names remain supported). SMTP never falls back to local files and
fails fast when required configuration is missing. Registration rolls back on
delivery failure. TestMailbox exists only under `src/test` and is not packaged or
exposed through HTTP.

SMTP messages contain both plain text and HTML alternatives. Verification links
target `/verify-email?token=...`; password-reset links target
`/reset-password?token=...`. SMTP connection, read and write timeouts default to
5 seconds. The adapter uses Spring Mail and never logs credentials or raw tokens.

A real adapter must use a fixed trusted UI URL, never a client-provided redirect;
use a fragment or manually entered challenge and POST the token for confirmation.
Never put auth sessions in URLs. Exclude challenge bodies from access/APM logs.
Use bounded transport timeouts, and decouple provider latency from request timing
to prevent timing enumeration. The current port call is synchronous inside the
transaction: acceptance followed by a database commit failure can leave an invalid
email challenge; recovery is resend. A durable notification worker is Task 017;
do not claim durable email delivery today. Do not enable these flows for customers
until a real adapter's delivery and failure behavior has been validated.

## Sessions and cookies

Login creates a fresh 256-bit random secret. Only SHA-256 is stored in
`auth_sessions`; raw secret is delivered solely as the session cookie. Absolute
expiry is 8 hours, configurable up to 24 hours. No sliding extension or refresh
credential exists. Re-login rotates the current browser session; other device
sessions remain valid until expiry, logout or reset. Password reset revokes all.
Every request loads active server state, checks expiry/revocation/user status and
verification, and establishes `CustomerPrincipal(userId)` without roles. Database
lookup failure fails closed. No servlet `HttpSession`, localStorage or sessionStorage
holds authentication state. There is no default Spring user or Basic/form login.

Production cookie: `__Host-LDYN_SESSION`; `Secure; HttpOnly; SameSite=Lax; Path=/;
Max-Age=28800`, no Domain. Logout revokes its hash and clears the same cookie with
Max-Age 0. Duplicate session cookie names are rejected. The host prefix prevents
subdomain cookie injection on supporting browsers. HTTPS is required in production.

Local-only HTTP needs **both** `--spring.profiles.active=local` and
`--ldyn.auth.local-http=true`. It uses `LDYN_SESSION` without Secure. The test profile
can also use this override. Other profiles reject it; `prod`/`production` reject it
even when `local` is also active. Keep the default false for every real deployment.

## CSRF, frontend origins and CORS

Spring Security CSRF stays enabled for every state-changing route, including
register, login, logout and challenge confirmation. CookieCsrfTokenRepository uses
`__Host-LDYN_CSRF` (local: `LDYN_CSRF`), HttpOnly, Secure in production, SameSite=Lax,
Path=/, no Domain. Default XOR masking is preserved for BREACH protection.

A browser calls GET `/api/v1/auth/csrf` with `credentials: 'include'`, keeps the
returned masked token in memory, and submits it in `X-CSRF-TOKEN` on POST with
credentials included. Session and CSRF cookies are HttpOnly. After login/logout/
reset the CSRF cookie is cleared; fetch a new CSRF token before the next mutation.
Security headers disable caching of profile/CSRF responses. Do not put CSRF tokens
or session secrets into URLs.

Production assumes frontend and `/api` behind the same HTTPS origin. Default CORS
allowlist is empty. Separate same-site origins can be explicitly configured through
`LDYN_AUTH_ALLOWED_ORIGINS` (comma separated). Only GET, POST, OPTIONS and
Content-Type, X-CSRF-TOKEN, X-Request-ID are allowed; credentials enabled only for
explicit origins. Wildcards, origin paths, userinfo and non-local HTTP origins are
rejected. Cross-site deployments are incompatible with the chosen Lax cookie policy
and need a reviewed deployment design. Local example: origin `http://localhost:5173`
with backend `http://localhost:8080` and the local override. Keep hostnames consistent.
All CORS/CSRF failures retain the ApiError envelope and requestId.

Reference: [Spring Security CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html).

## Google/OIDC and account linking

No real Google configuration was available, so no Google flow or callback is enabled.
`/oauth2/authorization/google` and `/login/oauth2/code/google` remain denied. Google
live E2E is N/A. No OAuth client dependency or invented secret is added.

`ExternalIdentityProvider` documents the trusted adapter boundary. A future configured
adapter must use Spring Security's standard Authorization Code/OIDC flow with PKCE,
state/nonce replay checks, strict redirect allowlisting, and issuer/audience/expiry/sub
validation. Never pass unverified frontend profile JSON into it. Existing identity
lookup uses only opaque case-sensitive `(provider, provider_subject)`, enforced by a
DB unique constraint. GOOGLE/FACEBOOK/ZALO keys are modeled; no provider tokens persist.

There is no public link endpoint. `ExternalIdentityService` resolves only existing
keys and rejects email-only linking; unknown keys require ownership confirmation.
A matching provider email never acquires an existing LDYN user. Account creation/linking
through a provider remains closed until a validated provider adapter and explicit
ownership-confirmation flow are configured. Unit/PostgreSQL tests cover this boundary
and identity collision; live state/nonce validation is not claimed as tested.

## Rate limits and operations

`AuthRateLimiter` is replaceable by shared Redis/gateway enforcement. The current
bounded per-process implementation uses expiring 15-minute counters, 60 attempts per
operation/IP and 10 per operation/normalized account; confirmation routes also have
IP limits. It hashes account/IP keys, caps memory at 10,000 keys, rejects new keys
when full, and recovers after expiry. No sleeps or permanent user lockouts. It counts
all attempts, including failures. Tests verify limits, recovery and HTTP 429 mapping.

Configuration under `ldyn.auth`: session-ttl, verification-ttl, reset-ttl, ip-limit,
account-limit, rate-window, max-rate-keys, allowed-origins, local-http. Never trust
forwarded IP headers directly; current remote address is the socket peer. Deploy
behind trusted gateway IP/abuse controls and replace local counters for multiple
instances. Rate limiting cannot establish multi-instance capacity on its own.
OAuth routes stay denied; configured future adapters must call the same limiter.

Logs include request ID, fixed outcome category and user ID after successful login.
No password/hash, session/challenge secret or OAuth value is logged. Do not enable
SQL parameter/body logging or recording of Cookie/Set-Cookie headers in proxies/APM.
Expired/revoked hashes are retained for now. Before production, set a retention
schedule to delete expired session/challenge rows using the expiry indexes; active
credentials must never be purged by this maintenance operation.

## Database and compatibility

Immutable V1 is retained. V2 adds `users.email_verified` default false and a
normalized email check; `user_credentials`, `auth_sessions`, `auth_challenges`,
`external_identities`, with primary/foreign keys, purpose/expiry checks and indexes.
No admin or commerce tables are created. PostgreSQL is authoritative; H2 covers
bootstrap wiring only. JDBC repositories share Spring transactions with the validated
JPA user mapping. Integration tests cover new and populated-V1 migrations, constraints,
persistence, duplicate registration and confirmation races, reset/login serialization.

Expansion is compatible with Task 004's normalized users and insert behavior. If a
nonconforming email was manually inserted, investigate and normalize in a reviewed
forward migration before applying the new check. Never edit V1 or an applied V2.
Rollback uses compatible application artifacts or a new forward-fix migration;
do not drop auth data, run Flyway clean or switch Hibernate to schema update.

## Verification

Java 21 and running Docker are required. From the repository root:

```bash
mvn -f backend/pom.xml clean verify
bash scripts/verify-repository.sh
bash scripts/verify-frontend.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-e2e.sh
PLAYWRIGHT_CHANNEL=chrome bash scripts/verify-auth-browser.sh
```

Surefire runs unit rules. Failsafe runs PostgreSQL persistence, MockMvc contract
checks with real CSRF exchanges (no csrf test bypass), and `AuthSystemIT` over TCP.
`AuthRateLimitContractIT` tests lower configured limits. Existing tests remain;
bootstrap schema expectations expand to V2 and CORS regression now expects explicit
403 for untrusted origins. The auth browser gate requires Node 24, the installed
`e2e` dependencies and Chromium/Chrome. It explicitly selects `AuthBrowserE2E`
(separate from default `*IT` so Maven-only environments do not implicitly require
browser tooling). Its test-only mailbox sends tokens through process stdin; no
mailbox API or production bypass exists. It verifies HttpOnly access restrictions,
CSRF, invalid email rejection, verification, login, reset, logout and cookie replay. Existing Playwright tests cover the frontend shell, not
an authentication UI. CI is N/A: `.github/workflows` has no executable workflow;
Task 028 owns CI/CD. Successful builds are not a dependency vulnerability audit.
