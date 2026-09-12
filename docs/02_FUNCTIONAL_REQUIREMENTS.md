# 02 — Functional Requirements

## FR-001 Storefront
The system shall provide public browsing of published products without login.

## FR-002 Authentication required to purchase
Guests may browse but must authenticate before checkout/purchase.

Target identity methods:
- email + password,
- Google OAuth/OIDC,
- Facebook login,
- Zalo login where supported.

## FR-003 Catalog
Products shall support:
- VI/EN name and description,
- SKU/slug,
- category and collection,
- VND selling price,
- status,
- stock/availability,
- images and video,
- gemological data,
- certificate data,
- SEO metadata.

## FR-004 Gemological detail
The system shall store core searchable attributes and allow extensible lab-specific data.

## FR-005 Certificate
Admin can upload certificate media/PDF and enter laboratory/report metadata.
Guests may view published certificate information.

## FR-006 Product media
Support multiple images, high-resolution zoom and product video.

## FR-007 Search
Support keyword search and advanced filters including:
- jewelry type,
- gemstone/species,
- color,
- size/inner diameter,
- bead size where relevant,
- transparency,
- treatment/enhancement,
- origin when known,
- certificate/laboratory,
- price range,
- availability,
- collection.

## FR-008 Sorting
At minimum:
- newest,
- price ascending/descending,
- best-selling,
- highest-rated,
- optionally most-viewed.

## FR-009 Wishlist
Authenticated users can add/remove wishlist items.

## FR-010 Compare
Users can compare compatible products based on useful attributes.

## FR-011 Cart
Users may create/update/remove cart items.
Checkout requires authentication.
Server is authoritative for price and availability.

## FR-012 Inventory reservation
Checkout shall reserve limited/unique products for a configured time window to prevent overselling.

## FR-013 Address
Customers manage Vietnam delivery addresses.

## FR-014 Checkout
Checkout shows:
- items,
- server-side price,
- free shipping to customer,
- total,
- address,
- payment instructions/status.

## FR-015 Payment
100% payment is required.
No deposit.
No COD.
Order confirmation happens only after verified payment notification.

## FR-016 Payment idempotency
Duplicate provider callbacks must not create duplicate state transitions/orders/events.

## FR-017 Order lifecycle
Support states for pending payment, confirmed, preparing, ready to ship, completed and cancelled.

## FR-018 Shipping
Integrate SPX Express when merchant API access is available.
System must be provider-abstracted so another carrier can be added.

## FR-019 Shipping fee
Customer-facing shipping fee is zero.
Actual carrier cost is retained internally for profit calculation.

## FR-020 Tracking
Customers can see shipment tracking/status.

## FR-021 Reviews
Only verified purchasers can create product reviews.
Support star rating, text and optional media.

## FR-022 Product Q&A/comments
Authenticated customers can ask product questions; staff can reply and moderate.

## FR-023 Human consultation
Expose Messenger/Zalo contact entry points.

## FR-024 Notifications
Primary domestic channel: Zalo when available.
Fallback/universal channel: email.
Optional later: Web Push/WhatsApp where legally/operationally appropriate.

## FR-025 Knowledge center
Publish bilingual educational articles about gemstones, jade types, sizing, certificate reading, care and related topics.

## FR-026 Admin catalog
Admin can create/edit/draft/publish/archive products and manage their media/certificates.

## FR-027 Admin order operations
Admin can inspect payment/order/shipping state and operational exceptions.

## FR-028 Admin moderation
Manage reviews and comments/Q&A.

## FR-029 Finance
Track:
- revenue,
- product cost,
- actual shipping cost,
- payment fee,
- packaging,
- discounts,
- refund/other costs,
- gross/net profit.

Customers see selling price only.

## FR-030 Bilingual
Customer-facing content supports Vietnamese and English.

## FR-031 Currency display
VND is canonical.
USD is derived display currency using a cached exchange rate.
Current scope settles payment in VND.

## FR-032 Behavior tracking
Track meaningful customer behavior including product views, searches, filters, certificate views, media interactions, wishlist/cart and purchases.

## FR-033 Rules-based recommendation
Generate personalized product candidates and rankings based on behavioral preferences, recency, product attributes and business rules.

## FR-034 Anonymous recommendation
Anonymous session behavior may personalize the current session.
On login, eligible session preferences may be merged with the user profile under documented privacy rules.

## FR-035 AI/RAG assistant
Answer product/knowledge questions from trusted LDYN sources.
Allow safe product search and authorized own-order lookup through allowlisted tools.

## FR-036 Prompt-injection defense
RAG/AI must prevent retrieved/user text from becoming privileged instructions and must never expose unrestricted DB/admin/system tools.

## FR-037 Admin audit
Sensitive admin actions shall be auditable.

## FR-038 Operational dashboards
Admin dashboard should surface useful sales/order/profit/catalog signals without exposing sensitive internals to customers.
