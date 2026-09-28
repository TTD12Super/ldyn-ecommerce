CREATE TABLE product_reviews (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    customer_id UUID NOT NULL REFERENCES users(id),
    order_id UUID NOT NULL REFERENCES orders(id),
    rating SMALLINT NOT NULL CHECK (rating BETWEEN 1 AND 5),
    title VARCHAR(160),
    body VARCHAR(4000) NOT NULL,
    media_object_id UUID REFERENCES stored_objects(id),
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PUBLISHED','HIDDEN')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uk_review_customer_product UNIQUE (customer_id, product_id)
);
CREATE INDEX ix_reviews_public ON product_reviews(product_id, status, created_at DESC);

CREATE TABLE product_questions (
    id UUID PRIMARY KEY,
    product_id UUID NOT NULL REFERENCES products(id),
    customer_id UUID NOT NULL REFERENCES users(id),
    body VARCHAR(2000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING' CHECK (status IN ('PENDING','PUBLISHED','HIDDEN')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_questions_public ON product_questions(product_id, status, created_at DESC);

CREATE TABLE product_answers (
    id UUID PRIMARY KEY,
    question_id UUID NOT NULL REFERENCES product_questions(id) ON DELETE CASCADE,
    staff_id UUID NOT NULL REFERENCES users(id),
    body VARCHAR(4000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PUBLISHED' CHECK (status IN ('PUBLISHED','HIDDEN')),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL
);
