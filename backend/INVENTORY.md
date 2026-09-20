# Inventory reservation

Task 011 exposes trusted Java commands through `InventoryService`, not public
checkout/payment mutations. Future web adapters must take user identity from the
live session, enforce authorization/CSRF, and call finalize only after verified
settlement. No customer can call finalize through HTTP in this task.

V8 adds `inventory_items` (one row per product: initial quantity, sold quantity,
enabled) and `inventory_reservations` (UUID request key, product, owner, quantity,
state, creation/expiry/end timestamps). Existing products receive no assumed stock.
`initialize` explicitly establishes stock once (including zero stock); replenishment/admin UI is out of
scope. `setEnabled` blocks new holds and finalization but permits release/expiry.

## Commands and lifecycle

- `reserve(requestId, productId, userId, quantity)` requires positive quantity,
  initialized/enabled inventory and a PUBLISHED product with sufficient stock.
- A successful hold is ACTIVE. The same UUID and identical arguments returns the
  original reservation, including terminal states, without allocating again or
  extending expiry. Conflicting arguments produce `RESERVATION_KEY_CONFLICT`.
- `release(id, owner)` transitions ACTIVE → RELEASED.
- `finalizeReservation(id, owner)` transitions ACTIVE → FINALIZED and increments
  sold quantity in the same transaction. It requires enabled/PUBLISHED inventory.
- At `now >= expires_at`, expiry wins: ACTIVE → EXPIRED; late finalize never sells.
- Terminal states are immutable. Racing/retried operations return the persisted
  terminal state; callers must inspect it, not treat every return as finalization.
- Owner mismatch yields `RESERVATION_NOT_FOUND`. IDs alone do not authorize access.

## Locking and time

All writes use a Spring transaction and the same PostgreSQL `FOR UPDATE` order:
product → inventory item → reservation updates. The product lock also serializes
catalog archive/publication. A single command touches only one product. Future
multi-product commands must lock products in UUID order before invoking operations.
PostgreSQL READ COMMITTED is the supported isolation level.

Available units are `quantity - sold_quantity - sum(ACTIVE, unexpired holds)`.
No duplicate reserved counter needs reconciliation. The product lock makes check
and allocation atomic across JVMs. SQL constraints protect positive quantities,
stock bounds, ownership FKs and terminal timestamps. SQL writes must use this
service, not bypass its locking protocol.

The database clock is read **after** lock acquisition with `clock_timestamp()`;
transaction-start time cannot let a blocked finalize consume an expired hold.
Release, expiry, allocation and sold increments roll back with the transaction.
Sold-out inventory cannot be reserved. Disabling/archiving does not destroy hold
history; release and expiry still work.

## Expiry

`ldyn.inventory.reservation-ttl` defaults to `15m` (allowed 1s–24h).
`ldyn.inventory.expiry-batch-size` defaults to 100 (allowed 1–1000 products).
`ldyn.inventory.expiry-delay` defaults to `PT30S`.
`ldyn.inventory.expiry-enabled=false` disables scheduling for deterministic tests.
The scheduled job processes bounded product batches, one transaction per product.
Multiple nodes may run it safely; updates serialize and retries are harmless.
Cleanup is sequential; if measured lag warrants it, add SKIP LOCKED workers.

Reserve lazily marks expired rows. Availability excludes expired holds immediately,
so scheduler delay never artificially blocks sales. An expired finalization returns
EXPIRED; handling late real payments belongs to the later payment/order tasks.

## Public discovery

`GET /api/v1/products?availability=AVAILABLE|UNAVAILABLE` filters in PostgreSQL
using the same predicate for items/count. AVAILABLE means a published product has
enabled inventory and at least one unreserved, unsold unit. UNAVAILABLE includes
missing inventory, disabled, fully reserved and sold-out products. DRAFT/ARCHIVED
never appear. Omission preserves all-published discovery; no invented stock or
private owner/reservation details are exposed. Availability is advisory and can
change between requests; reserve always checks again under the product lock.

## Verification and limits

`ReservationTest`, `InventoryIT`, and `InventorySystemIT` cover state/expiry rules,
real PostgreSQL contention, retries, terminal races, lock-wait expiry, quantities,
rollback, V7→V8 migration and public HTTP availability/error/security contracts.
The system test uses two real registered customers competing at the internal
service boundary for stock=1, then verifies expiry/sale through real HTTP. Browser
checkout E2E is not applicable because this task exposes no checkout UI or HTTP
reservation command. Frontend code is unchanged.

No stock seed, cart, checkout, payment, order, restock, or reservation renewal is
implemented. Keep additive V8 on application rollback; no destructive down migration.
