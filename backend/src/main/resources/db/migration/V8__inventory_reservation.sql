-- No assumed stock for existing products. Inventory must be explicitly initialized.
CREATE TABLE inventory_items (
    product_id UUID PRIMARY KEY REFERENCES products(id),
    quantity INTEGER NOT NULL CHECK (quantity >= 0),
    sold_quantity INTEGER NOT NULL DEFAULT 0 CHECK (sold_quantity >= 0 AND sold_quantity <= quantity),
    enabled BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE inventory_reservations (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES inventory_items(product_id),
    user_id UUID NOT NULL REFERENCES users(id),
    quantity INTEGER NOT NULL CHECK (quantity > 0),
    status VARCHAR(16) NOT NULL CHECK (status IN ('ACTIVE', 'RELEASED', 'EXPIRED', 'FINALIZED')),
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL CHECK (expires_at > created_at),
    ended_at TIMESTAMPTZ,
    CHECK ((status = 'ACTIVE' AND ended_at IS NULL) OR (status <> 'ACTIVE' AND ended_at IS NOT NULL))
);
CREATE INDEX ix_inventory_active_product_expiry ON inventory_reservations(product_id, expires_at) INCLUDE (quantity) WHERE status = 'ACTIVE';
CREATE INDEX ix_inventory_expiry ON inventory_reservations(expires_at, product_id) WHERE status = 'ACTIVE';
