CREATE TABLE behavior_events (
    id UUID PRIMARY KEY,
    session_id VARCHAR(64) NOT NULL,
    user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    event_type VARCHAR(32) NOT NULL CHECK (event_type IN ('PRODUCT_IMPRESSION','PRODUCT_VIEW','LONG_PRODUCT_VIEW','IMAGE_ZOOM','VIDEO_PLAY','CERTIFICATE_VIEW','SEARCH','FILTER_APPLIED','PRODUCT_COMPARE','ADD_TO_WISHLIST','ADD_TO_CART','CHECKOUT_STARTED','PURCHASED','ARTICLE_VIEW','PAGE_VIEW')),
    metadata JSONB NOT NULL DEFAULT '{}' CHECK (jsonb_typeof(metadata)='object' AND octet_length(metadata::text) <= 4096),
    occurred_at TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX ix_behavior_session_time ON behavior_events(session_id, occurred_at DESC);
CREATE INDEX ix_behavior_user_time ON behavior_events(user_id, occurred_at DESC);
