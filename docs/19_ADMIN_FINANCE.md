# 19 — Admin and Finance

## Admin areas
- Dashboard
- Products
- Gemological data
- Certificates
- Media
- Categories/collections
- Inventory
- Orders
- Payments
- Shipping
- Customers
- Reviews/Q&A/moderation
- Promotions/coupons if introduced
- Homepage/merchandising
- Articles/knowledge base
- Recommendation diagnostics/rules
- Notifications
- Finance/profit
- Roles/users
- Audit logs

## RBAC
Admin UI visibility is not authorization.
Backend permissions must enforce each operation.

## Finance
Customer sees selling price only.

Internal order cost model:
- product cost,
- shipping cost,
- payment fee,
- packaging,
- discount allocation,
- refund/return cost,
- other costs.

Derived:
- revenue,
- gross profit,
- net profit,
- margin.

## Historical correctness
Do not compute historical profit solely from current product cost or current shipping rate.
Snapshot/record order-related costs.

## Dashboards
Useful metrics:
- daily/monthly revenue,
- paid orders,
- average order value,
- gross/net profit,
- margin,
- shipping/payment cost,
- best sellers,
- high-margin products,
- cancellation/refund rate,
- inventory availability.

## Audit
Audit high-risk admin actions:
- price change,
- publication,
- certificate change,
- order override,
- payment adjustment,
- role/permission change.
