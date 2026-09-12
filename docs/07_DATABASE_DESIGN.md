# 07 — Database Design

This document defines logical tables. Exact columns are finalized task-by-task through Flyway.

## Identity
- users
- user_credentials
- external_identities
- roles
- permissions
- user_roles
- role_permissions
- refresh_tokens/sessions
- addresses
- notification_preferences

## Catalog
- products
- product_translations
- categories
- category_translations
- collections
- collection_translations
- product_categories
- product_collections

## Gemology
- gemological_profiles
- gemstone_species/reference values as justified
- treatment/reference values as justified

Common searchable columns should include fields such as:
- species
- variety
- primary_color
- transparency
- shape
- treatment/enhancement classification
- origin when available
- weight
- dimensions
- jewelry-specific sizing

Use `additional_attributes JSONB` only for legitimate extensible/lab-specific fields.

## Jewelry-specific product details
Model attributes that affect filtering carefully:
- jewelry_type
- inner_diameter_mm
- outer_diameter_mm
- width_mm
- thickness_mm
- circumference_mm
- bead_diameter_mm
- bead_count
- weight
- adjustable flag
- metal/material fields when applicable

Nullable subtype-specific fields are acceptable initially if documented, or use subtype detail tables if schema clarity warrants them.

## Certificate
- laboratories
- certificates
- certificate_assets
- product_certificate association if needed

Certificate fields:
- report number
- lab
- issue date
- verification URL/metadata
- certificate status
- report data snapshot
- media/PDF object keys

## Media
- media_assets
- product_media
- review_media

Store object keys/metadata, not binary blobs in PostgreSQL.

## Inventory
- inventory_items
- inventory_reservations

For unique products:
- available quantity commonly 1
- reservation expiry
- version/locking strategy

## Cart / Wishlist / Compare
- carts
- cart_items
- wishlists/wishlist_items
- comparison state may be client/session-based or persisted if product requirements justify it

## Order
- orders
- order_items
- order_address_snapshots
- order_status_history

Order item must snapshot:
- SKU,
- translated/display name needed for invoice/history,
- unit price,
- quantity,
- relevant product identifiers.

## Payment
- payments
- payment_attempts
- payment_webhook_receipts

Unique provider event/reference constraints are required for idempotency.

## Shipping
- shipments
- shipment_tracking_events

Store:
- provider,
- provider order/tracking IDs,
- actual shipping cost,
- normalized status,
- raw provider metadata where useful.

## Reviews/Q&A
- reviews
- product_questions
- product_answers
- moderation records if needed

## Content
- articles
- article_translations
- article_categories
- article_category_links

## Recommendation
- behavior_events
- user_preference_scores
- recommendation_snapshots/rule version metadata as needed

Suggested preference model:
```text
user_id
attribute_type
attribute_value
score
updated_at
```

## Finance
- order_costs

Fields:
- product cost
- shipping cost
- payment fee
- packaging cost
- discount allocation
- refund cost
- other cost

Do not expose internal cost fields in customer APIs.

## Audit
- audit_logs

## Index principles
Index by demonstrated access patterns:
- product publication/status,
- normalized filter attributes,
- slug/SKU uniqueness,
- order user/date/status,
- payment provider references,
- reservation product/expiry,
- behavior user/session/time,
- certificate report number,
- foreign keys where beneficial.

Avoid indexing every column blindly.

## Soft delete
Use status/archive semantics for business records where historical integrity matters. Do not hard-delete paid order history.
