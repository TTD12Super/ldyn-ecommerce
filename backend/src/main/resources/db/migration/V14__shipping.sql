CREATE TABLE shipments (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL UNIQUE REFERENCES orders(id),
    provider VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL CHECK (status IN (
        'NOT_CREATED', 'CREATED', 'WAITING_PICKUP', 'PICKED_UP', 'IN_TRANSIT',
        'OUT_FOR_DELIVERY', 'DELIVERED', 'DELIVERY_FAILED', 'RETURNING', 'RETURNED'
    )),
    provider_reference VARCHAR(128),
    tracking_number VARCHAR(128),
    customer_shipping_fee NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (customer_shipping_fee = 0),
    carrier_cost NUMERIC(15,0) CHECK (carrier_cost IS NULL OR carrier_cost >= 0),
    attempt_count INTEGER NOT NULL DEFAULT 0 CHECK (attempt_count >= 0),
    last_error VARCHAR(500),
    requested_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    delivered_at TIMESTAMPTZ
);

CREATE INDEX ix_shipments_status_requested ON shipments(status, requested_at, id);
CREATE INDEX ix_shipments_tracking ON shipments(tracking_number) WHERE tracking_number IS NOT NULL;
