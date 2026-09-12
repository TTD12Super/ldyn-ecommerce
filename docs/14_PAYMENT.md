# 14 — Payment

## Business rule
LDYN requires 100% payment before the purchase is confirmed and fulfillment begins.

No:
- COD,
- partial deposit.

## Provider abstraction
Define a payment-provider interface so provider choice can change.

Initial practical implementation may use a provider such as payOS or another supported Vietnam bank-transfer/QR provider.

## Source of truth
A browser redirect to success page is not proof of payment.

Proof comes from:
- verified provider webhook/callback,
- or a provider verification API when needed.

## State
Payment states may include:
- PENDING
- PAID
- FAILED
- EXPIRED
- REFUND_PENDING
- REFUNDED

## Idempotency
Persist provider event/reference identity.
Processing the same callback multiple times must result in one logical transition.

## Transaction
On verified payment:
- mark payment paid,
- transition order appropriately,
- finalize/reserve inventory as designed,
- create outbox event,
in a consistent transaction boundary.

## Outbox
Downstream work such as:
- shipping creation,
- notifications,
- analytics,
must originate from reliable outbox/event publishing, not fragile "DB update then publish and hope" logic.

## Security
- Verify signatures/auth.
- Do not log secrets.
- Validate amount, currency, reference and expected order.
- Prevent user from providing the paid amount as trusted input.
