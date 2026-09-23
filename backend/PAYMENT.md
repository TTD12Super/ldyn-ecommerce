# Payment integration

Task 014 supports full-transfer payment only. Checkout totals are read from the server and payment webhooks are the only settlement authority.

For local development, run with Spring profile `local`; this binds the HMAC-signed `simulated` provider and redirects to the frontend `/payment-return` page. The provider is profile-gated and the default configuration is `disabled`, so production fails closed until a real provider adapter is configured. Set `LDYN_PAYMENT_SIMULATED_SECRET` outside source control when exercising local webhooks.

Create a payment with `POST /api/v1/payments` and an `Idempotency-Key`, then query `GET /api/v1/payments/{id}`. A provider sends `POST /api/v1/payments/webhook` with `X-Payment-Provider` and `X-Payment-Signature`; only a verified full `PAID` event finalizes checkout reservations and writes one `PaymentCompleted` outbox event. Orders are intentionally deferred to Task 015.
