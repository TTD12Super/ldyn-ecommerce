CREATE TABLE admin_audit_events (
    id UUID PRIMARY KEY,
    actor_user_id UUID REFERENCES users(id) ON DELETE SET NULL,
    action VARCHAR(64) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    resource_id UUID,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    request_id VARCHAR(128) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_admin_audit_details_object CHECK (jsonb_typeof(details) = 'object')
);
CREATE INDEX ix_admin_audit_resource_time ON admin_audit_events(resource_type, resource_id, occurred_at DESC);
CREATE INDEX ix_admin_audit_actor_time ON admin_audit_events(actor_user_id, occurred_at DESC);
