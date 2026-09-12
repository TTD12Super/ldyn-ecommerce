# 18 — Notifications

## Channels
Primary Vietnam:
- Zalo where business API/template capability is available.

Universal fallback:
- email.

Optional future:
- Web Push,
- WhatsApp for overseas users when operationally suitable.

## Events
Examples:
- payment received,
- order confirmed,
- preparing,
- shipment created,
- in transit,
- out for delivery,
- delivered,
- cancellation/refund events.

## Async
Notification delivery should be asynchronous.
A notification provider outage must not invalidate an order/payment.

## Model
Track:
- notification type,
- recipient,
- channel,
- template/version,
- status,
- attempts,
- provider message ID,
- last error,
- timestamps.

## Preferences
Allow customer notification preferences where business/legal rules allow, but transactional notifications may have separate rules from marketing.

## Templates
Version templates and provide VI/EN variants.
Never construct critical payment/order values from untrusted client input.
