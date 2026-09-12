# 04 — Domain Model

## Core bounded modules

### Identity
User, Credential, ExternalIdentity, Role, Permission, Session/RefreshToken.

### Catalog
Product, ProductTranslation, Category, Collection, ProductStatus.

### Gemology
GemologicalProfile, StoneSpecies, Treatment, Color/Transparency/Shape attributes, lab-specific extra attributes.

### Certificate
Certificate, Laboratory, CertificateAsset, verification metadata.

### Media
MediaAsset, ProductMedia, ReviewMedia.

### Inventory
StockItem, InventoryReservation, InventoryMovement if needed.

### Commerce
Cart, CartItem, Wishlist, Comparison, Checkout.

### Order
Order, OrderItem, OrderAddressSnapshot, OrderStatusHistory.

### Payment
Payment, PaymentAttempt, PaymentWebhookReceipt.

### Shipping
Shipment, ShipmentTrackingEvent, ShippingProvider data.

### Review
Review, ProductQuestion, ProductAnswer, Moderation state.

### Content
Article, ArticleTranslation, ArticleCategory, SEO metadata.

### Recommendation
BehaviorEvent, PreferenceScore, RecommendationSnapshot, RecommendationRuleVersion.

### Notification
Notification, NotificationPreference, DeliveryAttempt.

### Finance
OrderCost, ProfitSnapshot/derived analytics.

### Audit
AuditLog.

## Important invariants
- Product selling price at checkout is authoritative on server.
- Order item records snapshot product name/SKU/price so later catalog edits do not rewrite history.
- Payment success is provider-verified, not redirect-based.
- Inventory reservation is released on expiry/failure.
- Sold/unavailable unique inventory cannot be sold twice.
- Shipping only starts after confirmed paid order.
- Customer cannot manipulate actual shipping cost or profit fields.
- Review "verified purchase" is derived from completed/eligible orders.

## Monetary representation
Use fixed precision numeric/decimal, never binary floating point.
Canonical currency: VND.

## Status design
Use separate status fields/entities for:
- payment,
- order,
- shipment,
rather than one overloaded status.
