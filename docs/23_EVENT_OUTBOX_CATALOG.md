# 23 — Event and Outbox Catalog

## Reliability
Events triggered by a DB state change must use a transactional outbox when loss would create business inconsistency.

## Core events
Potential event names:
- PaymentCompleted
- PaymentFailed
- OrderConfirmed
- OrderCancelled
- InventoryReserved
- InventoryReservationExpired
- ShipmentRequested
- ShipmentCreated
- ShipmentStatusChanged
- OrderDelivered
- ReviewCreated
- BehaviorEventRecorded
- PreferenceProfileChanged
- NotificationRequested

## Event payload rule
Events include identifiers and necessary immutable facts, not entire mutable entities.

## Outbox table
Typical fields:
- id
- aggregate_type
- aggregate_id
- event_type
- payload
- occurred_at
- published_at
- retry metadata

## Consumer rules
Consumers:
- idempotent where duplicate delivery is possible,
- log correlation/event IDs,
- bounded retry,
- dead-letter/operational visibility.

## RabbitMQ
Use explicit exchanges/queues/routing keys.
Do not build a single global queue for unrelated workflows.

## Behavior tracking
High-volume low-criticality behavior events may have different delivery/retention tradeoffs from payment/order events.
Do not give click tracking the same transactional criticality as payment.
