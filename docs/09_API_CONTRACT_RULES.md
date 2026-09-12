# 09 — API Contract Rules

## Base path
Use versioned REST endpoints:
`/api/v1/...`

## General conventions
- JSON request/response unless media upload requires multipart/presigned flow.
- ISO-8601 timestamps in UTC at API boundaries.
- Explicit currency code.
- Stable error envelope.
- Server-generated IDs.
- Pagination for list endpoints.
- Filtering/sorting documented and allowlisted.

## Error envelope
Example shape:

```json
{
  "code": "PRODUCT_NOT_FOUND",
  "message": "Product was not found",
  "requestId": "...",
  "fieldErrors": []
}
```

Do not leak stack traces/internal SQL.

## Pagination
Prefer consistent:
- `page`
- `size`
- `sort`

Or cursor pagination for event-like/high-volume feeds when justified.

## Authentication
Customer/account/admin endpoints enforce server-side authorization.
Never rely on hidden frontend controls as authorization.

## Idempotency
Required for operations such as:
- payment callbacks,
- potentially payment creation,
- shipment callbacks,
- selected retried commands.

## API areas
- `/auth`
- `/users/me`
- `/products`
- `/categories`
- `/collections`
- `/cart`
- `/wishlist`
- `/compare`
- `/checkout`
- `/orders`
- `/payments`
- `/shipments`
- `/reviews`
- `/questions`
- `/articles`
- `/recommendations`
- `/events`
- `/admin/...`
- `/webhooks/...`

## Contract tests
Every feature adding/changing endpoints must test:
- happy path,
- invalid input,
- unauthenticated,
- unauthorized,
- not found/conflict,
- idempotency when relevant,
- stable response/error schema.
