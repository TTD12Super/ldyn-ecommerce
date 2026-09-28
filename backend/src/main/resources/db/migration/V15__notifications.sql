CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    source_event_id UUID NOT NULL,
    event_type VARCHAR(64) NOT NULL,
    notification_type VARCHAR(64) NOT NULL,
    recipient VARCHAR(320) NOT NULL,
    channel VARCHAR(16) NOT NULL CHECK (channel IN ('EMAIL', 'ZALO')),
    locale VARCHAR(2) NOT NULL CHECK (locale IN ('vi', 'en')),
    template_key VARCHAR(120) NOT NULL,
    template_version VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL CHECK (status IN ('PENDING', 'SENT', 'FAILED')),
    attempts INTEGER NOT NULL DEFAULT 0 CHECK (attempts >= 0),
    provider_message_id VARCHAR(255),
    last_error VARCHAR(500),
    subject VARCHAR(255) NOT NULL,
    body TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    sent_at TIMESTAMPTZ,
    CONSTRAINT uk_notifications_event_channel_recipient UNIQUE (source_event_id, channel, recipient, template_key, locale)
);
CREATE INDEX ix_notifications_delivery ON notifications(status, updated_at, id);
