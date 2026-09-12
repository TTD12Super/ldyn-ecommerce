# 17 — AI / RAG Assistant

## Purpose
Provide safe consultation about:
- gemstone knowledge,
- LDYN articles,
- product facts,
- store policy,
- product discovery,
- authenticated customer's own order status.

## Service boundary
Run in separate FastAPI service.
Core commerce remains correct if AI is unavailable.

## Knowledge sources
Only approved LDYN content:
- published knowledge articles,
- curated gemstone references,
- public product data,
- store policy/FAQ,
- explicitly approved internal knowledge.

## Retrieval
Use a vector store such as pgvector if appropriate.
Store source metadata for citation and authorization.

## Prompt injection defense
Treat:
- user messages,
- retrieved chunks,
- product text,
as untrusted content.

They must never override system/tool policy.

## Tool allowlist
Examples:
- `search_products`
- `get_public_product`
- `get_article`
- `get_public_certificate`
- `get_own_order` with authenticated authorization context

Forbidden:
- arbitrary SQL,
- shell,
- arbitrary URL fetch,
- admin actions,
- price mutation,
- payment confirmation,
- order mutation,
- secret retrieval.

## Authorization
Order lookup authorization is enforced by backend/service code, not by asking the LLM to behave.

## Output safety
- Validate tool parameters.
- Bound response/tool loops.
- Sanitize rendered markdown/HTML.
- Log tool name/outcome without leaking sensitive payloads.
- Rate-limit AI endpoint.

## Failure behavior
If retrieval confidence/source is insufficient, the assistant should say it lacks reliable LDYN information rather than inventing certificate/product claims.

## Future AI
Potential later features:
- natural-language product search,
- similar-product visual search,
- recommendation augmentation,
- size/product consultation.
