# 22 — Backend Modules

Backend package root:
`com.ldyn`

## common
Cross-cutting configuration, error handling, security primitives, web helpers.
Must not become a dumping ground for business logic.

## identity
Authentication, user, external identity, address, roles/permissions.

## catalog
Product lifecycle, translations, category, collection, merchandising.

## gemology
Gemological profile/value semantics and search-friendly normalized fields.

## certificate
Laboratory/report metadata and certificate ownership.

## media
Media metadata and object-storage integration.

## inventory
Availability, reservation, release and sold transition.

## cart
Cart, wishlist, compare support.

## order
Checkout/order lifecycle, snapshots, history.

## payment
Provider abstraction, payment state, webhook handling, idempotency.

## shipping
Provider abstraction, SPX adapter, shipment/tracking.

## review
Verified-purchase reviews, Q&A, moderation.

## content
Knowledge center/articles/translations.

## recommendation
Behavior ingestion, preferences, ranking rules, snapshots.

## notification
Channel abstraction, templates/delivery status.

## finance
Internal costs and profit analytics.

## audit
Sensitive-action audit records.

## Integration rules
- No service module directly manipulates another module's tables via its repository.
- Use public application interfaces/events.
- Transaction boundaries must be intentional.
- Cross-module read models can be introduced if performance requires them.
