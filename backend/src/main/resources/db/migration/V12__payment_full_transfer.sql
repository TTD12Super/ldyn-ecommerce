CREATE TABLE payment_intents (
    id UUID PRIMARY KEY,
    checkout_id UUID NOT NULL UNIQUE REFERENCES checkouts(id),
    customer_id UUID NOT NULL REFERENCES users(id),
    provider VARCHAR(32) NOT NULL,
    merchant_reference VARCHAR(128) NOT NULL UNIQUE,
    provider_reference VARCHAR(128),
    amount NUMERIC(15,0) NOT NULL CHECK (amount > 0),
    currency VARCHAR(3) NOT NULL CHECK (currency = 'VND'),
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING','PAID','FAILED','EXPIRED')),
    idempotency_key VARCHAR(128) NOT NULL,
    redirect_url VARCHAR(1024) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    paid_at TIMESTAMPTZ,
    failure_code VARCHAR(64),
    CONSTRAINT uk_payment_customer_key UNIQUE (customer_id, idempotency_key)
);
CREATE INDEX ix_payment_owner_status ON payment_intents(customer_id, status, created_at DESC);
CREATE INDEX ix_payment_merchant_reference ON payment_intents(merchant_reference);

CREATE TABLE payment_webhook_receipts (
    id UUID PRIMARY KEY,
    provider VARCHAR(32) NOT NULL,
    event_id VARCHAR(128) NOT NULL,
    merchant_reference VARCHAR(128),
    provider_reference VARCHAR(128),
    amount NUMERIC(15,0),
    currency VARCHAR(3),
    signature_valid BOOLEAN NOT NULL,
    payload_hash CHAR(64) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('RECEIVED','PROCESSED','DUPLICATE','REJECTED')),
    error_code VARCHAR(64),
    received_at TIMESTAMPTZ NOT NULL,
    processed_at TIMESTAMPTZ,
    CONSTRAINT uk_payment_webhook_event UNIQUE (provider, event_id)
);
CREATE INDEX ix_payment_webhook_reference ON payment_webhook_receipts(provider, merchant_reference, received_at DESC);

CREATE TABLE outbox_events (
    id UUID PRIMARY KEY,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id UUID NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    payload JSONB NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    retry_count INTEGER NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    CONSTRAINT uk_outbox_aggregate_event UNIQUE (aggregate_type, aggregate_id, event_type)
);
CREATE INDEX ix_outbox_unpublished ON outbox_events(occurred_at, id) WHERE published_at IS NULL;
