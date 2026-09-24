CREATE TABLE orders (
    id UUID PRIMARY KEY,
    order_number VARCHAR(48) NOT NULL UNIQUE,
    customer_id UUID NOT NULL REFERENCES users(id),
    checkout_id UUID NOT NULL UNIQUE REFERENCES checkouts(id),
    payment_id UUID NOT NULL UNIQUE REFERENCES payment_intents(id),
    payment_provider VARCHAR(32) NOT NULL,
    payment_reference VARCHAR(128) NOT NULL,
    status VARCHAR(24) NOT NULL CHECK (status IN ('PENDING_PAYMENT','CONFIRMED','PREPARING','READY_TO_SHIP','COMPLETED','CANCELLED')),
    subtotal NUMERIC(15,0) NOT NULL CHECK (subtotal >= 0),
    shipping_fee NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (shipping_fee = 0),
    total NUMERIC(15,0) NOT NULL CHECK (total = subtotal + shipping_fee),
    currency VARCHAR(3) NOT NULL CHECK (currency = 'VND'),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    confirmed_at TIMESTAMPTZ,
    completed_at TIMESTAMPTZ,
    cancelled_at TIMESTAMPTZ
);

CREATE INDEX ix_orders_customer_created ON orders(customer_id, created_at DESC, id);
CREATE INDEX ix_orders_status_created ON orders(status, created_at DESC, id);

CREATE TABLE order_items (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    unit_price NUMERIC(15,0) NOT NULL CHECK (unit_price >= 0),
    line_total NUMERIC(15,0) NOT NULL CHECK (line_total = unit_price * quantity),
    currency VARCHAR(3) NOT NULL CHECK (currency = 'VND'),
    CONSTRAINT uk_order_item_product UNIQUE (order_id, product_id)
);

CREATE INDEX ix_order_items_order ON order_items(order_id, id);

CREATE TABLE order_address_snapshots (
    order_id UUID PRIMARY KEY REFERENCES orders(id) ON DELETE CASCADE,
    recipient_name VARCHAR(160) NOT NULL,
    phone VARCHAR(16) NOT NULL,
    province_code VARCHAR(32) NOT NULL,
    province_name VARCHAR(160) NOT NULL,
    ward_code VARCHAR(32) NOT NULL,
    ward_name VARCHAR(160) NOT NULL,
    address_line VARCHAR(300) NOT NULL,
    postal_code VARCHAR(16),
    label VARCHAR(80)
);

CREATE TABLE order_status_history (
    id UUID PRIMARY KEY,
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    from_status VARCHAR(24),
    to_status VARCHAR(24) NOT NULL,
    actor_type VARCHAR(16) NOT NULL CHECK (actor_type IN ('SYSTEM','CUSTOMER','ADMIN')),
    actor_id UUID,
    reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL
);

CREATE INDEX ix_order_status_history_order ON order_status_history(order_id, created_at, id);
