# 15 — Order and SPX Shipping

## Separate states

### Order
- PENDING_PAYMENT
- CONFIRMED
- PREPARING
- READY_TO_SHIP
- COMPLETED
- CANCELLED

### Shipment
- NOT_CREATED
- CREATED
- WAITING_PICKUP
- PICKED_UP
- IN_TRANSIT
- OUT_FOR_DELIVERY
- DELIVERED
- DELIVERY_FAILED
- RETURNING
- RETURNED

Provider statuses must map into normalized internal statuses.

## Shipping scope
Vietnam only in initial product.

## Shipping fee
Customer:
`0 VND`

Internal:
persist actual carrier fee for profitability.

## Provider abstraction
```text
ShippingProvider
- createShipment
- cancelShipment
- getTracking
- refreshStatus
```

SPX implementation is conditional on merchant API access/credentials.

Do not couple order domain directly to SPX DTOs.

## Creation flow
Verified paid order -> outbox -> RabbitMQ -> shipping worker -> SPX -> tracking ID -> shipment record -> notification.

## Retry
Provider outage must not rollback a valid payment.
Retry with bounded policy/dead-letter handling and operator visibility.

## Address
Validate supported Vietnam address fields.
Store an immutable order address snapshot.

## Manual fallback
Admin must have an operational exception state if provider API fails or requires manual intervention.
