# 10 — Authentication and Security

## Identity methods
Target:
- email/password,
- Google,
- Facebook,
- Zalo.

Implement provider integrations behind a coherent account-linking model.

## Password security
Use a modern adaptive password hash supported by Spring Security.
Never store plaintext or reversible passwords.

## Session/token strategy
Choose one consistent browser-safe design.
Preferred web approach may use:
- secure HttpOnly SameSite cookies,
- short-lived access semantics,
- controlled refresh/session rotation.

Document CSRF implications explicitly.

## Roles
Initial roles:
- CUSTOMER
- SUPER_ADMIN
- CATALOG_MANAGER
- ORDER_MANAGER
- CUSTOMER_SUPPORT
- CONTENT_EDITOR
- FINANCE

A small shop may initially assign only SUPER_ADMIN, but RBAC must exist.

## Admin
Target:
- MFA,
- stricter session lifetime,
- audit logs,
- rate limiting,
- no admin endpoint access from AI tools.

## Rate limits
Protect:
- login,
- register,
- password reset,
- OTP if added,
- AI chat,
- behavior ingestion,
- payment endpoints/webhooks as appropriate.

## File upload security
- allowlist MIME/extensions,
- maximum sizes,
- inspect actual content type,
- randomize object keys,
- no user-controlled executable paths,
- optional malware scanning for risky file classes.

## Webhooks
- HTTPS,
- signature/auth verification,
- timestamp/replay protection if provider supports it,
- idempotency,
- raw receipt/audit metadata.

## Secrets
Production secrets use a managed secret store.
Never commit `.env`, credentials, API keys or private keys.

## AI isolation
LLM output is untrusted.
No direct raw SQL, shell, admin mutation, payment confirmation or arbitrary HTTP tool.

## OWASP mindset
Explicitly test:
- broken access control,
- injection,
- XSS,
- CSRF strategy,
- SSRF paths,
- insecure direct object reference,
- mass assignment,
- insecure file upload,
- secret leakage.
