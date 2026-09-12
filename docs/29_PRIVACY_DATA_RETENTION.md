# 29 — Privacy and Data Retention

## Principle
Collect only data needed for commerce, security, analytics and personalization.

## Behavior tracking
Explain in privacy/cookie policy:
- what is tracked,
- purpose,
- retention,
- anonymous/session identifiers,
- personalization use.

Do not store arbitrary sensitive text in behavior metadata.

## PII
Minimize:
- name,
- email,
- phone,
- address,
to business need.

Restrict admin access by role.

## Retention
Define retention classes:
- order/payment records,
- shipping,
- security logs,
- behavior analytics,
- AI conversations,
- failed notifications,
- audit logs.

Do not keep every raw click forever without purpose.

## AI
Avoid sending unnecessary PII to external model providers.
Redact/minimize context.
Authenticated order tools should return only fields required to answer the customer.

## Deletion/anonymization
Design customer data lifecycle so legally/business-required records can be retained while optional profile/behavior data can be deleted/anonymized when appropriate.
