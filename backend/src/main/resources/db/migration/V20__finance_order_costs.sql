CREATE TABLE order_costs (
    order_id UUID PRIMARY KEY REFERENCES orders(id) ON DELETE RESTRICT,
    product_cost NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (product_cost >= 0),
    shipping_cost NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (shipping_cost >= 0),
    payment_fee NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (payment_fee >= 0),
    packaging_cost NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (packaging_cost >= 0),
    discount_allocation NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (discount_allocation >= 0),
    refund_cost NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (refund_cost >= 0),
    other_cost NUMERIC(15,0) NOT NULL DEFAULT 0 CHECK (other_cost >= 0),
    updated_by UUID REFERENCES users(id),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
INSERT INTO roles(code) VALUES ('FINANCE') ON CONFLICT DO NOTHING;
