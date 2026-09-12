# 30 — Coding Standards

## General
- Clear names over clever names.
- Small cohesive methods/classes.
- No unexplained magic numbers.
- No dead code.
- No commented-out production blocks.
- No secrets.
- No warnings ignored without explanation.

## Java
- Java 21.
- Constructor injection.
- DTOs at API boundary.
- Domain entities not returned directly from controllers.
- Transactions at deliberate application-service boundaries.
- `BigDecimal` for monetary calculation.
- UTC timestamps internally.
- Bean Validation for request constraints.
- Explicit exception -> error-code mapping.
- Avoid N+1 queries.

## React/TypeScript
- Strict TypeScript.
- Feature-oriented structure.
- API state through TanStack Query.
- Avoid duplicating server state in unnecessary global stores.
- Accessible components.
- Reusable design primitives.
- No business authorization logic trusted only to frontend.

## SQL
- Explicit constraints.
- meaningful names,
- indexes based on query patterns,
- migrations formatted/reviewable.

## Python AI
- typed interfaces where practical,
- deterministic core guardrail tests,
- no business secret in prompts,
- no arbitrary tool execution.

## Comments
Explain why, not obvious what.

## Dependencies
Every new dependency needs:
- purpose,
- maintained status,
- security/license consideration,
- reason standard library/framework cannot reasonably solve it.
