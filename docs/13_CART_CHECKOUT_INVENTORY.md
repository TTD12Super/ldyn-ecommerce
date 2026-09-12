# 13 — Cart, Checkout and Inventory

## Cart
Server revalidates:
- product status,
- inventory,
- current selling price,
before checkout.

Frontend totals are display only.

## Unique product problem
Many gemstone pieces may have quantity = 1.
Two customers must not both successfully purchase the same item.

## Reservation
Checkout creates an inventory reservation:
- product/inventory item,
- user,
- created_at,
- expires_at,
- status.

State concept:
AVAILABLE -> RESERVED -> SOLD
or
AVAILABLE -> RESERVED -> AVAILABLE on expiry/payment failure.

## Concurrency
Use database transaction/concurrency controls.
Potential techniques:
- pessimistic row lock for reservation command,
- optimistic locking/version field with conflict retry,
- unique/conditional constraints.

Choose based on implementation clarity and test it concurrently.

## Reservation expiry
A scheduled/background worker releases expired reservations.
Expiry duration is configuration, not a hard-coded magic number.

## Checkout
Requires authenticated customer and valid Vietnam address.
Creates a checkout/payment intent but does not mark the order confirmed until payment verification.

## Snapshotting
At order creation/confirmation retain immutable historical values needed for correctness.

## Edge cases
Test:
- product sold after cart addition,
- reservation race,
- expired reservation,
- duplicate checkout click,
- payment arrives near expiration,
- payment succeeds after local timeout,
- cart price changed before checkout.
