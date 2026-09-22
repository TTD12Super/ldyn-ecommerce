# Task 013 — Checkout and Vietnam Address

**Branch:** `feature/checkout-address`

**Repository:** `https://github.com/TTD12Super/ldyn-ecommerce.git`

**Dependency:** Task 012 merged

**Stop before:** Task 014

---

## 1. Read first

Continue from the current repository state. Read only what is required and do not guess existing contracts.

Authoritative references:

- `AGENTS.md`
- `00_EXECUTION_ORDER.md`
- `docs/13_CART_CHECKOUT_INVENTORY.md`
- `docs/02_FUNCTIONAL_REQUIREMENTS.md`
- `docs/24_TEST_STRATEGY.md`
- `docs/25_GIT_BRANCH_PR_POLICY.md`
- `docs/32_DEFINITION_OF_DONE.md`

Inspect actual merged Tasks 011–012 code before implementation:

- inventory model
- reservation lifecycle and expiry
- locking / oversell prevention
- authoritative availability
- persisted cart
- server-side pricing
- authenticated customer/session model
- CSRF/API/error conventions
- current cart frontend flow
- current Flyway sequence
- integration/API/E2E test patterns

Also inspect Task 010/V10 discovery only where checkout relies on public-product eligibility.

Do not reread unrelated project documentation.

---

## 2. Goal

Implement authenticated checkout preparation for Vietnam customers.

Task 013 owns:

- customer address book
- Vietnam-oriented shipping-address validation
- checkout validation
- server-authoritative totals
- shipping fee = `0 VND`
- inventory revalidation
- atomic reservation creation from cart
- checkout item / price snapshot
- immutable checkout address snapshot
- checkout expiry aligned with Task 011 reservation expiry
- retry / double-submit safety
- frontend checkout flow up to `READY`

Task 013 ends at:

```text
Authenticated customer
        ↓
Valid cart
        ↓
Valid shipping address
        ↓
Server revalidation
        ↓
Atomic inventory reservation
        ↓
READY checkout
        ↓
STOP
```

It does **not** implement payment or the later order lifecycle.

Task 014 owns payment.

Task 015 owns the later order lifecycle.

---

## 3. Server authority

Backend is authoritative for:

```text
customer identity
cart ownership
cart contents at checkout time
product eligibility
current canonical VND price
inventory availability
reservation creation
reservation expiry
shipping fee
checkout subtotal
checkout total
address ownership
checkout status
checkout item snapshot
shipping-address snapshot
```

Never trust client-supplied:

```text
customerId
unitPrice
lineTotal
subtotal
shippingFee
discount
total
availability
reservation state
checkout state
another user's addressId
another user's checkoutId
another user's reservationId
```

The client expresses intent only. The server computes truth.

Checkout preparation must be all-or-nothing.

---

## 4. Transaction flow

```text
authenticated customer
        ↓
load cart
        ↓
validate cart ownership
        ↓
validate selected address ownership
        ↓
normalize + validate address
        ↓
load current purchasable products
        ↓
load current canonical prices
        ↓
lock inventory in deterministic order
        ↓
revalidate availability
        ↓
reserve ALL required inventory
        ↓
create checkout item snapshot
        ↓
create immutable address snapshot
        ↓
create READY checkout
        ↓
commit
```

If any step fails:

```text
ROLLBACK
```

No partial checkout.

No partial reservation.

No orphan snapshots.

---

## 5. Authentication and ownership

Checkout requires an authenticated `USER`.

Required:

- guest cannot checkout
- guest cannot manage customer addresses
- identity comes from current session
- no arbitrary customer ID from client
- current CSRF rules apply to mutations
- current auth/session behavior remains unchanged
- customer cannot access another customer's addresses/checkouts/reservations
- request-ID behavior remains intact

Do not introduce JWT.

Explicitly test IDOR for:

```text
address
checkout
reservation
```

For foreign-owned identifiers, follow the repository's current safe not-found/forbidden convention.

Do not leak whether another customer's resource exists.

---

## 6. Address book

Implement persisted shipping addresses for authenticated customers.

Preferred API, adapted to existing conventions:

```http
GET    /api/v1/addresses
POST   /api/v1/addresses
PUT    /api/v1/addresses/{addressId}
DELETE /api/v1/addresses/{addressId}
```

Required:

- list own addresses
- create
- update
- delete
- stable ordering
- optional default-address support if simple and useful
- ownership always derived from authenticated customer

Do not accept `customerId`.

---

## 7. Vietnam address model — 2026

Use a Vietnam-friendly model compatible with the current two-level administrative structure.

Primary customer-facing fields:

```text
recipientName
phone

provinceCode
provinceName

wardCode
wardName

addressLine

postalCode      optional
label           optional
isDefault       optional
```

Examples:

```text
Province / City
→ Thành phố Hồ Chí Minh

Ward / Commune
→ Phường Sài Gòn

Address line
→ 123 Nguyễn Huệ
```

Do **not** require district/quận/huyện as a customer-facing current administrative level.

---

## 8. Legacy/provider district compatibility

Task 016 may later need provider-specific address mapping.

Persistence MAY support optional compatibility fields:

```text
districtCode    optional
districtName    optional
```

Rules:

- never require district from the customer in Task 013
- do not treat district as part of the canonical 2026 hierarchy
- do not show a required district selector
- do not invent district values
- provider-specific mapping belongs to Task 016

If current repository code already defines a compatible structure, adapt instead of duplicating it.

---

## 9. Administrative-directory validation

Do not hardcode a fragile nationwide province/ward dataset unless the repository already owns a verified authoritative source.

If no authoritative directory exists:

- validate required structure
- normalize whitespace
- bound lengths
- reject control characters
- validate code/name formats consistently
- keep the schema ready for later authoritative lookup/provider mapping
- document nationwide administrative-directory verification as deferred

Do not pretend locally hardcoded values are authoritative.

---

## 10. Address validation

### Recipient name

- required
- trimmed
- Unicode-safe
- Vietnamese diacritics supported
- bounded
- reject control characters
- reject blank-after-trim
- plain text only

### Phone

Use one documented Vietnam-friendly normalization contract.

Support common formatting when possible:

```text
0912345678
0912 345 678
0912-345-678
+84912345678
```

Prefer a canonical stored form such as:

```text
+84912345678
```

Requirements:

- remove allowed formatting characters
- reject letters
- reject control characters
- reject invalid/implausible lengths
- support domestic `0...` and `+84...` input if implementation supports them
- do not claim carrier ownership or live verification

### Province / ward

Required:

```text
provinceCode
provinceName
wardCode
wardName
```

Rules:

- trimmed
- bounded
- Unicode-safe
- no control characters
- code format normalized
- if authoritative data exists, verify ward belongs to province
- otherwise do structural validation only and document the limitation

### Address line

- required
- trimmed
- bounded
- Vietnamese diacritics supported
- no control characters
- no HTML trust

### Postal code

Optional unless an existing requirement explicitly requires it.

All validation must be server-side and contract-tested.

---

## 11. Default address

Default address support is optional.

If implemented:

```text
at most one default address per customer
```

Creating/updating a new default must atomically clear the old default.

Deleting the default address must not silently invent another default unless explicitly implemented and tested.

Do not over-engineer this feature.

---

## 12. Address snapshot

Checkout must store an immutable shipping-address snapshot.

At minimum:

```text
recipientName
phone

provinceCode
provinceName

wardCode
wardName

addressLine
postalCode if present

optional legacy/provider district fields only if actually supplied/needed
```

Rules:

- snapshot created when checkout becomes `READY`
- later address-book edits do not mutate checkout snapshot
- deleting address-book entry does not destroy checkout snapshot
- snapshot belongs to checkout, not the mutable address record
- Task 014/015 can rely on this historical snapshot

Do not create a final order here.

---

## 13. Checkout API

Preferred concept:

```http
POST /api/v1/checkout
GET  /api/v1/checkout/{checkoutId}
```

Optional cancellation if required by the final minimal lifecycle:

```http
POST /api/v1/checkout/{checkoutId}/cancel
```

Adapt paths to current conventions.

Creation request should express intent only:

```json
{
  "addressId": "..."
}
```

Do not accept trusted client money.

Do not accept client `customerId`.

---

## 14. Idempotency

Use explicit idempotency for checkout creation.

Preferred contract:

```http
POST /api/v1/checkout
Idempotency-Key: <uuid-or-bounded-random-key>
```

Requirements:

- scoped to authenticated customer
- bounded length
- validated characters
- persisted server-side
- unique per customer

Recommended DB uniqueness:

```text
(customer_id, idempotency_key)
```

Behavior:

### Same customer + same key + same completed intent

Return existing checkout.

Do not create another reservation.

### Same key + conflicting intent

Reject with a stable sanitized error, e.g.:

```text
CHECKOUT_IDEMPOTENCY_CONFLICT
```

### Different customer

Key namespace is independent because ownership is customer-scoped.

Do not build a distributed idempotency platform.

Frontend must reuse the same idempotency key for double-click/network retry of the same checkout attempt.

---

## 15. Active checkout behavior

Avoid multiple independent active reservations caused by retries.

Preferred:

- idempotent retry returns the existing checkout
- an unexpired `READY` checkout remains authoritative for that attempt
- backend must not silently create duplicate reservations for the same retry

If one-active-checkout-per-customer is introduced, enforce and test it consistently.

Do not create a complicated checkout-session engine.

---

## 16. Checkout lifecycle

Keep it minimal.

Allowed Task 013 states:

```text
READY
EXPIRED
CANCELLED
```

Only introduce states actually required.

Do not implement:

```text
PAID
CONFIRMED
SHIPPED
DELIVERED
RETURNED
REFUNDED
```

Task 014 owns payment.

Task 015 owns order lifecycle.

---

## 17. Checkout response

Concept:

```json
{
  "id": "...",
  "status": "READY",
  "items": [
    {
      "productId": "...",
      "slug": "...",
      "sku": "...",
      "name": "...",
      "quantity": 1,
      "unitPrice": {
        "amount": 28000000,
        "currency": "VND"
      },
      "lineTotal": {
        "amount": 28000000,
        "currency": "VND"
      }
    }
  ],
  "subtotal": {
    "amount": 28000000,
    "currency": "VND"
  },
  "shippingFee": {
    "amount": 0,
    "currency": "VND"
  },
  "total": {
    "amount": 28000000,
    "currency": "VND"
  },
  "reservationExpiresAt": "...",
  "shippingAddress": {
    "recipientName": "...",
    "phone": "+84...",
    "provinceCode": "...",
    "provinceName": "...",
    "wardCode": "...",
    "wardName": "...",
    "addressLine": "...",
    "postalCode": null
  }
}
```

Keep internal locking/storage details private.

---

## 18. Money and totals

Canonical currency remains VND.

```text
lineTotal = server unit price × quantity
subtotal = sum(lineTotal)
shippingFee = 0 VND
total = subtotal + shippingFee
```

Use the existing exact money representation.

No `float`/`double`.

Do not implement:

- tax engine
- voucher engine
- payment fee
- COD fee
- live FX
- deposit
- discount campaigns

---

## 19. Cart revalidation

Before checkout succeeds, revalidate every Task 012 cart line:

- cart belongs to authenticated customer
- cart is not empty
- product exists
- product remains publicly purchasable
- current canonical price
- current Task 011 availability
- requested quantity remains valid
- requested quantity can be reserved

If any line is invalid/unavailable:

- fail safely
- do not partially reserve other items
- return sanitized stable error

Do not silently remove bad lines unless an existing explicit project contract requires it.

---

## 20. Checkout price snapshot

Distinguish:

```text
Cart
= shopping intent
= price can change

READY Checkout
= validated transaction intent
= server-created authoritative price snapshot
```

If checkout item prices are persisted:

- values come only from current server catalog price
- never from request body
- later Task 014 pays against authoritative checkout amount

Behavior:

- price changes before checkout creation → new current price used
- price changes after READY checkout creation → READY checkout keeps its server-created snapshot until expiry/cancel unless an existing requirement says otherwise

Document and test this explicitly.

---

## 21. Checkout item snapshot

A `READY` checkout must not depend on mutable cart contents for correctness.

Persist at least:

```text
checkoutId
productId
quantity
unitPrice
lineTotal
```

Snapshot customer-facing identifiers such as:

```text
sku
name
slug
```

only where useful and compatible with current architecture.

Do not snapshot arbitrary product columns.

---

## 22. Cart behavior after READY

Creating a `READY` checkout must **not** silently clear or mutate the cart.

Task 013 behavior:

```text
Cart remains shopping intent.

READY checkout owns its immutable item/price snapshot.
```

Do not clear cart immediately.

Do not remove reserved lines from cart merely because checkout was prepared.

Later successful payment/order flow may own cart cleanup.

If an existing authoritative project contract says otherwise, follow it and document why.

---

## 23. Reservation reuse

Reuse Task 011 reservation behavior.

Do not create a second inventory/reservation authority.

Existing:

```text
inventory_items
inventory_reservations
```

remain authoritative.

Required:

- reserve all checkout items transactionally
- preserve oversell prevention
- deterministic lock ordering for multi-item checkout
- no partial reservation
- unavailable/sold inventory rejected
- Task 011 expiry remains authoritative

---

## 24. Checkout ↔ reservation linkage

Task 013 must explicitly link checkout-created reservations to checkout.

Preferred minimal schema:

```text
inventory_reservations.checkout_id
    → checkouts.id
```

The new field may be nullable for backward compatibility with older/non-checkout reservations.

Add appropriate index/constraint.

Where compatible with current semantics, enforce one reservation per checkout/product.

Do not duplicate reservations into a second table.

---

## 25. Common reservation expiry

All reservations created for one checkout should share the same authoritative expiry instant.

```text
checkout A
├── reservation product 1 ─┐
├── reservation product 2  ├─ same expiresAt
└── reservation product 3 ─┘
```

Checkout may expose:

```text
reservationExpiresAt
```

Do not create a conflicting second TTL.

Task 011 reservation expiry remains authoritative.

---

## 26. Atomic reservation

Example:

```text
A available
B unavailable
```

must produce:

```text
checkout FAIL
A not left newly reserved
B not reserved
```

All checkout reservation writes must participate in the same DB transaction.

No partial reservation.

---

## 27. Deterministic lock ordering

For multiple inventory rows, lock in deterministic order.

Example:

```text
sort product IDs
        ↓
lock inventory rows in that order
```

This reduces deadlock risk.

Do not weaken Task 011 locking.

Reuse existing locking behavior where possible.

---

## 28. Concurrency and races

Explicitly handle/test:

```text
two customers checkout the same unique item
checkout vs existing ACTIVE reservation
checkout vs reservation expiry
checkout vs sold/finalized inventory
duplicate checkout submission
```

For stock = 1, exactly one customer may successfully reserve.

The other must fail safely.

Never oversell.

---

## 29. Expiry

Checkout expiry must remain aligned with Task 011 reservation expiry.

Required:

- expose expiry where useful
- expired checkout cannot continue as valid
- reservation expiry releases inventory according to Task 011
- checkout read reflects expiration reliably
- do not create a conflicting second TTL
- do not create a second expiry worker if Task 011 already owns it

---

## 30. Cancellation

If `CANCELLED` is implemented:

- only checkout owner may cancel
- cancellation releases checkout-owned ACTIVE reservations using Task 011 behavior
- operation is transactional
- repeated cancellation is safe/idempotent
- expired/finalized reservations are not corrupted

Do not add cancellation if it introduces disproportionate complexity.

---

## 31. Persistence and migration

Inspect merged migration sequence first.

Current repository already contains:

```text
V1 ... V10
```

including:

```text
V10__gemstone_discovery_foundation.sql
```

Therefore Task 013 currently expects the next migration:

```text
V11__checkout_address.sql
```

If another legitimate migration is added before Task 013 starts, use the next unused Flyway version.

Never edit or renumber any applied migration.

In particular, do not modify V1–V10.

---

## 32. Candidate schema

Potential additions:

```text
customer_addresses
checkouts
checkout_items
checkout_address_snapshots
```

and minimal extension:

```text
inventory_reservations.checkout_id
```

Keep schema minimal and follow existing naming/conventions.

Do not blindly implement this exact schema before inspecting current code.

---

## 33. customer_addresses

Conceptual fields:

```text
id
customer_id

recipient_name
phone

province_code
province_name

ward_code
ward_name

district_code nullable
district_name nullable

address_line
postal_code nullable

label nullable
is_default

created_at
updated_at
```

Indexes should support customer ownership lookup.

---

## 34. checkouts

Conceptual fields:

```text
id
customer_id

status

subtotal
shipping_fee
total
currency

reservation_expires_at

idempotency_key

created_at
updated_at
cancelled_at nullable
```

Use existing exact money conventions.

Useful indexes:

```text
customer_id
customer_id + status
reservation expiry/status
```

Uniqueness:

```text
(customer_id, idempotency_key)
```

---

## 35. checkout_items

Concept:

```text
checkout_id
product_id
quantity

sku/name/slug snapshot where useful

unit_price
line_total
currency
```

Constraints:

- quantity > 0
- exact money
- parent checkout FK
- sensible uniqueness around checkout + product where cart semantics allow

---

## 36. checkout_address_snapshots

One immutable snapshot per checkout.

Concept:

```text
checkout_id PK/FK

recipient_name
phone

province_code
province_name

ward_code
ward_name

district_code nullable
district_name nullable

address_line
postal_code nullable
```

Do not mutate this record from address-book update endpoints.

---

## 37. Frontend — Address management

Implement authenticated address-management UI.

At minimum:

- list
- add
- edit
- delete
- select address for checkout
- default only if implemented

Customer-facing fields:

```text
Recipient name
Phone
Province / City
Ward / Commune
Address line
Postal code optional
Label optional
```

Do not require district.

UX:

- clear labels
- server validation near relevant inputs
- loading/empty/error states
- good mobile layout
- VI/EN using current i18n conventions

---

## 38. Frontend — Checkout page

Add authenticated route:

```text
/checkout
```

Required:

- cart item summary
- selected shipping address
- add/edit/select address flow
- subtotal
- shipping fee = `0 VND`
- total
- checkout preparation action
- reservation expiry after success
- clear unavailable/stale errors

Do not implement payment UI.

Avoid wording that claims an order/payment already exists.

Flow:

```text
Cart
  ↓
Checkout
  ↓
Select/Create Address
  ↓
Server Revalidation
  ↓
Inventory Reservation
  ↓
READY Checkout
  ↓
STOP
```

---

## 39. Frontend state

Use current TanStack Query/auth/API patterns.

Required:

- backend is checkout source of truth
- backend is address source of truth
- no local authoritative totals
- no local authoritative availability
- correct cache invalidation after address mutations
- correct cache invalidation after reservation
- double-submit protection
- visible pending state
- same idempotency key reused for retry
- expired checkout handled clearly

Do not keep authoritative checkout state only in localStorage.

---

## 40. READY state

After successful checkout preparation, display:

```text
Checkout ready
Reserved until <time>
```

Customer sees:

- checkout items
- authoritative totals
- immutable shipping-address snapshot
- reservation expiry

Do not display:

```text
Payment successful
Order confirmed
Order placed
```

because those have not occurred.

---

## 41. Expiry UX

For active checkout:

- show expiry clearly
- countdown is optional
- absolute server expiry remains authoritative

If countdown exists:

- cosmetic only
- reload/read endpoint determines actual state

After expiry, show an expired state and a safe route back to cart/catalog.

Do not pretend inventory remains reserved.

---

## 42. Security

Verify:

- authenticated checkout only
- address IDOR protection
- checkout IDOR protection
- reservation ownership protection
- CSRF on mutations
- parameterized SQL
- bounded input
- sanitized errors
- no trusted client money
- no cross-customer data leakage
- request ID/security headers preserved

Explicitly test IDOR attempts.

---

## 43. Error contract

Reuse existing `ApiError`.

Use existing codes where possible. Add dedicated codes only when useful.

Possible concepts:

```text
ADDRESS_INVALID
ADDRESS_NOT_FOUND

CHECKOUT_CART_EMPTY
CHECKOUT_ITEM_UNAVAILABLE
CHECKOUT_RESERVATION_FAILED
CHECKOUT_EXPIRED
CHECKOUT_ALREADY_CANCELLED
CHECKOUT_IDEMPOTENCY_CONFLICT
```

Never leak:

- SQL
- lock details
- constraint names
- table names
- stack traces
- another customer's identifiers

---

## 44. Performance

Required:

- batch cart/product/inventory reads where practical
- no N+1 product queries
- no N+1 availability queries
- no N+1 media queries if checkout shows media
- indexed customer-address lookup
- indexed checkout ownership/status lookup
- indexed checkout-item relations
- indexed reservation checkout linkage
- bounded address/cart sizes inherited from current rules

No new caching/distributed infrastructure without measured need.

---

## 45. Unit tests

During development run targeted Task 013 tests only.

Do not rerun the full Task 000–012 baseline before coding if already verified.

Cover:

### Address

- trimming
- whitespace normalization
- Unicode
- required fields
- phone normalization
- invalid phone
- control-character rejection
- province validation
- ward validation
- address-line validation
- optional postal code

### Money

- line total
- subtotal
- shipping fee = 0
- total
- exact VND behavior

### Checkout

- price snapshot rules
- empty cart rejection
- unavailable item rejection
- expiry rules
- idempotency / double-submit rules

---

## 46. Integration tests

Use PostgreSQL/Testcontainers.

Cover:

- new migration from empty DB
- upgrade from pre-Task-013 schema
- previous migrations unchanged
- address persistence
- address ownership
- default-address invariant if implemented
- address snapshot immutability
- checkout persistence
- checkout-item price snapshot
- checkout-reservation linkage
- common reservation expiry
- multi-item atomic reservation
- rollback when one item unavailable
- concurrent checkout for stock=1
- exactly one winner
- Task 011 availability integration
- checkout expiry
- cancellation if implemented
- duplicate checkout/idempotency behavior
- cart remains unchanged after READY

---

## 47. API / Contract tests

Address:

```text
list/create/update/delete
validation
ownership
guest rejection
CSRF
```

Checkout:

```text
valid authenticated cart → READY
empty cart rejected
stale price uses server authority
unavailable item rejected
shipping fee = 0 VND
totals server-authoritative
client money ignored/rejected
another user's address rejected
another user's checkout rejected
duplicate submit safe
idempotency conflict safe
expired checkout behavior
sanitized ApiError
request ID preserved
```

---

## 48. Concurrency tests

Must include real concurrent DB behavior.

Scenario:

```text
inventory stock = 1

Customer A
Customer B

checkout concurrently
```

Expected:

```text
one READY
one unavailable/conflict
no double reservation
no negative availability
```

Also test deterministic multi-item reservation ordering if relevant to the chosen locking design.

---

## 49. E2E / System

Recommended flow:

```text
1. create customer A
2. create customer B
3. create published products
4. initialize Task 011 inventory
5. login customer A
6. add product(s) to cart
7. open /checkout
8. verify district is NOT required
9. create Vietnam address
10. select address
11. verify subtotal
12. verify shipping fee = 0 VND
13. prepare checkout
14. verify READY
15. verify reservation created
16. verify expiry shown
17. duplicate submit/retry does not duplicate reservation
18. customer B cannot reserve same stock=1 item
19. edit address book and verify checkout snapshot unchanged
20. refresh and verify checkout remains authoritative
21. verify guest cannot checkout
22. verify mobile checkout/address UI
```

Stop before payment.

---

## 50. Final regression verification

Before commit, run final verification once:

Backend:

- Task 013 Unit
- Task 013 Integration
- Task 013 API/Contract
- affected Task 011 reservation/inventory regressions
- affected Task 012 cart regressions
- backend `clean verify`
- Flyway validation

Frontend:

- affected frontend tests
- typecheck
- lint
- production build
- Task 013 E2E/System

Repository/security:

- security/IDOR/CSRF review
- migration review
- concurrency review
- no trusted client money review
- repository verification
- `git diff --check`

Do not rerun unrelated historical suites unless affected.

---

## 51. Out of scope

Do **not** implement:

- payment provider integration
- payment webhook
- payment confirmation
- paid state
- final order lifecycle
- shipping-provider booking
- SPX API
- notifications
- COD
- deposits
- refunds
- voucher engine
- Task 014+
- future AI/recommendation work

Task 013 ends at:

```text
READY checkout
+
active reservation
```

---

## 52. Preflight

Preserve unrelated local changes safely.

First:

```bash
git remote get-url origin
git status
git branch --show-current
git log -1 --oneline
```

Verify official remote:

```text
https://github.com/TTD12Super/ldyn-ecommerce.git
```

If the working tree contains unrelated local changes:

STOP and report them.

Do NOT:

```text
reset
stash automatically
delete files
discard work
checkout over uncommitted work
```

The user decides how to preserve unrelated changes.

---

## 53. Sync main

Only when workspace is safe:

```bash
git checkout main
git pull --ff-only origin main
git status
```

Require:

```text
main synchronized
Task 012 merged
working tree safe
```

Inspect current migrations.

Current repository already has:

```text
V10__gemstone_discovery_foundation.sql
```

Expected Task 013 migration is therefore:

```text
V11__checkout_address.sql
```

If another legitimate migration has been added, use the next unused Flyway version.

Create:

```bash
git checkout -b feature/checkout-address
```

Never implement on `main`.

---

## 54. Migration discipline

Never edit applied migrations.

Do not:

- modify V1–V10
- rename old migrations
- renumber old migrations
- squash Flyway history

Expected new migration:

```text
V11__checkout_address.sql
```

unless a newer migration already exists at implementation time.

---

## 55. Development workflow

Use:

```text
implementation
    ↓
targeted tests
    ↓
implementation refinement
    ↓
Ponytail simplification
    ↓
review / gain / debt audit
    ↓
final verification once
    ↓
diff review
    ↓
delivery
```

Do not rerun the full verification suite repeatedly while debugging one failing test.

---

## 56. Ponytail review

Before delivery inspect:

- unnecessary abstractions
- duplicate checkout logic
- duplicate inventory logic
- transaction boundaries
- N+1 queries
- dead code
- debug logs
- duplicated mapping
- over-engineering
- security gaps
- unnecessary dependencies

Keep implementation simple and explicit.

---

## 57. Delivery diff review

Before staging:

```bash
git status
git diff --stat
git diff
git diff --check
```

Confirm:

- no secrets
- no unrelated docs
- no unrelated Home/filter work
- no old migration modified
- no Task 014 work
- no payment work
- no SPX work
- no duplicate inventory implementation
- no trusted client money
- no disabled security/tests

---

## 58. Explicit staging only

Do **not** use:

```bash
git add .
```

Stage only Task 013 implementation/test/migration files.

Example:

```bash
git add   backend/src/...   backend/src/main/resources/db/migration/V11__checkout_address.sql   frontend/src/...   frontend/tests/...
```

Use the actual changed Task 013 paths.

Then:

```bash
git diff --cached --check
git diff --cached --stat
git diff --cached
```

Review the staged diff before commit.

---

## 59. Commit

Only after required validation passes.

Suggested:

```bash
git commit -m "feat(checkout): add address and reservation flow"
```

Return commit SHA.

---

## 60. Push

Push feature branch only:

```bash
git push -u origin feature/checkout-address
```

Verify remote feature SHA.

Do not push directly to `main`.

---

## 61. Pull Request

Create:

```text
feature/checkout-address
        ↓
main
```

PR should summarize:

- address model
- Vietnam 2026 province/ward decision
- phone normalization
- address validation
- immutable address snapshot
- checkout contract
- price snapshot semantics
- cart behavior after READY
- shipping fee semantics
- Task 011 reservation reuse
- checkout/reservation linkage
- common expiry
- transaction / locking strategy
- idempotency/retry behavior
- migration
- security/ownership
- four test levels
- affected regressions
- known limitations

Do not merge automatically without approval.

---

## 62. Post-merge verification

After approved merge:

```bash
git checkout main
git pull --ff-only origin main
git log -1 --oneline
git status
```

Verify the merge on remote `main`.

Stop before Task 014.

---

## 63. Acceptance checklist — Address

- [ ] persisted authenticated address book
- [ ] list own addresses
- [ ] create
- [ ] update
- [ ] delete
- [ ] ownership protection
- [ ] no cross-customer access
- [ ] province required
- [ ] ward required
- [ ] district NOT required
- [ ] address line required
- [ ] phone normalized
- [ ] Vietnamese Unicode supported
- [ ] optional postal code
- [ ] default-address invariant if implemented
- [ ] server validation
- [ ] immutable checkout snapshot

---

## 64. Acceptance checklist — Checkout

- [ ] authenticated only
- [ ] guest rejected
- [ ] empty cart rejected
- [ ] address ownership validated
- [ ] product eligibility revalidated
- [ ] current price revalidated
- [ ] inventory revalidated
- [ ] subtotal server-calculated
- [ ] shipping fee = 0 VND
- [ ] total server-calculated
- [ ] client cannot set trusted money
- [ ] checkout item snapshot stored
- [ ] price snapshot stored
- [ ] address snapshot stored
- [ ] READY state
- [ ] expiry exposed
- [ ] expired checkout invalid
- [ ] cart not silently cleared
- [ ] duplicate submit safe
- [ ] idempotency safe

---

## 65. Acceptance checklist — Reservation

- [ ] Task 011 reservation reused
- [ ] no duplicate inventory model
- [ ] reservation linked to checkout
- [ ] same expiry for checkout reservations
- [ ] all items reserved atomically
- [ ] deterministic locking
- [ ] no partial reservation
- [ ] stock=1 race allows exactly one winner
- [ ] existing ACTIVE reservation respected
- [ ] unavailable/sold rejected
- [ ] Task 011 expiry remains authoritative

---

## 66. Acceptance checklist — Frontend

- [ ] `/checkout`
- [ ] authenticated flow
- [ ] address list
- [ ] add address
- [ ] edit address
- [ ] delete address
- [ ] select address
- [ ] no required district field
- [ ] cart summary
- [ ] authoritative subtotal
- [ ] shipping fee shows `0 VND`
- [ ] authoritative total
- [ ] prepare checkout action
- [ ] double-submit protection
- [ ] READY screen
- [ ] reservation expiry
- [ ] expired state
- [ ] VI/EN
- [ ] mobile usable
- [ ] no payment UI

---

## 67. Acceptance checklist — Security / Quality

- [ ] authentication
- [ ] address IDOR
- [ ] checkout IDOR
- [ ] reservation ownership
- [ ] CSRF
- [ ] parameterized SQL
- [ ] bounded input
- [ ] normalized input
- [ ] sanitized errors
- [ ] no SQL leakage
- [ ] no stack trace leakage
- [ ] no trusted client money
- [ ] request ID preserved
- [ ] Unit PASS
- [ ] Integration PASS
- [ ] API/Contract PASS
- [ ] E2E/System PASS
- [ ] stock race PASS
- [ ] idempotency PASS
- [ ] address snapshot immutability PASS
- [ ] checkout price snapshot PASS
- [ ] cart unchanged after READY PASS
- [ ] affected Task 011 regressions PASS
- [ ] affected Task 012 regressions PASS
- [ ] backend clean verify PASS
- [ ] frontend tests PASS
- [ ] typecheck PASS
- [ ] lint PASS
- [ ] build PASS
- [ ] Flyway PASS
- [ ] `git diff --check` PASS

---

## 68. Acceptance checklist — Git

- [ ] official remote verified
- [ ] workspace safe
- [ ] main synchronized
- [ ] feature branch used
- [ ] no direct main implementation
- [ ] explicit staging only
- [ ] no unrelated files
- [ ] tested commit
- [ ] pushed
- [ ] remote SHA verified
- [ ] PR created
- [ ] checks/review passed
- [ ] merge approved
- [ ] merged
- [ ] remote main verified
- [ ] Task 014 not started

---

## 69. Definition of Done

Task 013 is Done only when:

```text
Address persistence                 PASS
Vietnam 2026 address model          PASS
Province/ward validation            PASS
District not required               PASS
Phone normalization                 PASS

Address ownership                   PASS
Address IDOR                        PASS
Address snapshot                    PASS
Address snapshot immutability       PASS

Cart revalidation                   PASS
Product eligibility                 PASS
Server price authority              PASS
Checkout item snapshot              PASS
Price snapshot semantics            PASS

Shipping fee 0 VND                  PASS
Server subtotal                     PASS
Server total                        PASS

Task 011 reservation reuse          PASS
Checkout-reservation linkage        PASS
Atomic reservation                  PASS
Deterministic locking               PASS
Concurrency safety                  PASS
Stock=1 race                        PASS

Checkout READY                      PASS
Checkout expiry                     PASS
Idempotency                         PASS
Duplicate submit safety             PASS
Cart preservation                   PASS

Authentication                     PASS
Checkout IDOR                       PASS
CSRF                               PASS
Sanitized errors                    PASS

Unit                               PASS
Integration                        PASS
API/Contract                       PASS
E2E/System                         PASS

Affected regressions               PASS
Backend clean verify               PASS
Frontend verification              PASS
Flyway validation                  PASS
Security review                    PASS
Diff review                        PASS

Explicit staging                   PASS
Commit                             PASS
Push                               PASS
Remote SHA                         PASS
PR                                 PASS
Merge                              PASS
Remote main verified               PASS

Task 014 not started               PASS
```

Anything less is not Done.

---

## 70. Known limitation

If no authoritative Vietnam administrative directory is introduced in Task 013, document:

```text
Task 013 structurally validates province/ward address data but does not
claim authoritative nationwide administrative-code verification.

Provider-specific address mapping and any required compatibility data
are deferred to Task 016.
```

This is acceptable.

Do not hide the limitation.

---

## 71. Completion report

Keep the final report concise:

```text
Task:
Task 013 — Checkout and Vietnam Address

Branch:

Migration:

Address model:

District requirement:
NOT REQUIRED

Phone normalization:

Administrative directory validation:

Address snapshot:

Checkout model:

Checkout statuses:

Checkout item snapshot:

Price snapshot semantics:

Cart after READY:

Shipping fee:
0 VND

Reservation strategy:

Checkout-reservation linkage:

Reservation expiry:

Lock ordering:

Stock=1 concurrency:

Idempotency:

API changes:

Frontend changes:

Security / IDOR:

Unit:

Integration:

API/Contract:

E2E/System:

Affected Task 011 regression:

Affected Task 012 regression:

Backend clean verify:

Frontend tests:

TypeScript:

Lint:

Build:

Flyway:

git diff --check:

Known limitations:

Commit:

Remote feature SHA:

PR:

Merge status:

Merge commit:

Remote main verification:

Next task:
Task 014 — Payment Full Transfer
```

Then STOP.

Do not start Task 014.
