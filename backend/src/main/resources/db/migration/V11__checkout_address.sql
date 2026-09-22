CREATE TABLE customer_addresses (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    recipient_name VARCHAR(160) NOT NULL,
    phone VARCHAR(16) NOT NULL,
    province_code VARCHAR(32) NOT NULL,
    province_name VARCHAR(160) NOT NULL,
    ward_code VARCHAR(32) NOT NULL,
    ward_name VARCHAR(160) NOT NULL,
    address_line VARCHAR(300) NOT NULL,
    postal_code VARCHAR(16),
    label VARCHAR(80),
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_customer_addresses_phone CHECK (phone LIKE '+84%' AND length(phone) BETWEEN 12 AND 13),
    CONSTRAINT ck_customer_addresses_text CHECK (length(trim(recipient_name)) > 0 AND length(trim(province_name)) > 0
        AND length(trim(ward_name)) > 0 AND length(trim(address_line)) > 0)
);
CREATE INDEX ix_customer_addresses_owner ON customer_addresses(customer_id, is_default DESC, created_at, id);
CREATE UNIQUE INDEX uk_customer_addresses_default ON customer_addresses(customer_id) WHERE is_default;

CREATE TABLE checkouts (
    id UUID PRIMARY KEY,
    customer_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    address_id UUID REFERENCES customer_addresses(id) ON DELETE SET NULL,
    status VARCHAR(16) NOT NULL,
    subtotal NUMERIC(15,0) NOT NULL CHECK (subtotal >= 0),
    shipping_fee NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (shipping_fee = 0),
    total NUMERIC(15,0) NOT NULL CHECK (total = subtotal + shipping_fee),
    currency VARCHAR(3) NOT NULL DEFAULT 'VND' CHECK (currency = 'VND'),
    reservation_expires_at TIMESTAMPTZ NOT NULL,
    idempotency_key VARCHAR(128) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    cancelled_at TIMESTAMPTZ,
    CONSTRAINT ck_checkouts_status CHECK (status IN ('READY','EXPIRED','CANCELLED')),
    CONSTRAINT uk_checkouts_customer_key UNIQUE (customer_id, idempotency_key)
);
CREATE INDEX ix_checkouts_owner_status ON checkouts(customer_id, status, created_at DESC);
CREATE INDEX ix_checkouts_expiry ON checkouts(status, reservation_expires_at);

CREATE TABLE checkout_items (
    checkout_id UUID NOT NULL REFERENCES checkouts(id) ON DELETE CASCADE,
    product_id UUID NOT NULL REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    sku VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    unit_price NUMERIC(15,0) NOT NULL CHECK (unit_price >= 0),
    line_total NUMERIC(15,0) NOT NULL CHECK (line_total = unit_price * quantity),
    currency VARCHAR(3) NOT NULL DEFAULT 'VND' CHECK (currency = 'VND'),
    PRIMARY KEY (checkout_id, product_id)
);
CREATE INDEX ix_checkout_items_product ON checkout_items(product_id);

CREATE TABLE checkout_address_snapshots (
    checkout_id UUID PRIMARY KEY REFERENCES checkouts(id) ON DELETE CASCADE,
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

ALTER TABLE inventory_reservations ADD COLUMN checkout_id UUID REFERENCES checkouts(id) ON DELETE SET NULL;
CREATE INDEX ix_inventory_reservations_checkout ON inventory_reservations(checkout_id);
